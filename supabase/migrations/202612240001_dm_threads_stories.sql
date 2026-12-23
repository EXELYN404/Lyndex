-- Direct-message replies, reactions and voice notes.
alter table public.messages
    add column if not exists reply_to_id uuid references public.messages (id) on delete set null,
    add column if not exists kind text not null default 'text',
    add column if not exists audio_url text,
    add column if not exists audio_duration_ms integer,
    add column if not exists like_count integer not null default 0;

alter table public.messages drop constraint if exists messages_body_not_blank;
alter table public.messages drop constraint if exists messages_kind_check;
alter table public.messages drop constraint if exists messages_content_present_check;
alter table public.messages
    add constraint messages_kind_check check (kind in ('text', 'voice')),
    add constraint messages_content_present_check check (
        (kind = 'text' and length(trim(body)) > 0)
        or (kind = 'voice' and audio_url is not null)
    );

create index if not exists messages_reply_to_idx on public.messages (reply_to_id);

create table if not exists public.message_reactions (
    message_id uuid not null references public.messages (id) on delete cascade,
    user_id uuid not null references public.profiles (id) on delete cascade,
    emoji text not null default '❤️',
    created_at timestamptz not null default now(),
    primary key (message_id, user_id)
);

alter table public.message_reactions enable row level security;

drop policy if exists "message reactions visible to members" on public.message_reactions;
create policy "message reactions visible to members" on public.message_reactions
    for select using (
        exists (
            select 1 from public.messages m
            where m.id = message_id
              and public.is_conversation_member(m.conversation_id, auth.uid())
        )
    );

drop policy if exists "members react to messages" on public.message_reactions;
create policy "members react to messages" on public.message_reactions
    for all using (auth.uid() = user_id) with check (
        auth.uid() = user_id
        and exists (
            select 1 from public.messages m
            where m.id = message_id
              and public.is_conversation_member(m.conversation_id, auth.uid())
        )
    );

create or replace function public.on_message_reaction_change()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    if tg_op = 'INSERT' then
        update public.messages set like_count = like_count + 1 where id = new.message_id;
    elsif tg_op = 'DELETE' then
        update public.messages set like_count = greatest(0, like_count - 1) where id = old.message_id;
    end if;
    return null;
end;
$$;

drop trigger if exists message_reactions_change on public.message_reactions;
create trigger message_reactions_change
    after insert or delete on public.message_reactions
    for each row execute function public.on_message_reaction_change();

create or replace function public.send_direct_message(
    p_conversation uuid,
    p_body text default '',
    p_kind text default 'text',
    p_audio_url text default null,
    p_audio_duration_ms integer default null,
    p_reply_to_id uuid default null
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
    if p_reply_to_id is not null then
        select conversation_id into parent_conversation
        from public.messages where id = p_reply_to_id;
        if parent_conversation is null or parent_conversation <> p_conversation then
            raise exception 'reply target is not in this conversation';
        end if;
    end if;

    insert into public.messages (
        conversation_id, sender_id, body, kind, audio_url, audio_duration_ms, reply_to_id
    ) values (
        p_conversation, me, coalesce(p_body, ''), p_kind, p_audio_url,
        p_audio_duration_ms, p_reply_to_id
    )
    returning * into inserted;
    return inserted;
end;
$$;

create or replace function public.toggle_message_reaction(p_message uuid, p_emoji text default '❤️')
returns integer
language plpgsql
security definer
set search_path = public
as $$
declare
    me uuid := auth.uid();
    conversation uuid;
    current_emoji text;
    total integer;
begin
    select conversation_id into conversation from public.messages where id = p_message;
    if conversation is null or not public.is_conversation_member(conversation, me) then
        raise exception 'message not found';
    end if;
    select emoji into current_emoji from public.message_reactions
    where message_id = p_message and user_id = me;
    if current_emoji is null then
        insert into public.message_reactions (message_id, user_id, emoji)
        values (p_message, me, coalesce(nullif(p_emoji, ''), '❤️'));
    else
        delete from public.message_reactions where message_id = p_message and user_id = me;
    end if;
    select like_count into total from public.messages where id = p_message;
    return coalesce(total, 0);
end;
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

-- DM messages are not part of the in-app activity feed.
create or replace function public.on_message_insert()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    update public.conversations set updated_at = now() where id = new.conversation_id;
    return new;
end;
$$;

delete from public.notifications where type = 'message';

-- Comment threads, likes and X-style replies.
alter table public.comments
    add column if not exists parent_id uuid references public.comments (id) on delete cascade,
    add column if not exists like_count integer not null default 0;

create index if not exists comments_parent_idx on public.comments (parent_id, created_at);
create index if not exists comments_post_parent_idx on public.comments (post_id, parent_id, created_at);

create table if not exists public.comment_likes (
    comment_id uuid not null references public.comments (id) on delete cascade,
    user_id uuid not null references public.profiles (id) on delete cascade,
    created_at timestamptz not null default now(),
    primary key (comment_id, user_id)
);

create index if not exists comment_likes_user_idx on public.comment_likes (user_id, created_at desc);
alter table public.comment_likes enable row level security;

drop policy if exists "comment likes readable with post" on public.comment_likes;
create policy "comment likes readable with post" on public.comment_likes
    for select using (
        exists (
            select 1 from public.comments c
            join public.posts p on p.id = c.post_id
            where c.id = comment_id
              and public.can_view_post(p.author_id, p.visibility)
        )
    );

drop policy if exists "users create own comment likes" on public.comment_likes;
create policy "users create own comment likes" on public.comment_likes
    for insert with check (
        auth.uid() = user_id
        and exists (
            select 1 from public.comments c
            join public.posts p on p.id = c.post_id
            where c.id = comment_id
              and public.can_view_post(p.author_id, p.visibility)
        )
    );

drop policy if exists "users delete own comment likes" on public.comment_likes;
create policy "users delete own comment likes" on public.comment_likes
    for delete using (auth.uid() = user_id);

create or replace function public.validate_comment_parent()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    parent_post uuid;
begin
    if new.parent_id is null then
        return new;
    end if;
    select post_id into parent_post from public.comments where id = new.parent_id;
    if parent_post is null or parent_post <> new.post_id then
        raise exception 'reply target is not in this post';
    end if;
    if new.parent_id = new.id then
        raise exception 'comment cannot reply to itself';
    end if;
    return new;
end;
$$;

drop trigger if exists comments_parent_guard on public.comments;
create trigger comments_parent_guard
    before insert or update of parent_id on public.comments
    for each row execute function public.validate_comment_parent();

create or replace function public.on_comment_like_change()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    comment_author uuid;
    comment_post uuid;
begin
    select author_id, post_id into comment_author, comment_post
    from public.comments where id = coalesce(new.comment_id, old.comment_id);

    if tg_op = 'INSERT' then
        update public.comments set like_count = like_count + 1 where id = new.comment_id;
        if comment_author is not null and comment_author <> new.user_id then
            insert into public.notifications (user_id, actor_id, type, post_id, comment_id)
            values (comment_author, new.user_id, 'comment_like', comment_post, new.comment_id)
            on conflict do nothing;
        end if;
    elsif tg_op = 'DELETE' then
        update public.comments set like_count = greatest(0, like_count - 1) where id = old.comment_id;
        delete from public.notifications
        where type = 'comment_like' and user_id = comment_author
          and actor_id = old.user_id and comment_id = old.comment_id;
    end if;
    return null;
end;
$$;

drop trigger if exists comment_likes_change on public.comment_likes;
create trigger comment_likes_change
    after insert or delete on public.comment_likes
    for each row execute function public.on_comment_like_change();

create or replace function public.on_comment_change()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    post_author uuid;
    parent_author uuid;
begin
    select author_id into post_author from public.posts where id = coalesce(new.post_id, old.post_id);

    if tg_op = 'INSERT' then
        update public.posts set comment_count = comment_count + 1 where id = new.post_id;
        if new.parent_id is not null then
            select author_id into parent_author from public.comments where id = new.parent_id;
            if parent_author is not null and parent_author <> new.author_id then
                insert into public.notifications (user_id, actor_id, type, post_id, comment_id)
                values (parent_author, new.author_id, 'reply', new.post_id, new.id)
                on conflict do nothing;
            end if;
        elsif post_author is not null and post_author <> new.author_id then
            insert into public.notifications (user_id, actor_id, type, post_id, comment_id)
            values (post_author, new.author_id, 'comment', new.post_id, new.id)
            on conflict do nothing;
        end if;
    elsif tg_op = 'DELETE' then
        update public.posts set comment_count = greatest(0, comment_count - 1) where id = old.post_id;
        delete from public.notifications where comment_id = old.id;
    end if;
    return null;
end;
$$;

create or replace function public.toggle_comment_like(p_comment uuid)
returns integer
language plpgsql
security definer
set search_path = public
as $$
declare
    me uuid := auth.uid();
    liked boolean;
    total integer;
begin
    if not exists (
        select 1 from public.comments c
        join public.posts p on p.id = c.post_id
        where c.id = p_comment and public.can_view_post(p.author_id, p.visibility)
    ) then
        raise exception 'comment not found';
    end if;
    select exists (
        select 1 from public.comment_likes where comment_id = p_comment and user_id = me
    ) into liked;
    if liked then
        delete from public.comment_likes where comment_id = p_comment and user_id = me;
    else
        insert into public.comment_likes (comment_id, user_id) values (p_comment, me);
    end if;
    select like_count into total from public.comments where id = p_comment;
    return coalesce(total, 0);
end;
$$;

-- Notifications: allow threaded replies and comment likes, but never DM rows.
alter table public.notifications drop constraint if exists notifications_type_check;
alter table public.notifications
    add constraint notifications_type_check
    check (type in ('like', 'comment', 'follow', 'mention', 'reply', 'comment_like'));

create unique index if not exists notifications_reply_key
    on public.notifications (user_id, actor_id, comment_id) where type = 'reply';
create unique index if not exists notifications_comment_like_key
    on public.notifications (user_id, actor_id, comment_id) where type = 'comment_like';

drop policy if exists "comments readable with post" on public.comments;
create policy "comments readable with post" on public.comments
    for select using (
        exists (
            select 1 from public.posts p
            where p.id = post_id and public.can_view_post(p.author_id, p.visibility)
        )
    );

drop policy if exists "users create comments on visible posts" on public.comments;
create policy "users create comments on visible posts" on public.comments
    for insert with check (
        auth.uid() = author_id
        and exists (
            select 1 from public.posts p
            where p.id = post_id and public.can_view_post(p.author_id, p.visibility)
        )
    );

-- Stories are local Lyndex stories, not federated ActivityPub objects.
create table if not exists public.stories (
    id uuid primary key default gen_random_uuid(),
    author_id uuid not null references public.profiles (id) on delete cascade,
    media_url text not null,
    media_type text not null default 'image' check (media_type in ('image', 'video')),
    caption text not null default '',
    visibility text not null default 'followers' check (visibility in ('public', 'followers')),
    created_at timestamptz not null default now(),
    expires_at timestamptz not null default (now() + interval '24 hours')
);

create index if not exists stories_author_created_idx on public.stories (author_id, created_at desc);
create index if not exists stories_active_idx on public.stories (expires_at, created_at desc);

create table if not exists public.story_views (
    story_id uuid not null references public.stories (id) on delete cascade,
    viewer_id uuid not null references public.profiles (id) on delete cascade,
    viewed_at timestamptz not null default now(),
    primary key (story_id, viewer_id)
);

alter table public.stories enable row level security;
alter table public.story_views enable row level security;

drop policy if exists "stories readable to audience" on public.stories;
create policy "stories readable to audience" on public.stories
    for select using (
        author_id = auth.uid()
        or (
            expires_at > now()
            and (
                visibility = 'public'
                or exists (
                    select 1 from public.follows f
                    where f.follower_id = auth.uid() and f.following_id = author_id
                )
            )
        )
    );

drop policy if exists "users create own stories" on public.stories;
create policy "users create own stories" on public.stories
    for insert with check (auth.uid() = author_id);

drop policy if exists "users delete own stories" on public.stories;
create policy "users delete own stories" on public.stories
    for delete using (auth.uid() = author_id);

drop policy if exists "story views visible to owner" on public.story_views;
create policy "story views visible to owner" on public.story_views
    for select using (
        viewer_id = auth.uid()
        or exists (select 1 from public.stories s where s.id = story_id and s.author_id = auth.uid())
    );

drop policy if exists "users record own story views" on public.story_views;
create policy "users record own story views" on public.story_views
    for insert with check (viewer_id = auth.uid());

create or replace function public.get_stories()
returns setof jsonb
language sql
stable
security definer
set search_path = public
as $$
    select jsonb_build_object(
        'id', s.id,
        'media_url', s.media_url,
        'media_type', s.media_type,
        'caption', s.caption,
        'visibility', s.visibility,
        'created_at', s.created_at,
        'expires_at', s.expires_at,
        'seen', exists (
            select 1 from public.story_views v
            where v.story_id = s.id and v.viewer_id = auth.uid()
        ),
        'view_count', (
            select count(*)::integer from public.story_views v where v.story_id = s.id
        ),
        'author', jsonb_build_object(
            'id', p.id,
            'username', p.username,
            'display_name', p.display_name,
            'avatar_url', p.avatar_url
        )
    )
    from public.stories s
    join public.profiles p on p.id = s.author_id
    where s.expires_at > now()
      and (
          s.author_id = auth.uid()
          or s.visibility = 'public'
          or exists (
              select 1 from public.follows f
              where f.follower_id = auth.uid() and f.following_id = s.author_id
          )
      )
    order by s.created_at asc;
$$;

create or replace function public.mark_story_view(p_story uuid)
returns integer
language sql
security definer
set search_path = public
as $$
    insert into public.story_views (story_id, viewer_id)
    select p_story, auth.uid()
    where exists (
        select 1 from public.stories s
        where s.id = p_story and s.expires_at > now()
    )
    on conflict (story_id, viewer_id) do nothing;
    select count(*)::integer from public.story_views where story_id = p_story;
$$;

create or replace function public.get_story_viewers(p_story uuid)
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
        'avatar_url', p.avatar_url,
        'viewed_at', v.viewed_at
    )
    from public.story_views v
    join public.profiles p on p.id = v.viewer_id
    where v.story_id = p_story
      and exists (select 1 from public.stories s where s.id = p_story and s.author_id = auth.uid())
    order by v.viewed_at desc;
$$;

-- Profile collections stay private; only the owner may request them.
drop policy if exists "likes are readable" on public.likes;
create policy "likes are readable by owner" on public.likes
    for select using (auth.uid() = user_id);

grant select, insert, delete on public.message_reactions to authenticated;
grant select, insert, delete on public.comment_likes to authenticated;
grant select, insert, delete on public.stories to authenticated;
grant select, insert on public.story_views to authenticated;
grant execute on function public.send_direct_message(uuid, text, text, text, integer, uuid) to authenticated;
grant execute on function public.toggle_message_reaction(uuid, text) to authenticated;
grant execute on function public.toggle_comment_like(uuid) to authenticated;
grant execute on function public.get_stories() to authenticated;
grant execute on function public.mark_story_view(uuid) to authenticated;
grant execute on function public.get_story_viewers(uuid) to authenticated;

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
    'media',
    'media',
    true,
    52428800,
    array[
        'image/jpeg', 'image/png', 'image/webp', 'image/gif', 'image/heic', 'image/heif',
        'video/mp4', 'video/quicktime', 'audio/mp4', 'audio/m4a', 'audio/aac',
        'audio/mpeg', 'audio/ogg'
    ]
)
on conflict (id) do update set
    public = excluded.public,
    file_size_limit = excluded.file_size_limit,
    allowed_mime_types = excluded.allowed_mime_types;
