begin;

create function follow_private.list_following_with_activity(viewer_time_zone text)
returns table (id uuid, username text, display_name text, workouts_this_month bigint, last_workout_date date)
language sql
stable
security definer
set search_path = ''
as $$
    with month_window as materialized (
        select pg_catalog.date_trunc('month', pg_catalog.timezone(
            coalesce((select zone.name from pg_catalog.pg_timezone_names as zone
                where zone.name = viewer_time_zone), 'UTC'),
            pg_catalog.now()
        ))::date as month_start
    )
    select profile.id, profile.username, profile.display_name,
        (select count(*)
            from public.workouts as workout
            where workout.owner_id = bookmark.followed_id
                and workout.performed_on >= month_window.month_start
                and workout.performed_on < month_window.month_start + interval '1 month'),
        (select workout.performed_on
            from public.workouts as workout
            where workout.owner_id = bookmark.followed_id
            order by workout.performed_on desc
            limit 1)
    from public.follows as bookmark
    join public.profiles as profile on profile.id = bookmark.followed_id
    cross join month_window
    where bookmark.follower_id = (select auth.uid())
    order by bookmark.created_at desc, bookmark.followed_id;
$$;

create function public.list_following_with_activity(viewer_time_zone text)
returns table (id uuid, username text, display_name text, workouts_this_month bigint, last_workout_date date)
language sql
stable
security invoker
set search_path = ''
as $$
    select id, username, display_name, workouts_this_month, last_workout_date
    from follow_private.list_following_with_activity(viewer_time_zone);
$$;

revoke all on function follow_private.list_following_with_activity(text),
    public.list_following_with_activity(text) from public, anon, authenticated, service_role;
grant execute on function follow_private.list_following_with_activity(text),
    public.list_following_with_activity(text) to authenticated;

commit;
