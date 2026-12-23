-- Include the parent photo in reply metadata so quote panels can show a thumbnail.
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
