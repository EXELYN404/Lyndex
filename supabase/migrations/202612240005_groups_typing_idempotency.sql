-- Group DMs, typing indicators, and idempotent message inserts.

alter table public.conversations
    add column if not exists kind text not null default 'direct',
    add column if not exists title text,
    add column if not exists avatar_url text;

alter table public.conversations drop constraint if exists conversations_kind_check;
alter table public.conversations
    add constraint conversations_kind_check check (kind in ('direct', 'group'));

alter table public.conversation_members
    add column if not exists role text not null default 'member',
    add column if not exists status text not null default 'active';

alter table public.conversation_members drop constraint if exists conversation_members_role_check;
alter table public.conversation_members
    add constraint conversation_members_role_check check (role in ('owner', 'admin', 'member'));

alter table public.conversation_members drop constraint if exists conversation_members_status_check;
alter table public.conversation_members
    add constraint conversation_members_status_check check (status in ('active', 'pending'));

alter table public.messages
    add column if not exists client_message_id text;

create unique index if not exists messages_conversation_client_id_idx
    on public.messages (conversation_id, client_message_id)
    where client_message_id is not null;

alter table public.messages drop constraint if exists messages_kind_check;
alter table public.messages drop constraint if exists messages_content_present_check;
alter table public.messages
    add constraint messages_kind_check check (kind in ('text', 'voice', 'system')),
    add constraint messages_content_present_check check (
        (kind = 'text' and length(trim(body)) > 0)
        or (kind = 'voice' and audio_url is not null)
        or (kind = 'system' and length(trim(body)) > 0)
    );

create table if not exists public.conversation_typing (
    conversation_id uuid not null references public.conversations (id) on delete cascade,
    user_id uuid not null references public.profiles (id) on delete cascade,
    updated_at timestamptz not null default now(),
    primary key (conversation_id, user_id)
);

create index if not exists conversation_typing_updated_idx
    on public.conversation_typing (conversation_id, updated_at desc);

alter table public.conversation_typing enable row level security;

drop policy if exists "typing visible to members" on public.conversation_typing;
create policy "typing visible to members" on public.conversation_typing
    for select using (public.is_conversation_member(conversation_id, auth.uid()));

drop policy if exists "members write own typing" on public.conversation_typing;
create policy "members write own typing" on public.conversation_typing
    for all using (auth.uid() = user_id) with check (
        auth.uid() = user_id
        and public.is_conversation_member(conversation_id, auth.uid())
    );

-- Pending group invites must not expose the conversation until accepted.
create or replace function public.is_conversation_member(p_conversation uuid, p_user uuid default auth.uid())
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1 from public.conversation_members m
        where m.conversation_id = p_conversation
          and m.user_id = coalesce(p_user, auth.uid())
          and m.status = 'active'
    );
$$;

create or replace function public.conversation_role(p_conversation uuid, p_user uuid default auth.uid())
returns text
language sql
stable
security definer
set search_path = public
as $$
    select m.role
    from public.conversation_members m
    where m.conversation_id = p_conversation
      and m.user_id = coalesce(p_user, auth.uid())
      and m.status = 'active'
    limit 1;
$$;

create or replace function public.get_conversations()
returns setof jsonb
language sql
stable
security definer
set search_path = public
as $$
    select jsonb_build_object(
        'id', c.id,
        'kind', c.kind,
        'title', c.title,
        'avatar_url', c.avatar_url,
        'created_by', c.created_by,
        'current_user_role', (
            select cm.role from public.conversation_members cm
            where cm.conversation_id = c.id and cm.user_id = auth.uid()
        ),
        'is_request', coalesce((
            select cm.status = 'pending' from public.conversation_members cm
            where cm.conversation_id = c.id and cm.user_id = auth.uid()
        ), false),
        'member_count', (
            select count(*) from public.conversation_members cm
            where cm.conversation_id = c.id and cm.status = 'active'
        ),
        'members', coalesce((
            select jsonb_agg(jsonb_build_object(
                'id', p.id,
                'username', p.username,
                'display_name', p.display_name,
                'avatar_url', p.avatar_url
            ) order by cm.joined_at)
            from public.conversation_members cm
            join public.profiles p on p.id = cm.user_id
            where cm.conversation_id = c.id and cm.status = 'active'
        ), '[]'::jsonb),
        'updated_at', c.updated_at,
        'other', (
            select jsonb_build_object(
                'id', p.id,
                'username', p.username,
                'display_name', p.display_name,
                'avatar_url', p.avatar_url
            )
            from public.conversation_members cm
            join public.profiles p on p.id = cm.user_id
            where cm.conversation_id = c.id
              and cm.user_id <> auth.uid()
              and cm.status = 'active'
              and c.kind = 'direct'
            limit 1
        ),
        'last_message', case when coalesce((
            select cm.status = 'active' from public.conversation_members cm
            where cm.conversation_id = c.id and cm.user_id = auth.uid()
        ), false) then (
            select jsonb_build_object(
                'id', m.id,
                'body', m.body,
                'kind', m.kind,
                'sender_id', m.sender_id,
                'created_at', m.created_at,
                'delivered_at', m.delivered_at,
                'read_at', m.read_at
            )
            from public.messages m
            where m.conversation_id = c.id
            order by m.created_at desc
            limit 1
        ) else null end,
        'unread_count', case when coalesce((
            select cm.status = 'active' from public.conversation_members cm
            where cm.conversation_id = c.id and cm.user_id = auth.uid()
        ), false) then (
            select count(*)
            from public.messages m
            where m.conversation_id = c.id
              and m.sender_id <> auth.uid()
              and m.created_at > coalesce((
                  select cm.last_read_at
                  from public.conversation_members cm
                  where cm.conversation_id = c.id and cm.user_id = auth.uid()
              ), 'epoch'::timestamptz)
        ) else 0 end
    )
    from public.conversations c
    where exists (
        select 1 from public.conversation_members cm
        where cm.conversation_id = c.id and cm.user_id = auth.uid()
    )
    order by c.updated_at desc;
$$;

create or replace function public.get_messages(
    p_conversation uuid,
    p_before timestamptz default now(),
    p_limit integer default 50
)
returns setof jsonb
language sql
stable
security definer
set search_path = public
as $$
    select jsonb_build_object(
        'id', m.id,
        'body', m.body,
        'kind', m.kind,
        'client_message_id', m.client_message_id,
        'audio_url', m.audio_url,
        'audio_duration_ms', m.audio_duration_ms,
        'created_at', m.created_at,
        'delivered_at', m.delivered_at,
        'read_at', m.read_at,
        'like_count', m.like_count,
        'liked', exists (
            select 1 from public.message_reactions mr
            where mr.message_id = m.id and mr.user_id = auth.uid()
        ),
        'reactions', coalesce((
            select jsonb_agg(jsonb_build_object('emoji', r.emoji, 'count', r.count) order by r.count desc)
            from (
                select emoji, count(*)::integer as count
                from public.message_reactions
                where message_id = m.id
                group by emoji
            ) r
        ), '[]'::jsonb),
        'reply_to', (
            select jsonb_build_object(
                'id', parent.id,
                'body', parent.body,
                'kind', parent.kind,
                'username', parent_author.username,
                'display_name', parent_author.display_name
            )
            from public.messages parent
            join public.profiles parent_author on parent_author.id = parent.sender_id
            where parent.id = m.reply_to_id
        ),
        'sender', jsonb_build_object(
            'id', p.id,
            'username', p.username,
            'display_name', p.display_name,
            'avatar_url', p.avatar_url
        )
    )
    from public.messages m
    join public.profiles p on p.id = m.sender_id
    where m.conversation_id = p_conversation
      and m.created_at < coalesce(p_before, now())
      and public.is_conversation_member(p_conversation, auth.uid())
    order by m.created_at desc
    limit greatest(1, least(coalesce(p_limit, 50), 100));
$$;

create or replace function public.get_group_candidates()
returns setof jsonb
language sql
stable
security definer
set search_path = public
as $$
    select jsonb_build_object(
        'id', p.id,
        'username', p.username,
        'display_name', p.display_name,
        'avatar_url', p.avatar_url
    )
    from public.profiles p
    where p.id <> auth.uid()
      and exists (
          select 1 from public.follows mine
          where mine.follower_id = auth.uid() and mine.following_id = p.id
      )
      and exists (
          select 1 from public.follows theirs
          where theirs.follower_id = p.id and theirs.following_id = auth.uid()
      )
    order by p.username
    limit 100;
$$;

create or replace function public.create_group_conversation(
    p_title text,
    p_member_ids uuid[]
)
returns uuid
language plpgsql
security definer
set search_path = public
as $$
declare
    me uuid := auth.uid();
    new_id uuid;
    member uuid;
    member_count integer;
begin
    if me is null then
        raise exception 'not authenticated';
    end if;
    if length(trim(coalesce(p_title, ''))) = 0 then
        raise exception 'group name is required';
    end if;
    if coalesce(array_length(p_member_ids, 1), 0) < 2 then
        raise exception 'choose at least two people';
    end if;
    if array_length(p_member_ids, 1) > 249 then
        raise exception 'a group can have at most 250 members';
    end if;
    if me = any(p_member_ids) then
        raise exception 'you are already in the group';
    end if;

    foreach member in array p_member_ids loop
        if not exists (select 1 from public.profiles where id = member) then
            raise exception 'user not found';
        end if;
        if not exists (
            select 1 from public.follows mine
            join public.follows theirs
              on theirs.follower_id = member and theirs.following_id = me
            where mine.follower_id = me and mine.following_id = member
        ) then
            raise exception 'only mutual followers can join a new group';
        end if;
    end loop;

    insert into public.conversations (created_by, kind, title)
    values (me, 'group', trim(p_title))
    returning id into new_id;

    insert into public.conversation_members (conversation_id, user_id, role, status)
    values (new_id, me, 'owner', 'active');

    insert into public.conversation_members (conversation_id, user_id, role, status)
    select new_id, member, 'member', 'active'
    from unnest(p_member_ids) as member
    on conflict (conversation_id, user_id) do nothing;

    select count(*) into member_count
    from public.conversation_members
    where conversation_id = new_id and status = 'active';

    insert into public.messages (conversation_id, sender_id, body, kind)
    values (new_id, me, 'created the group', 'system');

    return new_id;
end;
$$;

create or replace function public.add_group_members(
    p_conversation uuid,
    p_member_ids uuid[]
)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    me uuid := auth.uid();
    my_role text;
    member uuid;
    total integer;
    is_mutual boolean;
    is_pending boolean;
begin
    my_role := public.conversation_role(p_conversation, me);
    if my_role not in ('owner', 'admin') then
        raise exception 'only group admins can add members';
    end if;
    if p_member_ids is null then
        return;
    end if;

    select count(*) into total
    from public.conversation_members
    where conversation_id = p_conversation and status = 'active';
    if total + array_length(p_member_ids, 1) > 250 then
        raise exception 'a group can have at most 250 members';
    end if;

    foreach member in array p_member_ids loop
        if member = me then
            continue;
        end if;
        is_mutual := exists (
            select 1 from public.follows mine
            join public.follows theirs
              on theirs.follower_id = member and theirs.following_id = me
            where mine.follower_id = me and mine.following_id = member
        );
        is_pending := not is_mutual;

        insert into public.conversation_members (conversation_id, user_id, role, status)
        values (p_conversation, member, 'member', case when is_pending then 'pending' else 'active' end)
        on conflict (conversation_id, user_id) do update
            set status = case
                when public.conversation_members.status = 'active' then 'active'
                else excluded.status
            end;

        if not is_pending then
            insert into public.messages (conversation_id, sender_id, body, kind)
            values (p_conversation, me, 'added a member', 'system');
        end if;
    end loop;
end;
$$;

create or replace function public.accept_conversation_request(p_conversation uuid)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    me uuid := auth.uid();
begin
    update public.conversation_members
    set status = 'active', joined_at = now()
    where conversation_id = p_conversation
      and user_id = me
      and status = 'pending';
    if not found then
        raise exception 'no pending invitation';
    end if;
    insert into public.messages (conversation_id, sender_id, body, kind)
    values (p_conversation, me, 'joined the group', 'system');
end;
$$;

create or replace function public.decline_conversation_request(p_conversation uuid)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
    delete from public.conversation_members
    where conversation_id = p_conversation
      and user_id = auth.uid()
      and status = 'pending';
end;
$$;

create or replace function public.remove_group_member(
    p_conversation uuid,
    p_member uuid
)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    me uuid := auth.uid();
    my_role text;
    target_role text;
begin
    my_role := public.conversation_role(p_conversation, me);
    if my_role not in ('owner', 'admin') then
        raise exception 'only group admins can remove members';
    end if;
    select role into target_role from public.conversation_members
    where conversation_id = p_conversation and user_id = p_member;
    if target_role = 'owner' then
        raise exception 'the owner cannot be removed';
    end if;
    if my_role = 'admin' and target_role = 'admin' then
        raise exception 'admins cannot remove other admins';
    end if;

    delete from public.conversation_members
    where conversation_id = p_conversation and user_id = p_member;

    insert into public.messages (conversation_id, sender_id, body, kind)
    values (p_conversation, me, 'removed a member', 'system');
end;
$$;

create or replace function public.leave_group(p_conversation uuid)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    me uuid := auth.uid();
    my_role text;
    next_owner uuid;
begin
    select role into my_role from public.conversation_members
    where conversation_id = p_conversation and user_id = me and status = 'active';
    if my_role is null then
        raise exception 'not a group member';
    end if;

    if my_role = 'owner' then
        select user_id into next_owner
        from public.conversation_members
        where conversation_id = p_conversation
          and user_id <> me
          and status = 'active'
        order by case role when 'admin' then 0 else 1 end, joined_at
        limit 1;

        if next_owner is not null then
            update public.conversation_members set role = 'owner'
            where conversation_id = p_conversation and user_id = next_owner;
        end if;
    end if;

    delete from public.conversation_members
    where conversation_id = p_conversation and user_id = me;

    insert into public.messages (conversation_id, sender_id, body, kind)
    values (p_conversation, me, 'left the group', 'system');
end;
$$;

create or replace function public.update_group_conversation(
    p_conversation uuid,
    p_title text default null,
    p_avatar_url text default null
)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    my_role text;
begin
    my_role := public.conversation_role(p_conversation, auth.uid());
    if my_role not in ('owner', 'admin') then
        raise exception 'only group admins can edit the group';
    end if;
    update public.conversations
    set title = coalesce(nullif(trim(coalesce(p_title, '')), ''), title),
        avatar_url = coalesce(nullif(p_avatar_url, ''), avatar_url),
        updated_at = now()
    where id = p_conversation and kind = 'group';
end;
$$;

create or replace function public.set_conversation_typing(
    p_conversation uuid,
    p_typing boolean
)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
    if not public.is_conversation_member(p_conversation, auth.uid()) then
        raise exception 'not a conversation member';
    end if;
    if p_typing then
        insert into public.conversation_typing (conversation_id, user_id, updated_at)
        values (p_conversation, auth.uid(), now())
        on conflict (conversation_id, user_id) do update set updated_at = now();
    else
        delete from public.conversation_typing
        where conversation_id = p_conversation and user_id = auth.uid();
    end if;
end;
$$;

create or replace function public.get_typing_users(p_conversation uuid)
returns setof jsonb
language sql
stable
security definer
set search_path = public
as $$
    select jsonb_build_object(
        'id', p.id,
        'username', p.username,
        'display_name', p.display_name,
        'avatar_url', p.avatar_url
    )
    from public.conversation_typing t
    join public.profiles p on p.id = t.user_id
    where t.conversation_id = p_conversation
      and t.user_id <> auth.uid()
      and t.updated_at > now() - interval '6 seconds'
      and public.is_conversation_member(p_conversation, auth.uid());
$$;

create or replace function public.send_direct_message(
    p_conversation uuid,
    p_body text default '',
    p_kind text default 'text',
    p_audio_url text default null,
    p_audio_duration_ms integer default null,
    p_reply_to_id uuid default null,
    p_client_message_id text default null
)
returns public.messages
language plpgsql
security definer
set search_path = public
as $$
declare
    me uuid := auth.uid();
    parent_conversation uuid;
    inserted public.messages;
begin
    if me is null then
        raise exception 'not authenticated';
    end if;
    if not public.is_conversation_member(p_conversation, me) then
        raise exception 'not a conversation member';
    end if;
    if p_kind not in ('text', 'voice') then
        raise exception 'invalid message kind';
    end if;
    if p_kind = 'text' and length(trim(coalesce(p_body, ''))) = 0 then
        raise exception 'message is empty';
    end if;
    if p_kind = 'voice' and nullif(trim(coalesce(p_audio_url, '')), '') is null then
        raise exception 'voice note has no audio';
    end if;

    if p_client_message_id is not null then
        select * into inserted from public.messages
        where conversation_id = p_conversation
          and sender_id = me
          and client_message_id = p_client_message_id
        limit 1;
        if found then
            return inserted;
        end if;
    end if;

    if p_reply_to_id is not null then
        select conversation_id into parent_conversation
        from public.messages where id = p_reply_to_id;
        if parent_conversation is null or parent_conversation <> p_conversation then
            raise exception 'reply target is not in this conversation';
        end if;
    end if;

    insert into public.messages (
        conversation_id, sender_id, body, kind, audio_url, audio_duration_ms,
        reply_to_id, client_message_id
    ) values (
        p_conversation, me, coalesce(p_body, ''), p_kind, p_audio_url,
        p_audio_duration_ms, p_reply_to_id, nullif(p_client_message_id, '')
    )
    returning * into inserted;
    return inserted;
end;
$$;

grant select, insert, update, delete on public.conversation_typing to authenticated;
grant execute on function public.send_direct_message(uuid, text, text, text, integer, uuid, text) to authenticated;
grant execute on function public.get_group_candidates() to authenticated;
grant execute on function public.create_group_conversation(text, uuid[]) to authenticated;
grant execute on function public.add_group_members(uuid, uuid[]) to authenticated;
grant execute on function public.accept_conversation_request(uuid) to authenticated;
grant execute on function public.decline_conversation_request(uuid) to authenticated;
grant execute on function public.remove_group_member(uuid, uuid) to authenticated;
grant execute on function public.leave_group(uuid) to authenticated;
grant execute on function public.update_group_conversation(uuid, text, text) to authenticated;
grant execute on function public.set_conversation_typing(uuid, boolean) to authenticated;
grant execute on function public.get_typing_users(uuid) to authenticated;
