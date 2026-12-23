-- Persist post safety flags used by the composer (sensitive media, comments off).
alter table public.posts
    add column if not exists sensitive boolean not null default false,
    add column if not exists comments_disabled boolean not null default false;

create or replace function public.enforce_comments_enabled()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    if exists (
        select 1 from public.posts p
        where p.id = new.post_id and p.comments_disabled
    ) then
        raise exception 'Comments are disabled for this post';
    end if;
    return new;
end;
$$;

drop trigger if exists comments_enabled_guard on public.comments;
create trigger comments_enabled_guard
    before insert on public.comments
    for each row execute function public.enforce_comments_enabled();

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
        'sensitive', p.sensitive,
        'comments_disabled', p.comments_disabled,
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
        'sensitive', p.sensitive,
        'comments_disabled', p.comments_disabled,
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
        'sensitive', p.sensitive,
        'comments_disabled', p.comments_disabled,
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
        'sensitive', p.sensitive,
        'comments_disabled', p.comments_disabled,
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
