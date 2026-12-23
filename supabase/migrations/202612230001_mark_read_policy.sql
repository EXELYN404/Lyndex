-- Let a member clear their own unread counter. The app updates last_read_at
-- directly, but the original schema only granted SELECT on conversation_members.
grant update (last_read_at) on public.conversation_members to authenticated;

drop policy if exists "members update own last read" on public.conversation_members;
create policy "members update own last read" on public.conversation_members
    for update
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);
