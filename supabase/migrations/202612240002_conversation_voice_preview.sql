create or replace function public.get_conversations()
returns setof jsonb
language sql
stable
security definer
set search_path = public
as $$
    select jsonb_build_object(
        'id', c.id,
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
            where cm.conversation_id = c.id and cm.user_id <> auth.uid()
            limit 1
        ),
        'last_message', (
            select jsonb_build_object(
                'id', m.id,
                'body', m.body,
                'kind', m.kind,
                'audio_duration_ms', m.audio_duration_ms,
                'sender_id', m.sender_id,
                'created_at', m.created_at
            )
            from public.messages m
            where m.conversation_id = c.id
            order by m.created_at desc
            limit 1
        ),
        'unread_count', (
            select count(*)
            from public.messages m
            where m.conversation_id = c.id
              and m.sender_id <> auth.uid()
              and m.created_at > coalesce((
                  select cm.last_read_at
                  from public.conversation_members cm
                  where cm.conversation_id = c.id and cm.user_id = auth.uid()
              ), 'epoch'::timestamptz)
        )
    )
    from public.conversations c
    where public.is_conversation_member(c.id, auth.uid())
    order by c.updated_at desc;
$$;
