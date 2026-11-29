-- Run this file as a single script against Supabase after applying the migrations.
-- A failed check raises an error. Fixtures and workouts roll back.
begin;

insert into auth.users (id, email, raw_user_meta_data)
values
    ('6b2e9d41-7c3a-4f5e-a18d-3e9c0b7a5d12', 'workout-sql-owner-4c8a2@example.test',
        '{"username":"workout_test_owner_4c8a2","display_name":"Workout Owner"}'),
    ('d4a7f1c9-2e6b-4a83-9f05-8b1d3c6e2a77', 'workout-sql-other-4c8a2@example.test',
        '{"username":"workout_test_other_4c8a2","display_name":"Other Lifter"}');

set local role authenticated;
set local request.jwt.claim.sub = '6b2e9d41-7c3a-4f5e-a18d-3e9c0b7a5d12';

do $$
declare
    owner_uuid constant uuid := '6b2e9d41-7c3a-4f5e-a18d-3e9c0b7a5d12';
    other_uuid constant uuid := 'd4a7f1c9-2e6b-4a83-9f05-8b1d3c6e2a77';
    workout_uuid constant uuid := '9e3c5a17-4b8d-4f2a-b6e1-0c7d2f9a4b83';
    one_exercise constant jsonb :=
        '[{"exercise_id":"0025","name":"Barbell Bench Press","body_part":"CHEST","sets":[{"weight":60,"reps":8}]}]';
begin
    insert into public.workouts (id, plan_id, plan_name, performed_on, exercises)
    values (workout_uuid, gen_random_uuid(), 'Push Day', '2026-11-28', one_exercise);

    if not exists (
        select 1 from public.workouts as workout where workout.id = workout_uuid and workout.owner_id = owner_uuid
    ) then
        raise exception 'A new workout should belong to the signed-in account';
    end if;

    begin
        insert into public.workouts (id, owner_id, plan_id, plan_name, performed_on, exercises)
        values (gen_random_uuid(), other_uuid, gen_random_uuid(), 'Not Mine', '2026-11-28', one_exercise);
        raise exception 'An account should be unable to save a workout for another account';
    exception when insufficient_privilege then
        null;
    end;

    begin
        insert into public.workouts (id, plan_id, plan_name, performed_on, exercises)
        values (gen_random_uuid(), gen_random_uuid(), 'Empty', '2026-11-28', '[]');
        raise exception 'A workout without exercises should fail with a check violation';
    exception when check_violation then
        null;
    end;

    begin
        insert into public.workouts (id, plan_id, plan_name, performed_on, exercises)
        values (gen_random_uuid(), gen_random_uuid(), 'No Sets', '2026-11-28',
            '[{"exercise_id":"0025","name":"Barbell Bench Press","body_part":"CHEST"}]');
        raise exception 'An exercise missing a field the app needs should fail with a check violation';
    exception when check_violation then
        null;
    end;

    begin
        insert into public.workouts (id, plan_id, plan_name, performed_on, exercises)
        values (gen_random_uuid(), gen_random_uuid(), 'Sets Not A List', '2026-11-28',
            '[{"exercise_id":"0025","name":"Barbell Bench Press","body_part":"CHEST","sets":{"weight":60,"reps":8}}]');
        raise exception 'Sets that are not an array should fail with a check violation';
    exception when check_violation then
        null;
    end;

    begin
        insert into public.workouts (id, plan_id, plan_name, performed_on, exercises)
        values (gen_random_uuid(), gen_random_uuid(), 'No Reps', '2026-11-28',
            '[{"exercise_id":"0025","name":"Barbell Bench Press","body_part":"CHEST","sets":[{"weight":60}]}]');
        raise exception 'A set missing its reps should fail with a check violation';
    exception when check_violation then
        null;
    end;

    begin
        insert into public.workouts (id, plan_id, plan_name, performed_on, exercises)
        values (gen_random_uuid(), gen_random_uuid(), 'Half A Rep', '2026-11-28',
            '[{"exercise_id":"0025","name":"Barbell Bench Press","body_part":"CHEST","sets":[{"weight":60,"reps":8.5}]}]');
        raise exception 'A set with fractional reps should fail with a check violation';
    exception when check_violation then
        null;
    end;

    begin
        update public.workouts set plan_name = 'Changed' where id = workout_uuid;
        raise exception 'Saved workouts are history and should not be editable';
    exception when insufficient_privilege then
        null;
    end;

    begin
        delete from public.workouts where id = workout_uuid;
        raise exception 'Saved workouts are history and should not be deletable';
    exception when insufficient_privilege then
        null;
    end;
end
$$;

set local request.jwt.claim.sub = 'd4a7f1c9-2e6b-4a83-9f05-8b1d3c6e2a77';

do $$
declare
    workout_uuid constant uuid := '9e3c5a17-4b8d-4f2a-b6e1-0c7d2f9a4b83';
begin
    if exists (select 1 from public.workouts as workout where workout.id = workout_uuid) then
        raise exception 'Another account should not see the owner''s workout';
    end if;
end
$$;

set local role anon;
set local request.jwt.claim.sub = '';

do $$
begin
    begin
        perform * from public.workouts;
        raise exception 'Reading workouts should require sign-in';
    exception when insufficient_privilege then
        null;
    end;
end
$$;

rollback;
