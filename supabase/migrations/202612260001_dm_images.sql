-- Image messages in direct and group chats.
alter table public.messages
    add column if not exists image_url text;

alter table public.messages drop constraint if exists messages_kind_check;
alter table public.messages drop constraint if exists messages_content_present_check;
alter table public.messages
    add constraint messages_kind_check check (kind in ('text', 'voice', 'image')),
    add constraint messages_content_present_check check (
        (kind = 'text' and length(trim(body)) > 0)
        or (kind = 'voice' and audio_url is not null)
        or (kind = 'image' and image_url is not null)
    );

drop function if exists public.send_direct_message(uuid, text, text, text, integer, uuid, text);

create or replace function public.send_direct_message(
    p_conversation uuid,
    p_body text default '',
    p_kind text default 'text',
    p_audio_url text default null,
    p_audio_duration_ms integer default null,
    p_reply_to_id uuid default null,
    p_image_url text default null,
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
    if p_kind not in ('text', 'voice', 'image') then
        raise exception 'invalid message kind';
    end if;
    if p_kind = 'text' and length(trim(coalesce(p_body, ''))) = 0 then
        raise exception 'message is empty';
    end if;
    if p_kind = 'voice' and nullif(trim(coalesce(p_audio_url, '')), '') is null then
        raise exception 'voice note has no audio';
    end if;
    if p_kind = 'image' and nullif(trim(coalesce(p_image_url, '')), '') is null then
        raise exception 'image message has no image';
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
        image_url, reply_to_id, client_message_id
    ) values (
        p_conversation, me, coalesce(p_body, ''), p_kind, p_audio_url,
        p_audio_duration_ms, p_image_url, p_reply_to_id, nullif(p_client_message_id, '')
    )
    returning * into inserted;
    return inserted;
end;
$$;

grant execute on function public.send_direct_message(uuid, text, text, text, integer, uuid, text, text) to authenticated;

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
        'image_url', m.image_url,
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
                'display_name', parent_author.display_name,
                'image_url', parent.image_url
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
