create or replace function public.validate_message_reply()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    parent_conversation uuid;
begin
    if new.reply_to_id is null then
        return new;
    end if;
    select conversation_id into parent_conversation
    from public.messages where id = new.reply_to_id;
    if parent_conversation is null or parent_conversation <> new.conversation_id then
        raise exception 'reply target is not in this conversation';
    end if;
    return new;
end;
$$;

drop trigger if exists messages_reply_guard on public.messages;
create trigger messages_reply_guard
    before insert or update of reply_to_id on public.messages
    for each row execute function public.validate_message_reply();
