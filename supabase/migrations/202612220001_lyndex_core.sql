-- Lyndex centralized social backend.
-- One account system, one database, no federation and no server picker.

create extension if not exists pgcrypto;
create extension if not exists citext;

create table if not exists public.profiles (
    id uuid primary key references auth.users (id) on delete cascade,
    username citext not null,
    display_name text not null default '',
    bio text not null default '',
    avatar_url text,
    banner_url text,
    website text,
    is_private boolean not null default false,
    follower_count integer not null default 0,
    following_count integer not null default 0,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint profiles_username_format check (username::text ~ '^[A-Za-z0-9_.]{3,30}$')
);

create unique index if not exists profiles_username_key on public.profiles (username);

create table if not exists public.posts (
    id uuid primary key default gen_random_uuid(),
    author_id uuid not null references public.profiles (id) on delete cascade,
    caption text not null default '',
    visibility text not null default 'public'
        check (visibility in ('public', 'followers', 'private')),
    like_count integer not null default 0,
    comment_count integer not null default 0,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists posts_created_at_idx on public.posts (created_at desc);
create index if not exists posts_author_created_idx on public.posts (author_id, created_at desc);

create table if not exists public.post_media (
    id uuid primary key default gen_random_uuid(),
    post_id uuid not null references public.posts (id) on delete cascade,
    url text not null,
    alt_text text not null default '',
    width integer,
    height integer,
    position integer not null default 0,
    created_at timestamptz not null default now()
);

create index if not exists post_media_post_idx on public.post_media (post_id, position);

create table if not exists public.follows (
    follower_id uuid not null references public.profiles (id) on delete cascade,
    following_id uuid not null references public.profiles (id) on delete cascade,
    created_at timestamptz not null default now(),
    primary key (follower_id, following_id),
    constraint follows_no_self check (follower_id <> following_id)
);

create index if not exists follows_following_idx on public.follows (following_id);

create table if not exists public.likes (
    post_id uuid not null references public.posts (id) on delete cascade,
    user_id uuid not null references public.profiles (id) on delete cascade,
    created_at timestamptz not null default now(),
    primary key (post_id, user_id)
);

create index if not exists likes_user_idx on public.likes (user_id, created_at desc);

create table if not exists public.comments (
    id uuid primary key default gen_random_uuid(),
    post_id uuid not null references public.posts (id) on delete cascade,
    author_id uuid not null references public.profiles (id) on delete cascade,
    body text not null,
    created_at timestamptz not null default now(),
    constraint comments_body_not_blank check (length(trim(body)) > 0)
);

create index if not exists comments_post_created_idx on public.comments (post_id, created_at);

create table if not exists public.bookmarks (
    user_id uuid not null references public.profiles (id) on delete cascade,
    post_id uuid not null references public.posts (id) on delete cascade,
    created_at timestamptz not null default now(),
    primary key (user_id, post_id)
);

create table if not exists public.conversations (
    id uuid primary key default gen_random_uuid(),
    created_by uuid not null references public.profiles (id) on delete cascade,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.conversation_members (
    conversation_id uuid not null references public.conversations (id) on delete cascade,
    user_id uuid not null references public.profiles (id) on delete cascade,
    joined_at timestamptz not null default now(),
    last_read_at timestamptz not null default now(),
    primary key (conversation_id, user_id)
);

create index if not exists conversation_members_user_idx on public.conversation_members (user_id);

create table if not exists public.messages (
    id uuid primary key default gen_random_uuid(),
    conversation_id uuid not null references public.conversations (id) on delete cascade,
    sender_id uuid not null references public.profiles (id) on delete cascade,
    body text not null,
    created_at timestamptz not null default now(),
    edited_at timestamptz,
    constraint messages_body_not_blank check (length(trim(body)) > 0)
);

create index if not exists messages_conversation_created_idx on public.messages (conversation_id, created_at desc);

create table if not exists public.notifications (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.profiles (id) on delete cascade,
    actor_id uuid references public.profiles (id) on delete cascade,
    type text not null check (type in ('like', 'comment', 'follow', 'message', 'mention')),
    post_id uuid references public.posts (id) on delete cascade,
    comment_id uuid references public.comments (id) on delete cascade,
    conversation_id uuid references public.conversations (id) on delete cascade,
    is_read boolean not null default false,
    created_at timestamptz not null default now()
);

create index if not exists notifications_user_created_idx on public.notifications (user_id, created_at desc);
create unique index if not exists notifications_like_key
    on public.notifications (user_id, actor_id, post_id) where type = 'like';
create unique index if not exists notifications_comment_key
    on public.notifications (user_id, actor_id, comment_id) where type = 'comment';
create unique index if not exists notifications_follow_key
    on public.notifications (user_id, actor_id) where type = 'follow';

create table if not exists public.blocks (
    blocker_id uuid not null references public.profiles (id) on delete cascade,
    blocked_id uuid not null references public.profiles (id) on delete cascade,
    created_at timestamptz not null default now(),
    primary key (blocker_id, blocked_id),
    constraint blocks_no_self check (blocker_id <> blocked_id)
);

create table if not exists public.reports (
    id uuid primary key default gen_random_uuid(),
    reporter_id uuid not null references public.profiles (id) on delete cascade,
    target_type text not null check (target_type in ('post', 'user', 'comment', 'message')),
    target_id uuid not null,
    reason text not null,
    details text not null default '',
    status text not null default 'open' check (status in ('open', 'reviewing', 'resolved', 'dismissed')),
    created_at timestamptz not null default now()
);

create table if not exists public.device_tokens (
    user_id uuid not null references public.profiles (id) on delete cascade,
    token text not null,
    platform text not null check (platform in ('android', 'ios', 'web')),
    updated_at timestamptz not null default now(),
    primary key (user_id, token)
);

create or replace function public.set_updated_at()
returns trigger
language plpgsql
as $$
begin
    new.updated_at = now();
    return new;
end;
$$;

create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    base text;
    candidate text;
    suffix integer := 0;
begin
    base := lower(coalesce(new.raw_user_meta_data ->> 'username', ''));
    base := regexp_replace(base, '[^a-z0-9_.]', '', 'g');
    if length(base) < 3 then
        base := 'user_' || substr(new.id::text, 1, 8);
    end if;

    candidate := base;
    while exists (select 1 from public.profiles where username = candidate) loop
        suffix := suffix + 1;
        candidate := base || '_' || substr(md5(new.id::text || suffix::text), 1, 4);
    end loop;

    insert into public.profiles (id, username, display_name)
    values (
        new.id,
        candidate,
        coalesce(nullif(new.raw_user_meta_data ->> 'display_name', ''), candidate)
    )
    on conflict (id) do nothing;

    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function public.handle_new_user();

create or replace function public.can_view_post(p_author uuid, p_visibility text)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select case
        when p_author = auth.uid() then true
        when exists (
            select 1 from public.blocks b
            where (b.blocker_id = auth.uid() and b.blocked_id = p_author)
               or (b.blocker_id = p_author and b.blocked_id = auth.uid())
        ) then false
        when p_visibility = 'public' then true
        when p_visibility = 'followers' then exists (
            select 1 from public.follows f
            where f.follower_id = auth.uid() and f.following_id = p_author
        )
        else false
    end;
$$;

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
    );
$$;

create or replace function public.create_direct_conversation(p_other_user uuid)
returns uuid
language plpgsql
security definer
set search_path = public
as $$
declare
    me uuid := auth.uid();
    found_id uuid;
begin
    if me is null then
        raise exception 'not authenticated';
    end if;
    if p_other_user = me then
        raise exception 'cannot message yourself';
    end if;
    if not exists (select 1 from public.profiles where id = p_other_user) then
        raise exception 'user not found';
    end if;

    select c.id into found_id
    from public.conversations c
    join public.conversation_members m1
      on m1.conversation_id = c.id and m1.user_id = me
    join public.conversation_members m2
      on m2.conversation_id = c.id and m2.user_id = p_other_user
    where (select count(*) from public.conversation_members m where m.conversation_id = c.id) = 2
    limit 1;

    if found_id is null then
        insert into public.conversations (created_by) values (me) returning id into found_id;
        insert into public.conversation_members (conversation_id, user_id)
        values (found_id, me), (found_id, p_other_user);
    end if;

    return found_id;
end;
$$;

create or replace function public.get_feed(p_limit integer default 30, p_before timestamptz default now())
returns setof jsonb
language sql
stable
security definer
set search_path = public
as $$
    select jsonb_build_object(
        'id', p.id,
        'caption', p.caption,
        'visibility', p.visibility,
        'like_count', p.like_count,
        'comment_count', p.comment_count,
        'created_at', p.created_at,
        'author', jsonb_build_object(
            'id', pr.id,
            'username', pr.username,
            'display_name', pr.display_name,
            'avatar_url', pr.avatar_url
        ),
        'media', coalesce((
            select jsonb_agg(jsonb_build_object(
                'id', m.id,
                'url', m.url,
                'alt_text', m.alt_text,
                'width', m.width,
                'height', m.height,
                'position', m.position
            ) order by m.position)
            from public.post_media m where m.post_id = p.id
        ), '[]'::jsonb),
        'liked', exists (
            select 1 from public.likes l where l.post_id = p.id and l.user_id = auth.uid()
        ),
        'bookmarked', exists (
            select 1 from public.bookmarks b where b.post_id = p.id and b.user_id = auth.uid()
        )
    )
    from public.posts p
    join public.profiles pr on pr.id = p.author_id
    where p.created_at < coalesce(p_before, now())
      and public.can_view_post(p.author_id, p.visibility)
      and (
          p.author_id = auth.uid()
          or exists (
              select 1 from public.follows f
              where f.follower_id = auth.uid() and f.following_id = p.author_id
          )
      )
    order by p.created_at desc
    limit greatest(1, least(coalesce(p_limit, 30), 100));
$$;

create or replace function public.get_explore(
    p_limit integer default 30,
    p_offset integer default 0
)
returns setof jsonb
language sql
stable
security definer
set search_path = public
as $$
    select jsonb_build_object(
        'id', p.id,
        'caption', p.caption,
        'like_count', p.like_count,
        'comment_count', p.comment_count,
        'created_at', p.created_at,
        'author', jsonb_build_object(
            'id', pr.id,
            'username', pr.username,
            'display_name', pr.display_name,
            'avatar_url', pr.avatar_url
        ),
        'media', coalesce((
            select jsonb_agg(jsonb_build_object(
                'id', m.id,
                'url', m.url,
                'alt_text', m.alt_text,
                'width', m.width,
                'height', m.height,
                'position', m.position
            ) order by m.position)
            from public.post_media m where m.post_id = p.id
        ), '[]'::jsonb),
        'liked', exists (
            select 1 from public.likes l where l.post_id = p.id and l.user_id = auth.uid()
        ),
        'bookmarked', exists (
            select 1 from public.bookmarks b where b.post_id = p.id and b.user_id = auth.uid()
        )
    )
    from public.posts p
    join public.profiles pr on pr.id = p.author_id
    where p.visibility = 'public'
      and public.can_view_post(p.author_id, p.visibility)
    order by p.created_at desc
    offset greatest(coalesce(p_offset, 0), 0)
    limit greatest(1, least(coalesce(p_limit, 30), 100));
$$;

create or replace function public.get_profile_posts(
    p_username text,
    p_limit integer default 30,
    p_before timestamptz default now()
)
returns setof jsonb
language sql
stable
security definer
set search_path = public
as $$
    select jsonb_build_object(
        'id', p.id,
        'caption', p.caption,
        'visibility', p.visibility,
        'like_count', p.like_count,
        'comment_count', p.comment_count,
        'created_at', p.created_at,
        'author', jsonb_build_object(
            'id', pr.id,
            'username', pr.username,
            'display_name', pr.display_name,
            'avatar_url', pr.avatar_url
        ),
        'media', coalesce((
            select jsonb_agg(jsonb_build_object(
                'id', m.id,
                'url', m.url,
                'alt_text', m.alt_text,
                'width', m.width,
                'height', m.height,
                'position', m.position
            ) order by m.position)
            from public.post_media m where m.post_id = p.id
        ), '[]'::jsonb),
        'liked', exists (
            select 1 from public.likes l where l.post_id = p.id and l.user_id = auth.uid()
        ),
        'bookmarked', exists (
            select 1 from public.bookmarks b where b.post_id = p.id and b.user_id = auth.uid()
        )
    )
    from public.posts p
    join public.profiles pr on pr.id = p.author_id
    where pr.username = p_username
      and p.created_at < coalesce(p_before, now())
      and public.can_view_post(p.author_id, p.visibility)
    order by p.created_at desc
    limit greatest(1, least(coalesce(p_limit, 30), 100));
$$;

create or replace function public.get_post(p_post_id uuid)
returns jsonb
language sql
stable
security definer
set search_path = public
as $$
    select jsonb_build_object(
        'id', p.id,
        'caption', p.caption,
        'visibility', p.visibility,
        'like_count', p.like_count,
        'comment_count', p.comment_count,
        'created_at', p.created_at,
        'author', jsonb_build_object(
            'id', pr.id,
            'username', pr.username,
            'display_name', pr.display_name,
            'avatar_url', pr.avatar_url
        ),
        'media', coalesce((
            select jsonb_agg(jsonb_build_object(
                'id', m.id,
                'url', m.url,
                'alt_text', m.alt_text,
                'width', m.width,
                'height', m.height,
                'position', m.position
            ) order by m.position)
            from public.post_media m where m.post_id = p.id
        ), '[]'::jsonb),
        'liked', exists (
            select 1 from public.likes l where l.post_id = p.id and l.user_id = auth.uid()
        ),
        'bookmarked', exists (
            select 1 from public.bookmarks b where b.post_id = p.id and b.user_id = auth.uid()
        )
    )
    from public.posts p
    join public.profiles pr on pr.id = p.author_id
    where p.id = p_post_id
      and public.can_view_post(p.author_id, p.visibility)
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

create or replace function public.mark_notifications_read()
returns integer
language sql
security definer
set search_path = public
as $$
    with updated as (
        update public.notifications
        set is_read = true
        where user_id = auth.uid() and is_read = false
        returning 1
    )
    select count(*)::integer from updated;
$$;

create or replace function public.search_users(p_query text)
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
        'bio', p.bio
    )
    from public.profiles p
    where p.id <> auth.uid()
      and (
          p.username ilike '%' || coalesce(p_query, '') || '%'
          or p.display_name ilike '%' || coalesce(p_query, '') || '%'
      )
      and not exists (
          select 1 from public.blocks b
          where (b.blocker_id = auth.uid() and b.blocked_id = p.id)
             or (b.blocker_id = p.id and b.blocked_id = auth.uid())
      )
    order by p.username
    limit 20;
$$;

create or replace function public.on_follow_change()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    if tg_op = 'INSERT' then
        update public.profiles set following_count = following_count + 1 where id = new.follower_id;
        update public.profiles set follower_count = follower_count + 1 where id = new.following_id;
        insert into public.notifications (user_id, actor_id, type)
        values (new.following_id, new.follower_id, 'follow')
        on conflict do nothing;
    elsif tg_op = 'DELETE' then
        update public.profiles set following_count = greatest(0, following_count - 1) where id = old.follower_id;
        update public.profiles set follower_count = greatest(0, follower_count - 1) where id = old.following_id;
        delete from public.notifications
        where type = 'follow' and user_id = old.following_id and actor_id = old.follower_id;
    end if;
    return null;
end;
$$;

create or replace function public.on_like_change()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    post_author uuid;
begin
    select author_id into post_author from public.posts where id = coalesce(new.post_id, old.post_id);

    if tg_op = 'INSERT' then
        update public.posts set like_count = like_count + 1 where id = new.post_id;
        if post_author is not null and post_author <> new.user_id then
            insert into public.notifications (user_id, actor_id, type, post_id)
            values (post_author, new.user_id, 'like', new.post_id)
            on conflict do nothing;
        end if;
    elsif tg_op = 'DELETE' then
        update public.posts set like_count = greatest(0, like_count - 1) where id = old.post_id;
        delete from public.notifications
        where type = 'like' and user_id = post_author and actor_id = old.user_id and post_id = old.post_id;
    end if;
    return null;
end;
$$;

create or replace function public.on_comment_change()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    post_author uuid;
begin
    select author_id into post_author from public.posts where id = coalesce(new.post_id, old.post_id);

    if tg_op = 'INSERT' then
        update public.posts set comment_count = comment_count + 1 where id = new.post_id;
        if post_author is not null and post_author <> new.author_id then
            insert into public.notifications (user_id, actor_id, type, post_id, comment_id)
            values (post_author, new.author_id, 'comment', new.post_id, new.id)
            on conflict do nothing;
        end if;
    elsif tg_op = 'DELETE' then
        update public.posts set comment_count = greatest(0, comment_count - 1) where id = old.post_id;
        delete from public.notifications
        where type = 'comment' and comment_id = old.id;
    end if;
    return null;
end;
$$;

create or replace function public.on_message_insert()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    update public.conversations set updated_at = now() where id = new.conversation_id;

    insert into public.notifications (user_id, actor_id, type, conversation_id)
    select cm.user_id, new.sender_id, 'message', new.conversation_id
    from public.conversation_members cm
    where cm.conversation_id = new.conversation_id
      and cm.user_id <> new.sender_id
    on conflict do nothing;

    return new;
end;
$$;

drop trigger if exists profiles_updated_at on public.profiles;
create trigger profiles_updated_at before update on public.profiles
    for each row execute function public.set_updated_at();

drop trigger if exists posts_updated_at on public.posts;
create trigger posts_updated_at before update on public.posts
    for each row execute function public.set_updated_at();

drop trigger if exists conversations_updated_at on public.conversations;
create trigger conversations_updated_at before update on public.conversations
    for each row execute function public.set_updated_at();

drop trigger if exists follows_change on public.follows;
create trigger follows_change after insert or delete on public.follows
    for each row execute function public.on_follow_change();

drop trigger if exists likes_change on public.likes;
create trigger likes_change after insert or delete on public.likes
    for each row execute function public.on_like_change();

drop trigger if exists comments_change on public.comments;
create trigger comments_change after insert or delete on public.comments
    for each row execute function public.on_comment_change();

drop trigger if exists messages_insert on public.messages;
create trigger messages_insert after insert on public.messages
    for each row execute function public.on_message_insert();

alter table public.profiles enable row level security;
alter table public.posts enable row level security;
alter table public.post_media enable row level security;
alter table public.follows enable row level security;
alter table public.likes enable row level security;
alter table public.comments enable row level security;
alter table public.bookmarks enable row level security;
alter table public.conversations enable row level security;
alter table public.conversation_members enable row level security;
alter table public.messages enable row level security;
alter table public.notifications enable row level security;
alter table public.blocks enable row level security;
alter table public.reports enable row level security;
alter table public.device_tokens enable row level security;

drop policy if exists "profiles are readable" on public.profiles;
create policy "profiles are readable" on public.profiles
    for select using (true);

drop policy if exists "users insert own profile" on public.profiles;
create policy "users insert own profile" on public.profiles
    for insert with check (auth.uid() = id);

drop policy if exists "users update own profile" on public.profiles;
create policy "users update own profile" on public.profiles
    for update using (auth.uid() = id) with check (auth.uid() = id);

drop policy if exists "posts are readable" on public.posts;
create policy "posts are readable" on public.posts
    for select using (public.can_view_post(author_id, visibility));

drop policy if exists "users create own posts" on public.posts;
create policy "users create own posts" on public.posts
    for insert with check (auth.uid() = author_id);

drop policy if exists "users update own posts" on public.posts;
create policy "users update own posts" on public.posts
    for update using (auth.uid() = author_id) with check (auth.uid() = author_id);

drop policy if exists "users delete own posts" on public.posts;
create policy "users delete own posts" on public.posts
    for delete using (auth.uid() = author_id);

drop policy if exists "post media readable with post" on public.post_media;
create policy "post media readable with post" on public.post_media
    for select using (
        exists (select 1 from public.posts p where p.id = post_id)
    );

drop policy if exists "post media writable by post author" on public.post_media;
create policy "post media writable by post author" on public.post_media
    for all using (
        exists (select 1 from public.posts p where p.id = post_id and p.author_id = auth.uid())
    ) with check (
        exists (select 1 from public.posts p where p.id = post_id and p.author_id = auth.uid())
    );

drop policy if exists "follows are readable" on public.follows;
create policy "follows are readable" on public.follows
    for select using (true);

drop policy if exists "users create own follows" on public.follows;
create policy "users create own follows" on public.follows
    for insert with check (auth.uid() = follower_id);

drop policy if exists "users delete own follows" on public.follows;
create policy "users delete own follows" on public.follows
    for delete using (auth.uid() = follower_id);

drop policy if exists "likes are readable" on public.likes;
create policy "likes are readable" on public.likes
    for select using (true);

drop policy if exists "users create own likes" on public.likes;
create policy "users create own likes" on public.likes
    for insert with check (auth.uid() = user_id);

drop policy if exists "users delete own likes" on public.likes;
create policy "users delete own likes" on public.likes
    for delete using (auth.uid() = user_id);

drop policy if exists "comments readable with post" on public.comments;
create policy "comments readable with post" on public.comments
    for select using (
        exists (select 1 from public.posts p where p.id = post_id)
    );

drop policy if exists "users create comments on visible posts" on public.comments;
create policy "users create comments on visible posts" on public.comments
    for insert with check (
        auth.uid() = author_id
        and exists (select 1 from public.posts p where p.id = post_id)
    );

drop policy if exists "users delete own comments" on public.comments;
create policy "users delete own comments" on public.comments
    for delete using (
        auth.uid() = author_id
        or exists (select 1 from public.posts p where p.id = post_id and p.author_id = auth.uid())
    );

drop policy if exists "bookmarks are private" on public.bookmarks;
create policy "bookmarks are private" on public.bookmarks
    for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

drop policy if exists "conversations visible to members" on public.conversations;
create policy "conversations visible to members" on public.conversations
    for select using (public.is_conversation_member(id, auth.uid()));

drop policy if exists "conversation members visible to members" on public.conversation_members;
create policy "conversation members visible to members" on public.conversation_members
    for select using (public.is_conversation_member(conversation_id, auth.uid()));

drop policy if exists "messages visible to members" on public.messages;
create policy "messages visible to members" on public.messages
    for select using (public.is_conversation_member(conversation_id, auth.uid()));

drop policy if exists "members send messages" on public.messages;
create policy "members send messages" on public.messages
    for insert with check (
        auth.uid() = sender_id
        and public.is_conversation_member(conversation_id, auth.uid())
    );

drop policy if exists "senders update own messages" on public.messages;
create policy "senders update own messages" on public.messages
    for update using (auth.uid() = sender_id) with check (auth.uid() = sender_id);

drop policy if exists "senders delete own messages" on public.messages;
create policy "senders delete own messages" on public.messages
    for delete using (auth.uid() = sender_id);

drop policy if exists "notifications are private" on public.notifications;
create policy "notifications are private" on public.notifications
    for select using (auth.uid() = user_id);

drop policy if exists "users update own notifications" on public.notifications;
create policy "users update own notifications" on public.notifications
    for update using (auth.uid() = user_id) with check (auth.uid() = user_id);

drop policy if exists "blocks are private" on public.blocks;
create policy "blocks are private" on public.blocks
    for all using (auth.uid() = blocker_id) with check (auth.uid() = blocker_id);

drop policy if exists "users create reports" on public.reports;
create policy "users create reports" on public.reports
    for insert with check (auth.uid() = reporter_id);

drop policy if exists "users read own reports" on public.reports;
create policy "users read own reports" on public.reports
    for select using (auth.uid() = reporter_id);

drop policy if exists "device tokens are private" on public.device_tokens;
create policy "device tokens are private" on public.device_tokens
    for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

grant usage on schema public to anon, authenticated;
grant select on public.profiles, public.posts, public.post_media, public.follows, public.likes, public.comments to anon, authenticated;
grant select, insert, update, delete on public.posts, public.post_media, public.follows, public.likes, public.comments, public.bookmarks, public.messages, public.notifications, public.blocks, public.reports, public.device_tokens to authenticated;
grant select on public.conversations, public.conversation_members to authenticated;
grant execute on function public.get_feed(integer, timestamptz) to authenticated;
grant execute on function public.get_explore(integer, integer) to authenticated;
grant execute on function public.get_profile_posts(text, integer, timestamptz) to authenticated;
grant execute on function public.get_post(uuid) to authenticated;
grant execute on function public.get_conversations() to authenticated;
grant execute on function public.get_messages(uuid, timestamptz, integer) to authenticated;
grant execute on function public.mark_notifications_read() to authenticated;
grant execute on function public.search_users(text) to authenticated;
grant execute on function public.create_direct_conversation(uuid) to authenticated;

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
    'media',
    'media',
    true,
    52428800,
    array['image/jpeg', 'image/png', 'image/webp', 'image/gif', 'video/mp4', 'video/quicktime']
)
on conflict (id) do update set
    public = excluded.public,
    file_size_limit = excluded.file_size_limit,
    allowed_mime_types = excluded.allowed_mime_types;

drop policy if exists "lyndex media read" on storage.objects;
create policy "lyndex media read" on storage.objects
    for select using (bucket_id = 'media');

drop policy if exists "lyndex media upload" on storage.objects;
create policy "lyndex media upload" on storage.objects
    for insert to authenticated with check (
        bucket_id = 'media'
        and (storage.foldername(name))[1] = auth.uid()::text
    );

drop policy if exists "lyndex media update" on storage.objects;
create policy "lyndex media update" on storage.objects
    for update to authenticated using (
        bucket_id = 'media'
        and (storage.foldername(name))[1] = auth.uid()::text
    ) with check (
        bucket_id = 'media'
        and (storage.foldername(name))[1] = auth.uid()::text
    );

drop policy if exists "lyndex media delete" on storage.objects;
create policy "lyndex media delete" on storage.objects
    for delete to authenticated using (
        bucket_id = 'media'
        and (storage.foldername(name))[1] = auth.uid()::text
    );
