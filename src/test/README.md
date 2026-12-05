# Test doubles and fixtures

Tests never call the real WorkoutX API: they use the fakes and saved responses listed here.

## Fakes (Java classes)

### `use_case.search_exercises.FakeExerciseSearch`
- **Stands in for:** `ExerciseSearchDataAccessInterface` (the exercise library).
- **Behaviour:** `FakeExerciseSearch.returning(list)` answers every query with the same exercises. `FakeExerciseSearch.unavailable()` throws `ExerciseLibraryUnavailableException` on every query. Both record each query they receive (`getReceivedQueries()`).
- **Use it to test:** an interactor's success, no-match and unavailable paths; that a search was or wasn't sent (for example, that `CachingExerciseSearch` asks only once for a repeated search).
- **Used by:** `SearchExercisesInteractorTest`, `CachingExerciseSearchTest`.

### `RecordingPresenter` (nested in `SearchExercisesInteractorTest`)
- **Stands in for:** `SearchExercisesOutputBoundary` (the presenter).
- **Behaviour:** stores the last success output or error message, so the test can check what the interactor reported.
- **Use it to test:** what the Search Exercises interactor reports. It's private to that test; copy the idea for other use cases.

### `data_access.InMemoryExerciseSearch` (in `src/main`)
- **Stands in for:** the WorkoutX library, through both `ExerciseSearchDataAccessInterface` (search) and `ExerciseLookupDataAccessInterface` (`findById`). The app can use it when no API key is set.
- **Behaviour:** 8 built-in exercises. Six copy real WorkoutX IDs and muscles (`0025`, `0047`, `0030`, `0024`, `0026`, `0083`, all Barbell); two are made up here, `bw-push-up` and `bw-crunch` (Body Weight). Search keeps the exercises that match every query part: name contains the text, same body part, same equipment (letter case ignored). `findById` returns `null` for an unknown ID. It never throws.
- **Use it to test:** use cases or views that need realistic search results or an ID lookup without the network.
- **Tested by:** `InMemoryExerciseSearchTest` (letter case, partial names, filters together, no match, lookup by ID).

### Fake `Transport` (a lambda in `WorkoutXExerciseSearchTest`)
- **Stands in for:** `WorkoutXExerciseSearch.Transport`, the one place that sends HTTP requests.
- **Behaviour:** records every `HttpRequest` it receives and answers with a status code and body the test chooses (usually a saved response below), or throws `IOException` / `InterruptedException` to act like no network or a cancelled thread.
- **Use it to test:** the URL and header `WorkoutXExerciseSearch` sends, how each HTTP status is handled, and that `findById` sends no request. No real request is ever sent.

### Fake `Transport` (a lambda in `WorkoutXExerciseMediaTest`)
- **Stands in for:** `WorkoutXExerciseMedia.Transport`, the one place that downloads exercise GIFs.
- **Behaviour:** records every `HttpRequest` and answers with a chosen status code and a few hand-written bytes (`GIF8` header bytes, not a real picture), or throws `IOException` to act like no network.
- **Use it to test:** the GIF URL and key header, that every non-200 answer and malformed ID becomes `ExerciseMediaUnavailableException`, and that a malformed ID sends no request.

### Media lambdas (in `ShowExerciseMediaInteractorTest`, `CachingExerciseMediaTest`, `ExerciseLibraryViewTest`)
- **Stand in for:** `ExerciseMediaDataAccessInterface`.
- **Behaviour:** return fixed bytes or throw `ExerciseMediaUnavailableException`; some record the IDs they were asked for. `ExerciseLibraryViewTest` builds a real 4x4 GIF with `ImageIO`, so the page can show it.
- **Use it to test:** the use case's success and missing-picture paths, that the cache asks once per exercise and never remembers a failure, and what the page's picture box shows.

### `FakePlans` and `RecordingPresenter` (nested in `AddExerciseToPlanInteractorTest`)
- **Stand in for:** `AddExerciseToPlanDataAccessInterface` (plan storage) and `AddExerciseToPlanOutputBoundary`.
- **Behaviour:** plans live in a map; `failReads` / `failWrites` make `getById` / `update` throw `PlanStorageUnavailableException`. Saved plans are kept in `saved`, so a test can check nothing was written.
- **Use it to test:** that an exercise joins the end of a plan at 3 x 10, and every reason it's refused (duplicate, another user's or a starter plan, unknown exercise, signed out, storage down).

### Plan list and Add lambdas (in `ExerciseLibraryViewTest`)
- **Stand in for:** `ListPlansInputBoundary` (answers with a fixed "Push Day" plan, or none) and `AddExerciseToPlanInputBoundary` (records each request and reports success).
- **Use it to test:** the page's Add to plan row: the dropdown, when Add is enabled, the message after adding, and the message when the user has no plans.

## Saved API responses

See [`resources/workoutx/README.md`](resources/workoutx/README.md): real WorkoutX responses for testing the JSON parsing and error handling.

`WorkoutXExerciseParserTest` loads them from the classpath (`/workoutx/<file>`) and checks that the parser reads every field of a real response, turns "Upper Legs" into `BodyPart.UPPER_LEGS`, gives an empty list for no results, and rejects the 401 error body and unknown body parts. `WorkoutXExerciseSearchTest` feeds the same files through the fake `Transport`.

## Unfollow an Account

- `UnfollowAccountInteractorTest` uses an in-memory bookmark set and a recording presenter. It checks ownership, the selected account ID, repeated deletion, and failures before and during a delete.
- `FollowingControllerTest` checks the use-case input. `FollowingPresenterTest` checks the resulting view state, including what stays visible after a retryable error.
- `FollowingViewTest` uses real Swing controls with fake storage. It checks selection, busy controls, retry, refresh, sign-in, and following the same account again.
- `SupabaseFollowingDaoTest` checks HTTP requests against a loopback server, including both account filters and the new token after a password change.

Run the Java checks with JDK 25 using `./mvnw verify` (`.\mvnw.cmd verify` on Windows). Apply the migrations to a disposable Supabase test database before running the privacy script. The script checks owner-only deletion and rolls back its fixtures.

```sh
psql "$TEST_DATABASE_URL" -X -v ON_ERROR_STOP=1 -f supabase/tests/following_privacy.sql
```

## Share a Workout Plan

| Layer | Tests and fixtures |
| --- | --- |
| Unit | The sharing interactor uses a fake gateway to cover input normalization, invalid requests, and retry identity. |
| Swing | The Workout Plans screen tests use real Swing controls and deterministic latches for request timing, view changes, and account switches. |
| HTTP integration | The sharing DAO tests use the loopback Supabase server to inspect account-bound requests, decode results, and exercise failures. |
| Database integration | Apply every migration to a disposable database. The SQL suites run with test accounts and role claims and roll back their fixtures. |
| Hosted smoke | Opt in to `HostedWorkoutPlanSharingSmokeTest` against a migrated disposable Supabase project. The test uses two actual Auth sessions. |
| Desktop end to end | Run the normal app against a migrated disposable project with three accounts. Follow the [desktop verification script](../../docs/workout-plan-sharing.md#desktop-end-to-end) and record observed results. |

Run the Java suite with JDK 25. The ordinary GitHub Actions build exercises Java and loopback tests. Run the database, hosted smoke, and desktop checks separately.

```sh
./mvnw --batch-mode --no-transfer-progress clean verify
psql "$TEST_DATABASE_URL" -X -v ON_ERROR_STOP=1 -f supabase/tests/following_privacy.sql
psql "$TEST_DATABASE_URL" -X -v ON_ERROR_STOP=1 -f supabase/tests/workout_plans_privacy.sql
psql "$TEST_DATABASE_URL" -X -v ON_ERROR_STOP=1 -f supabase/tests/workout_plan_sharing.sql
node supabase/tests/workout_plan_sharing_concurrency.mjs
```

For the concurrency test, keep `TEST_DATABASE_URL` set to a direct connection or session pooler for the disposable database. The runner uses Node.js and separate `psql` sessions to verify that requests overlap before releasing the first transaction. It removes its seeded accounts and plans on exit.

Record the tested commit, migration IDs, JDK and database versions, checks run, and assertion results. Use sanitized screenshots or reports if needed. Omit passwords, access tokens, and raw share codes.

## Log a Workout

- `use_case.workout_common.WorkoutFixtures` holds the shared test data for the workout use cases: a user, bench press and squat, the Push Day, starter and someone else's plans, and builders for earlier workouts and logged exercises.
- `StartWorkoutInteractorTest` and `FinishWorkoutInteractorTest` use in-memory plan and workout DAOs and a recording presenter. They check ownership, starter plans, last time's sets and date, skipped exercises, invalid sets, personal records, and failures to load or save.
- The controller and presenter tests check the use-case input and the resulting view states, including the discard prompt and what stays on screen after an error.
- `LogWorkoutViewTest` and `WorkoutSummaryViewTest` use real Swing controls with the real presenters and scripted use cases. They check ticking and locking sets, the rest timer, adding and removing sets, switching exercises, finishing, discarding, and the summary.

## Build a Workout Plan with AI

- `BuildAiPlanInteractorTest` uses a scripted plan generator and two curated exercises. It checks the draft and its exercise names, that nothing is sent without a key or with an empty or over-long description, each generator failure's message, and every way a result can break the rules (unknown or repeated exercise, targets out of range, no exercises, too many, bad name).
- `BuildAiPlanPresenterTest` checks that a built plan opens in the editor as a new, unsaved plan and that a failure stays in the dialog.
- `OpenAiPlanGeneratorTest` uses the loopback server. It checks that the request carries only the goals and exercises, with `store: false` and a schema limited to the given IDs and bounds, and how refusals, off-topic answers, incomplete answers, malformed text, HTTP errors, timeouts and a missing key are reported. No real OpenAI request is sent.
- `CuratedExerciseLibraryTest` checks the bundled set: 20 to 30 unique exercises, every body part, the common equipment, and full WorkoutX metadata for each.
- `BuildAiPlanViewTest` drives Workout Plans, the Build with AI dialog and the plan editor with the real interactor and curated exercises. It checks the draft, saving it through Create Plan, a failure keeping the description, the character count and OpenAI notice, and that leaving the page forgets the description.

## View Exercise Progress

- `ViewExerciseProgressInteractorTest` uses the shared workout fixtures and an in-memory reader. It checks the signed-in owner, storage failure, empty history, exercise identity, daily maxima, ordering, and zero-weight sets.
- `ExerciseProgressAdaptersTest` checks that the controller triggers a history load and the presenter publishes the chart data, labels, and errors.
- `ExerciseProgressViewTest` opens the real Swing card from the sidebar and runs the real use case. It checks selection across refresh, retry, and sign-out. Latch-controlled tests check that late results are discarded after leaving the page or switching accounts.
- `ExerciseProgressChartTest` paints off-screen and checks marker placement for a single date, a flat series, and uneven calendar spacing.

Run the graph suite with JDK 25 using the following command (use `./mvnw.cmd` on Windows).

```sh
./mvnw -Dtest=ViewExerciseProgressInteractorTest,ExerciseProgressAdaptersTest,ExerciseProgressViewTest,ExerciseProgressChartTest test
```
