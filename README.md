# Workout Manager

## Team Information

### Team Members
- Jirat
- Demeng
- Eric
- David
- Amgalan

---

## Project Description

### Domain

A workout companion app for planning and logging exercise, with private bookmarks for accounts you follow.

---

## User Stories

### User Story 1

As a user, I want to register my account so that I can start using the app.

### User Story 2

As a beginner, I want to be able to search exercises by filters so I can find exercises I didn't know existed.

### User Story 3

As a regular user, I want to create a workout plan so I don't have to log the same exercises every time.

### User Story 4

As a user, I want to be able to edit my workout plan so I don't have to create a new one each time.

### User Story 5

As a user, I want to log my exercises to track my progress and look at my history.

### User Story 6

As a user, I want to see my history and personal records so I can see my own growth and feel motivated to keep working out.

### User Story 7

As a signed-in user, I want to follow accounts by username so I can see how often and how recently they worked out and remove accounts I no longer want to follow.

### User Story 8

As a signed-in user, I want to share one workout plan by code so another signed-in user can preview it and save their own copy.

### User Story 9

As a user, I want to change my password and other account settings so that my account stays up to date.

### User Story 10

As a user, I want to see all my workout plans in one place so I can pick one to start, edit or delete.

### User Story 11

As a user, I want a quick summary of how my workouts are going when I sign in so I know if I'm on the right track.

### User Story 12

As a beginner, I want to describe my goals in my own words and get a starting plan so I don't have to know which exercises to pick.

---

## Use Cases

### Register an Account

**Actor:** New user. **Precondition:** Signed out. **Trigger:** The user opens registration.

**Success outcome:** The account and profile are saved, and the user is signed in on Home.

1. The user submits an email address, username, display name, password, and password confirmation.
2. The system validates the details and creates the account.
3. The system loads the profile and opens Home.

**Extensions:**
- At step 2, if a detail is rejected, the system explains why and the user corrects it.
- At step 2, if the system can't tell whether the account was created, it suggests logging in first in case the account already exists.
- At step 3, if the profile can't be loaded or the email address needs confirming, the user stays signed out and can log in later.

### Log In

**Actor:** Registered user. **Precondition:** Signed out. **Trigger:** The user submits their login details.

**Success outcome:** The user is signed in and sees Home.

1. The user provides their email address and password.
2. The system verifies the credentials and loads the profile.
3. Home shows the user's display name and username.

**Extensions:** At step 2, invalid credentials, pending email confirmation, or a service failure leave the user signed out. The app explains what they can try next.

### Log Out

**Actor:** Signed-in user. **Precondition:** Settings is open. **Trigger:** The user selects Log Out.

**Success outcome:** The user is signed out and sees Log In.

1. The system signs the user out and removes their details from the screen.
2. The system returns to Log In and confirms that the user is signed out.

**Extension:** At step 1, if the account service can't be reached, the user is still signed out on this computer.

### Change Password

**Actor:** Signed-in user. **Precondition:** Signed in. **Trigger:** The user opens Settings from the sidebar.

**Success outcome:** The account's password is the new one, and the user stays signed in.

1. The user enters their current password, a new password, and the new password again.
2. The system checks the passwords and the current password with the account service.
3. The system saves the new password, confirms the change, and clears the fields.

**Extensions:**
- At step 2, if the current password is empty or wrong, the new password is under 8 characters, the two new passwords don't match, or the new password is the same as the current one, the system explains why and keeps what the user typed.
- At step 3, if the account service rejects the new password or can't be reached, the password is unchanged and the user can try again.

### Find an Exercise

**Actor:** User. **Precondition:** Signed in. **Trigger:** The user opens the exercise library.

**Success outcome:** The user sees the exercises that match their search and can read about any of them.

1. The user types part of an exercise name, chooses a body part, chooses equipment, or any combination of these.
2. The system shows every matching exercise with its body part, main and secondary muscles, equipment, and whether it is a compound or isolation movement.
3. The user opens an exercise to see its step-by-step instructions and animation.
4. Optionally, the user chooses one of their plans and adds the exercise to it. It joins the end of the plan at 3 sets of 10 reps.

**Extensions:**
- At step 1, if the user searches without entering anything, the system asks for a name, body part or equipment.
- At step 2, if nothing matches, the system says so and the user can change the search.
- At step 2, if the exercise library can't be reached, the system says search is unavailable right now and the user can try again later.
- At step 3, if the animation can't be fetched, the system says there is no picture and still shows the rest.
- At step 4, if the user has no plans, the system asks them to make one on Workout Plans first. If the exercise is already in the plan, the plan isn't one of theirs, or saving fails, the system says so and the plan is left as it was.

### List Workout Plans

**Actor:** Signed-in user. **Precondition:** Signed in. **Trigger:** The user opens Workout Plans.

**Success outcome:** The user sees each of their plans, sorted by name, with how many exercises it has. Nothing in the system changes.

1. The system loads the user's plans.
2. The system lists each plan's name and number of exercises.
3. The user picks a plan to edit or delete it, or chooses New plan (these start the plan use cases below).

**Extensions:**
- At step 1, if the user has no plans, the list is empty and the system suggests making one.
- At step 1, if plans can't be reached, the system says so and the user can open the page again to retry.

### View the Dashboard

**Actor:** Signed-in user. **Precondition:** Signed in. **Trigger:** The user signs in or opens Dashboard.

**Success outcome:** The user sees how many workouts they did this month and how much weight they lifted, each compared with last month, this month's personal records, and their latest workouts. Nothing in the system changes.

1. The system loads the user's workouts.
2. The system shows this month's workout count and total weight lifted (weight times reps over every set), each with the change from last month. Bodyweight sets logged at 0 kg add nothing to the weight lifted.
3. The system shows how many exercises got a personal record this month, and the four newest with the new best, the best before this month and the day it was lifted. A record has to beat the exercise's best from before this month, so an exercise done for the first time isn't one.
4. The system lists the user's five latest workouts with the date, plan name, number of exercises and weight lifted.

**Extensions:**
- At step 1, if the user has no workouts, the counts are 0 and the system says there are none yet.
- At step 1, if workouts can't be reached, the system says so and the user can open the page again to retry.

### Create a Workout Plan

**Actor:** Signed-in user. **Precondition:** Signed in. **Trigger:** The user asks to create a new workout plan.

**Success outcome:** A new plan with a name and at least one exercise, each with target sets and reps, is saved and appears in the user's list of plans.

1. The user starts a blank plan and names it.
2. The user adds exercises from the exercise library, adjusts their target sets, reps and, optionally, weight, and reorders or removes them as needed.
3. The system checks the plan, saves it and shows it in the user's list of plans.

**Extensions:**
- At step 2, the user can abandon the plan. If anything was entered, the system asks the user to confirm discarding it, and no plan is saved.
- At step 3, if the plan has no name, a name over 50 characters, the same name as another of the user's plans, no exercises, or an exercise with fewer than 1 set or rep or a negative weight, the system explains what is wrong and keeps what the user typed.
- At step 3, if the plan can't be saved, the system says so and keeps the plan open, and the user can try again.

### Build a Workout Plan with AI

**Actor:** Signed-in user. **Precondition:** Signed in, with an OpenAI API key configured. **Trigger:** On Workout Plans, the user chooses **Build with AI**.

**Success outcome:** A draft plan matching the user's goals opens in the plan editor, using only exercises from the curated set. Nothing is saved until the user saves it.

1. The user describes their goals, such as what they want to improve, how often they train, what equipment they have and how experienced they are.
2. The system sends the description and the curated exercise list to OpenAI and gets back a plan name and exercises with target sets, reps and, optionally, weight.
3. The system checks the result and opens it in the plan editor as an unsaved draft.
4. The user reviews and adjusts the draft and saves it. The use case continues as Create a Workout Plan from step 3.

**Extensions:**
- At step 1, if the description is empty or over 1000 characters, the system explains the limit and keeps what the user typed.
- At step 2, if no OpenAI API key is configured, the system says the AI helper is unavailable and the user can build a plan by hand instead.
- At step 2, if OpenAI can't be reached, rejects the request or times out, the system says so, keeps the description and lets the user try again.
- At step 2, if the description isn't about training or the model refuses, the system asks the user to describe their fitness goals and keeps what they typed.
- At step 3, if the result has no exercises, an exercise outside the curated set, a repeated exercise, or targets out of range, the system says it couldn't build a plan, opens nothing and lets the user try again.
- At step 4, the user can abandon the draft. As in Create a Workout Plan, the system asks to confirm and nothing is saved.

The curated set is 30 popular exercises covering every body part and body weight, dumbbell, barbell, cable and machine equipment. Their metadata was captured once from WorkoutX and is bundled with the app, so building a plan never calls WorkoutX. A plan can have up to 12 exercises, 10 sets, 60 reps (seconds for holds such as a plank) and 300 kg.

### Edit a Workout Plan

**Actor:** Signed-in user. **Precondition:** Signed in, with at least one plan of their own. **Trigger:** The user opens one of their plans to change it.

**Success outcome:** The plan's changes are saved, and workouts already logged from it are unchanged.

1. The system shows the plan's name and its exercises with their target sets, reps and weight.
2. The user renames the plan, adds, removes or reorders exercises, or changes their targets.
3. The system checks the plan, saves the changes and shows the updated plan.

**Extensions:**
- At step 1, if the plan can't be found, is a starter plan, or belongs to another user, the system says it can't be edited and nothing changes.
- At step 3, if the plan has no name, a name over 50 characters, the same name as another of the user's plans, no exercises, or an exercise with fewer than 1 set or rep or a negative weight, the system explains what is wrong and keeps what the user typed.
- At any step, if the user's plans can't be reached or a change can't be saved, the system says so, nothing changes, and the user can try again.

### Delete a Workout Plan

**Actor:** Signed-in user. **Precondition:** Signed in, with at least one plan of their own. **Trigger:** The user chooses to delete one of their plans from their list of plans.

**Success outcome:** The plan is removed from the user's plans, and workouts already logged from it are unchanged.

1. The user chooses to delete one of their plans.
2. The system asks the user to confirm.
3. The system checks the plan, removes it and updates the user's list of plans.

**Extensions:**
- At step 2, if the user doesn't confirm, nothing changes.
- At step 3, if the plan can't be found, is a starter plan, or belongs to another user, the system says it can't be deleted and nothing changes.
- At step 3, if the user's plans can't be reached or the plan can't be removed, the system says so, nothing changes, and the user can try again.

### Log a Workout

**Actor:** Signed-in user. **Precondition:** Signed in, with at least one plan. **Trigger:** The user starts a workout from one of their plans.

**Success outcome:** The workout, with its date and every completed set, is saved to the user's history, and their personal records reflect it.

1. The system shows each exercise in the plan with its target sets and reps, and the weight and reps the user did last time.
2. The user records the weight and reps of each completed set. The system marks it done and starts a rest countdown.
3. The user finishes the workout. The system saves it and shows a summary with any new personal records.

**Extensions:**
- At step 1, if the user has never done an exercise, the system shows its targets without previous numbers.
- At step 1, if the plan can't be found or belongs to another user, or the user's plans or past workouts can't be reached, the system says so and no workout starts.
- At step 2, if the weight or reps aren't numbers, the system explains the problem and doesn't record the set.
- At step 2, the user can add an extra set, skip an exercise by leaving its sets unrecorded, or skip the rest countdown.
- At step 3, if a recorded weight is negative or a set has fewer than 1 rep, the system says which set is wrong and keeps the sets on screen.
- At step 3, if no sets were recorded, the system asks whether to discard the workout. If the user confirms, nothing is saved; otherwise they carry on.
- At any step, the user can abandon the workout. The system asks them to confirm, and nothing is saved.
- At step 3, if the workout can't be saved, the system says so and keeps the recorded sets on screen, and the user can try again.

A new personal record is a heavier weight than the user has lifted for that exercise in any earlier workout. Skipped exercises aren't saved.

### Review Workout History and Personal Records

**Actor:** Signed-in user. **Precondition:** Signed in. **Trigger:** The user opens Workout History.

**Success outcome:** The user sees their past workouts, newest first, the sets of the one they pick, and their best lift for each exercise. Nothing in the system changes.

1. The system loads the user's saved workouts.
2. The system lists each workout's date, plan name, number of exercises and weight lifted, newest first.
3. The system shows the user's total number of workouts and their heaviest weight for each exercise they have logged.
4. The user picks a workout. The system shows each exercise in it with the weight and reps of every completed set.

**Extensions:**
- At step 1, if the user has no workouts, the list is empty, the total is 0 and the system suggests starting one from Workout Plans.
- At step 3, an exercise with no completed sets has no best lift. Bodyweight sets logged at 0 kg count as 0 kg.
- At step 1, if workouts can't be reached, the system says so and the user can open the page again to retry.

### View Exercise Progress

**Actor:** Signed-in user. **Precondition:** Signed in. **Trigger:** The user opens Progress History.

**Success outcome:** The user can see the heaviest completed set, in kilograms, for each day they logged their selected exercise.

1. The system loads the user's saved workouts and lists the exercises they have logged.
2. The system shows the first exercise's progress. The user can select another exercise.
3. The chart shows one point per logged date for the selected exercise, at the weight of that day's heaviest completed set.

**Extensions**

- At step 1, if the user has no completed sets, the system explains how to start seeing progress.
- At step 1, if history cannot be loaded, the system explains the failure and lets the user retry.

### Follow an Account

**Actor:** Signed-in user. **Precondition:** Signed in. **Trigger:** The user opens Following.

**Success outcome:** The account appears once in the user's private Following list, with its workout count for this month and latest workout date. The saved account is still there after signing back in.

1. The system loads the user's saved accounts and their activity summaries.
2. The user searches for an exact username. The system shows that account's username and display name.
3. The user follows the displayed account. The system saves the bookmark and shows the account with its activity summary.

**Extensions**

- At step 1, if the list can't be loaded, the app explains the failure and the user can retry with Refresh.
- At step 2, an invalid or unknown username clears the search result. A failed lookup also clears the result and shows a retry message. Saved bookmarks stay visible.
- At step 3, a self-follow is rejected. An existing follow shows “Already following” and appears only once. If the save fails, the selected account stays available for retry.
- At step 3, if the follow saves and the activity summary can't load, the system adds the account and lets the user retry loading activity.
- An account with no workouts shows zero for the month and says it hasn't logged a workout yet.
- If the user is signed out, the app asks them to sign in and clears the displayed accounts.

The bookmark is visible only to its owner and takes effect without approval or notification. Followers can see the workout count for the current month and the latest workout date. Detailed workout history and private plans are visible only to their owners.

### Unfollow an Account

**Actor:** Signed-in user. **Precondition:** The user has an account selected in their private Following list. **Trigger:** The user asks to unfollow the selected account.

**Success outcome:** The bookmark is removed and stays absent after refreshing the list and signing back in. The user can follow the account again later.

1. The system removes the selected bookmark from the user's saved accounts.
2. The system updates the Following list and confirms the removal.

**Extensions**

- The action is unavailable until the user selects an account, and remains unavailable while the request is running.
- If the bookmark is already gone, the app confirms the removal and clears the stale row.
- If the request fails, the app shows a retry message and keeps the bookmark selected.
- If the user is signed out, the app asks them to sign in and clears the displayed accounts.

### Share a Workout Plan

**Actor:** Signed-in plan owner and signed-in recipient. **Precondition:** The owner has a saved plan they can share. **Trigger:** The owner asks to share the plan.

**Success outcome:** The recipient saves an independently editable copy of the shared plan to their own list.

1. The system generates a share code for the selected plan. The code is valid for seven days.
2. The owner gives the code to the recipient.
3. The recipient supplies the code. The system validates it and shows the latest saved plan's exercises and targets.
4. The recipient asks to save a copy. The system saves it as a new plan owned by the recipient and updates their plan list.

**Extensions**

- At step 1, if the plan is unavailable or the requester cannot share it, the system reports that and issues no code.
- At steps 3 and 4, an invalid, expired, replaced or revoked code prevents a new preview or copy. Deleting the source plan also ends access through the code.
- At step 4, if the copy was saved but the response was lost, retrying the same save during that sign-in confirms the existing copy, even if the code has since expired or been revoked.
- At step 4, if the plan changed since the preview, the system asks the recipient to preview it again before saving.

Any signed-in user with a valid code can preview and copy that plan. Existing copies remain editable after the code expires or access is withdrawn. See the [sharing guide](docs/workout-plan-sharing.md) for setup and testing.

---

## Minimal Viable Product (MVP)

| Team Member | MVP Use Case |
|-------------|--------------|
| Jirat | Change Password (User Settings), List Workout Plans, Dashboard, Review Workout History and Personal Records |
| Demeng | Register an Account, Log In, Log Out, Build a Workout Plan with AI (stretch) |
| Eric | Follow an Account, Unfollow an Account, Share a Workout Plan, View Exercise Progress |
| David | Find an Exercise |
| Amgalan | Create a Workout Plan, Edit a Workout Plan, Delete a Workout Plan, Log a Workout |

---

## Entities

### User
Instance Attributes:
- UserID (UUID)
- Username (String, unique)
- Display Name (String)

Rules: a username is 3 to 24 lowercase letters, digits or underscores, and a display name can't be blank.

The app loads workout plans and workout history through their own data-access objects.

### Exercise
Instance Attributes:
- ExerciseID (String, from the WorkoutX API)
- Name (String)
- Description (String)
- Body Part (BodyPart enum: BACK, CARDIO, CHEST, LOWER_ARMS, LOWER_LEGS, NECK, SHOULDERS, UPPER_ARMS, UPPER_LEGS, WAIST)
- Target (String, the main muscle worked)
- Secondary Muscles (List of String)
- Equipment (String)
- Mechanic (String, compound or isolation)
- Instructions (ordered List of String)

Rules: the ID and name can't be blank. Pictures are looked up by ID rather than stored, because WorkoutX image links need the API key.

### PlannedExercise
Instance Attributes:
- Exercise (Exercise)
- Target Sets (int)
- Target Reps (int)
- Target Weight (double, kg, optional)

### WorkoutPlan
Instance Attributes:
- WorkoutPlanID (UUID)
- Name (String)
- UserOwner ID (UUID)
- Exercises (ordered List of PlannedExercise)
- WorkoutCompleted (boolean, retained in storage for compatibility)
- Is Preset (boolean)
- Copied From User ID (UUID, optional)

The app records completed sessions as separate `Workout` records.

### ExerciseSet
Instance Attributes:
- Weight (double, kg)
- Reps (int)

### LoggedExercise
Instance Attributes:
- Exercise (Exercise)
- Completed Sets (List of ExerciseSet)

### Workout
Instance Attributes:
- WorkoutID (UUID)
- UserOwner ID (UUID)
- Plan ID (UUID)
- Plan Name (String)
- Date (LocalDate)
- Exercises (List of LoggedExercise)

### Follow

- Follower ID (UUID)
- Followed ID (UUID)

The pair is directional and requires two different accounts. The database stores each pair once.

---

## API Usage

**API Name:** Supabase

**Documentation:** [Auth](https://supabase.com/docs/guides/auth/passwords), [Data REST API](https://supabase.com/docs/guides/api)

Supabase Auth handles registration, login, logout, and password changes. The `profiles` table stores usernames and display names. Following uses `find_follow_profile` for an exact username lookup and `list_following_with_activity` for the viewer's saved accounts and their summaries. The RPC uses the viewer's desktop time zone for the current month and falls back to UTC if the time zone is unknown. Supabase assigns the owner when the app saves a follow and limits reads and deletes to that owner's rows. Unfollow sends both account IDs to target one bookmark.

Workout plans are stored one row per plan in `workout_plans`, with each plan's exercises copied into the row, so opening a plan never calls WorkoutX. Supabase assigns each plan's owner, keeps starter plans read-only, and `plan_name_taken` checks the signed-in account's plan names.

Workouts are stored in `workouts` (one in each row):

- Each row keeps its own copy of the exercises and sets, history compatible with renaming or deleting the plan.
- Only the owner can see individual saved workouts. They are read-only and load newest first.

**API Name:** WorkoutX

**Documentation:** [Link](https://workoutxapp.com/docs.html)

**How it is used in the program:** Searches the exercise library by name, body part and equipment, and provides each exercise's muscles, equipment, instructions and picture. Search results and exercise animations are cached while the app runs, so repeating a search or picking the same exercise again doesn't use another of the API key's requests. Each new animation costs one request, and it's only kept in memory. The app reads the key from `WORKOUTX_API_KEY` and uses a built-in exercise list when it isn't set (see How to Run). The team has called it successfully; saved responses are in `src/test/resources/workoutx/`.

---

**API Name:** OpenAI

**Documentation:** [Structured Outputs](https://developers.openai.com/api/docs/guides/structured-outputs), [Responses API](https://developers.openai.com/api/reference/resources/responses/methods/create)

**How it is used in the program:** Build with AI sends one request to the Responses API with `gpt-6-luna`. Structured Outputs holds the answer to a JSON schema where each exercise ID must be one of the curated IDs and sets, reps and weight have bounds, so the model can only pick exercises the app has. The app still checks the answer before opening it. Only the user's description and the curated exercise list are sent, with no user ID, email or username, and `store: false` asks OpenAI not to keep the request. The app reads the key from `OPENAI_API_KEY` only (see How to Run).

---

## Design Diagrams

### UML Class Diagram

See the [entity class diagram](docs/entity-diagram.md).

**Follow Account dependencies**

These arrows show source dependencies. The app entry point supplies the concrete dependencies when it assembles the feature.

```mermaid
classDiagram
    FollowingView --> FollowingController
    FollowingView --> FollowingViewModel
    FollowingController --> FollowAccountInputBoundary
    FollowAccountInputBoundary <|.. FollowAccountInteractor
    FollowAccountInteractor --> CurrentUserDataAccessInterface
    FollowAccountInteractor --> FollowAccountDataAccessInterface
    FollowAccountInteractor --> FollowingSummaryDataAccessInterface
    FollowAccountInteractor --> SaveOutputBoundary
    FollowAccountInteractor --> Follow
    SaveOutputBoundary <|.. FollowingPresenter
    FollowingPresenter --> FollowingViewModel
    FollowAccountDataAccessInterface <|.. SupabaseFollowingDao
    FollowingSummaryDataAccessInterface <|.. SupabaseFollowingDao
```

`SaveOutputBoundary` refers to `FollowingOutputBoundary.Save`.

Following demonstrates interface segregation through separate read, lookup, and write contracts. It demonstrates dependency inversion by running the same interactors with the Supabase DAO in the app and in-memory gateways in tests. The app entry point can wire a different storage implementation without editing an interactor.

Exercise search demonstrates the Decorator pattern. `CachingExerciseSearch` implements the same search interface as the service it wraps, so the application can add caching without changing the search interactor.

### Sequence Diagrams

**Follow an Account**

1. The view passes the selected account ID to the controller, which sends input data through the follow boundary.
2. The interactor checks the session, creates the bookmark, and calls the bookmark writer. Once the bookmark is saved, it asks the summary reader for the updated list.
3. The interactor reports the save and refresh outcomes through its output boundary. The presenter updates the view model and the view renders the rows and status.

**Unfollow an Account**

```mermaid
sequenceDiagram
    FollowingView->>FollowingController: Send the selected account UUID from a background worker
    FollowingController->>UnfollowAccountInteractor: execute(UnfollowAccountInputData)
    UnfollowAccountInteractor->>CurrentUserDataAccessInterface: Get the signed-in owner
    UnfollowAccountInteractor->>UnfollowAccountDataAccessInterface: Delete the owner's bookmark for that UUID
    UnfollowAccountInteractor->>FollowingPresenter: Report success or failure through the output boundary
    FollowingPresenter->>FollowingViewModel: Update the list and status message
    FollowingViewModel-->>FollowingView: Notify the view, which renders on the Swing event thread
```

---

## How to Run

Install JDK 25, then run this from the repository root (use `.\mvnw.cmd` on Windows):

```sh
./mvnw compile exec:exec
```

You can also open `pom.xml` as a Maven project in your IDE and run `app.WorkoutManagerApp`. The app connects to the team's Supabase project by default. Unfollow requires the migration listed below.

### Exercise library

To search the full WorkoutX library, set your WorkoutX key in the environment before starting the app:

```sh
WORKOUTX_API_KEY=your-key ./mvnw compile exec:exec
```

In an IDE, add `WORKOUTX_API_KEY` to the run configuration's environment variables. Never put the key in a tracked file. Without a key, the Exercise Library and the plan editor search a small built-in set of exercises (bench press, squat and rollout variations, push-ups and crunches), so every flow still works offline. Exercise pictures need the key, so without it the picture box says there is no picture.

### Build with AI

Build with AI needs your own OpenAI API key, so graders need their own to try it. Set it in the environment before starting the app:

```sh
OPENAI_API_KEY=your-key ./mvnw compile exec:exec
```

In an IDE, add `OPENAI_API_KEY` to the run configuration's environment variables. Unlike the Supabase settings, the key has no default in a bundled file, because that file is committed and shipped with the app and an OpenAI key must stay secret. Without a key, **Build with AI** says the AI helper is unavailable and the rest of the app works as normal.

1. Sign in, open **Workout Plans**, and choose **Build with AI**.
2. Describe your goals, for example `Build muscle, 3 days a week, dumbbells and a pull-up bar, beginner`, and choose **Build plan**.
3. The draft opens in the plan editor as a new plan. Change anything you like, then choose **Save plan**.

### Workout demo

1. Sign in, open **Exercise Library**, and search for `bench`. Select a result to read its muscles and instructions and watch its animation (needs the key). Choose a plan under **Add to plan** and choose **Add**.
2. Open **Workout Plans**, choose **New plan**, name it, and choose **Add exercise...**. Search, select an exercise and choose **Add to plan**. It joins the plan at 3 sets of 10 reps, which you can change in the table. Choose **Done**, then **Save plan**.
3. Select the plan and choose **Start workout**. Enter the weight and reps for a few sets and tick them done, then choose **Finish & save** to see the summary.
4. Start the same plan again. Each set now shows what you did last time.
5. Open **Workout History** to see your total workouts and best lifts, and select the workout to see the sets you logged.

### Following demo

1. Sign in, open **Following**, and search for a second account that has already logged a workout.
2. Select **Follow**. The account appears with this month's workout count and the latest workout date.
3. Select **Follow** again. The app shows **Already following** and still displays one row.
4. Sign out, sign back in as the first account, and reopen **Following** to see the saved bookmark and its activity.
5. Select the bookmark, then choose **Unfollow** beside **Refresh**. The row disappears immediately after the app confirms removal.
6. Choose **Refresh**, then sign out and back in. Reopen **Following** and confirm the account is still absent.
7. Search for the second account by username and choose **Follow** again. The bookmark reappears.

---

## Notes

### Development

- `./mvnw test` checks style and runs the unit tests. `./mvnw verify` also writes a coverage report to `target/site/jacoco/index.html`.
- GitHub Actions runs the same checks on pull requests and pushes to `main`.
- Apply all files in [Supabase migrations](supabase/migrations) in filename order when setting up a project. Apply the [Following workout summary migration](supabase/migrations/20261201190809_following_workout_summary.sql) before running the updated desktop client. Set `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY` to use a different project.
- Following's unit tests use in-memory gateways and its HTTP tests use a loopback server. The [SQL privacy suite](supabase/tests/following_privacy.sql) checks follow ownership, workout summary access, and month boundaries in a migrated test project.
- Plan storage's HTTP tests use the same loopback server. The [plan SQL privacy suite](supabase/tests/workout_plans_privacy.sql) checks plan ownership, starter plans, and name rules in a migrated test project.
- Build with AI's unit tests use a scripted plan generator. The OpenAI HTTP tests use the same loopback server, so they never send a real request.
- Workout storage's HTTP tests use the same loopback server. The [workout SQL privacy suite](supabase/tests/workouts_privacy.sql) checks that workouts are private to their owner and can't be edited or deleted in a migrated test project.

### Using the signed-in user

- Interactors that need the signed-in user depend on `use_case.account.CurrentUserDataAccessInterface`, which `InMemorySessionStore` implements.
- Supabase DAOs send the session token as the bearer token so row-level security applies. Following uses `InMemorySessionStore.accessTokenFor(viewerId)` to bind each request to the account the interactor checked.
- A new screen gets a view model extending `interface_adapter.ViewModel` and is registered with `ViewManager.addView`. Presenters open it by setting `ViewManagerModel`'s state to its view name.

### Exercise progress integration

The signed-in **Progress History** sidebar entry opens the exercise picker and progress chart.
[`WorkoutManagerApp`](src/main/java/app/WorkoutManagerApp.java) gives the interactor the current session and
the shared `SupabaseWorkoutDao` through the use case's read-only history interface. The view uses `PageCalls` and
`PageResponses` to publish results on the Swing event thread only for the current page visit and sign-in.

For the persistence demo, log the same exercise on two dates, including two sessions on one date. Confirm that the
chart shows the heaviest set per date after signing out and signing back in. Sign in as another user and verify that
the first user's points are absent.
