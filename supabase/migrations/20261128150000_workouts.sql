begin;

-- One row per finished workout. exercises holds what was actually done, in order: each a JSON object with the
-- exercise's fields (exercise_id, name, body_part, ... like workout_plans) and sets, an array of {weight, reps}.
-- It's a copy, and plan_id isn't a foreign key, so history still loads after a plan is renamed or deleted.
create table public.workouts (
    id uuid primary key,
    owner_id uuid not null default auth.uid() references public.profiles (id) on delete cascade,
    plan_id uuid not null,
    plan_name text not null,
    performed_on date not null,
    exercises jsonb not null,
    created_at timestamptz not null default now(),
    constraint workouts_plan_name_length check (char_length(plan_name) between 1 and 50),
    constraint workouts_has_exercises check (
        case when jsonb_typeof(exercises) = 'array' then jsonb_array_length(exercises) >= 1 else false end),
    -- Saved workouts can't be edited or deleted, and one unreadable row stops the owner's whole history from
    -- loading, so these checks match everything the app needs to read a row back.
    constraint workouts_exercises_complete check (not jsonb_path_exists(exercises,
        '$[*] ? (!(@.exercise_id.type() == "string" && @.name.type() == "string"
            && @.body_part.type() == "string" && @.sets.type() == "array"))')),
    constraint workouts_sets_complete check (not jsonb_path_exists(exercises,
        '$[*].sets[*] ? (!(@.weight.type() == "number" && @.reps.type() == "number" && @.reps.floor() == @.reps))'))
);

-- History is read newest first: by day, then by when it was saved (for two workouts on the same day).
create index workouts_owner_newest_first on public.workouts (owner_id, performed_on desc, created_at desc);

alter table public.workouts enable row level security;
revoke all on table public.workouts from public, anon, authenticated, service_role;
grant select on table public.workouts to authenticated;
-- The database assigns the owner and the save time, so an account can't add workouts for someone else.
-- Workouts are history, so there's no update or delete.
grant insert (id, plan_id, plan_name, performed_on, exercises) on table public.workouts to authenticated;

create policy workouts_read_own on public.workouts
    for select to authenticated
    using (owner_id = (select auth.uid()));

create policy workouts_insert_own on public.workouts
    for insert to authenticated
    with check (owner_id = (select auth.uid()));

commit;
