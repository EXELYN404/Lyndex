-- Per-message delivery/read receipts for WhatsApp-style ticks.
alter table public.messages
    add column if not exists delivered_at timestamptz,
    add column if not exists read_at timestamptz;

create index if not exists messages_undelivered_idx
    on public.messages (conversation_id)
    where delivered_at is null;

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
        'created_at', m.created_at,
        'delivered_at', m.delivered_at,
        'read_at', m.read_at,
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

-- Called by the recipient's app when it syncs conversations. It only touches messages
-- sent by the other participant, so a sender can never mark their own message delivered.
create or replace function public.mark_conversation_delivered(
    p_conversation uuid default null
)
returns integer
language sql
security definer
set search_path = public
as $$
    with updated as (
        update public.messages m
        set delivered_at = now()
        where m.delivered_at is null
          and m.sender_id <> auth.uid()
          and exists (
              select 1 from public.conversation_members cm
              where cm.conversation_id = m.conversation_id
                and cm.user_id = auth.uid()
          )
          and (p_conversation is null or m.conversation_id = p_conversation)
        returning 1
    )
    select count(*)::integer from updated;
$$;

-- Opening a chat clears its unread count and marks the other participant's messages
-- delivered + read. Using the server clock avoids client clock skew.
create or replace function public.mark_conversation_read(
    p_conversation uuid
)
returns integer
language sql
security definer
set search_path = public
as $$
    with member as (
        update public.conversation_members
        set last_read_at = now()
        where conversation_id = p_conversation
          and user_id = auth.uid()
        returning 1
    ),
    updated as (
        update public.messages m
        set delivered_at = coalesce(m.delivered_at, now()),
            read_at = coalesce(m.read_at, now())
        where m.conversation_id = p_conversation
          and m.sender_id <> auth.uid()
          and exists (
              select 1 from public.conversation_members cm
              where cm.conversation_id = p_conversation
                and cm.user_id = auth.uid()
          )
        returning 1
    )
    select ((select count(*) from member) + (select count(*) from updated))::integer;
$$;

grant execute on function public.mark_conversation_delivered(uuid) to authenticated;
grant execute on function public.mark_conversation_read(uuid) to authenticated;
