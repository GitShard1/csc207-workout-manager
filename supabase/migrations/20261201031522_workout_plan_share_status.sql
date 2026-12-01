begin;

create function workout_share_private.get_workout_plan_share_status(plan_id uuid)
returns jsonb
language sql stable security definer
set search_path = ''
as $$
    select coalesce((
        select pg_catalog.jsonb_build_object(
            'status', case when share.expires_at is null then 'inactive' else 'active' end,
            'expires_at', share.expires_at)
        from public.workout_plans as plan
        left join workout_share_private.shares as share
            on share.plan_id = plan.id and share.expires_at > pg_catalog.statement_timestamp()
        where plan.id = $1 and plan.owner_id = (select auth.uid()) and not plan.is_preset
    ), '{"status":"unavailable"}'::jsonb);
$$;

create function public.get_workout_plan_share_status(plan_id uuid)
returns jsonb
language sql stable security invoker
set search_path = ''
as $$ select workout_share_private.get_workout_plan_share_status($1); $$;

revoke all on function workout_share_private.get_workout_plan_share_status(uuid),
    public.get_workout_plan_share_status(uuid) from public, anon, authenticated, service_role;
grant execute on function workout_share_private.get_workout_plan_share_status(uuid),
    public.get_workout_plan_share_status(uuid) to authenticated;

commit;
