create or replace function public.get_comments(p_post uuid)
returns setof jsonb
language sql
stable
security definer
set search_path = public
as $$
    select jsonb_build_object(
        'id', c.id,
        'post_id', c.post_id,
        'parent_id', c.parent_id,
        'body', c.body,
        'created_at', c.created_at,
        'like_count', c.like_count,
        'liked', exists (
            select 1 from public.comment_likes cl
            where cl.comment_id = c.id and cl.user_id = auth.uid()
        ),
        'reply_count', (
            select count(*)::integer from public.comments child where child.parent_id = c.id
        ),
        'author', jsonb_build_object(
            'id', p.id,
            'username', p.username,
            'display_name', p.display_name,
            'avatar_url', p.avatar_url
        )
    )
    from public.comments c
    join public.profiles p on p.id = c.author_id
    join public.posts post on post.id = c.post_id
    where c.post_id = p_post
      and public.can_view_post(post.author_id, post.visibility)
    order by c.created_at asc;
$$;

grant execute on function public.get_comments(uuid) to authenticated;
