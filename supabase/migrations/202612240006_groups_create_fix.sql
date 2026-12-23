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
    member_id uuid;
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

    foreach member_id in array p_member_ids loop
        if not exists (select 1 from public.profiles where id = member_id) then
            raise exception 'user not found';
        end if;
        if not exists (
            select 1 from public.follows mine
            join public.follows theirs
              on theirs.follower_id = member_id and theirs.following_id = me
            where mine.follower_id = me and mine.following_id = member_id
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
    select new_id, member_row, 'member', 'active'
    from unnest(p_member_ids) as member_row
    on conflict (conversation_id, user_id) do nothing;

    select count(*) into member_count
    from public.conversation_members
    where conversation_id = new_id and status = 'active';

    insert into public.messages (conversation_id, sender_id, body, kind)
    values (new_id, me, 'created the group', 'system');

    return new_id;
end;
$$;
