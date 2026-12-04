package use_case.load_home;

import entity.LoggedExercise;
import entity.User;
import entity.Workout;
import use_case.account.CurrentUserDataAccessInterface;
import use_case.workout_common.WorkoutStorageUnavailableException;

import java.time.Clock;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * The Load Home Interactor.
 * Sums up the user's workouts for the Dashboard: this month vs last month, this month's personal records,
 * plus the latest few workouts.
 */
public class LoadHomeInteractor implements LoadHomeInputBoundary {

    // Kept small on purpose, the full list is Workout History's job (#9)
    private static final int RECENT_WORKOUTS_SHOWN = 5;

    // One column each on the Dashboard, so only the newest few (the count still says how many there are)
    private static final int PERSONAL_RECORDS_SHOWN = 4;

    private final LoadHomeWorkoutHistoryDataAccessInterface workoutHistoryDataAccessObject;
    private final CurrentUserDataAccessInterface currentUserDataAccessObject;
    private final LoadHomeOutputBoundary presenter;

    // Passed in so tests can pick what "this month" is
    private final Clock clock;

    public LoadHomeInteractor(LoadHomeWorkoutHistoryDataAccessInterface workoutHistoryDataAccessObject,
                              CurrentUserDataAccessInterface currentUserDataAccessObject,
                              LoadHomeOutputBoundary presenter,
                              Clock clock) {
        this.workoutHistoryDataAccessObject = workoutHistoryDataAccessObject;
        this.currentUserDataAccessObject = currentUserDataAccessObject;
        this.presenter = presenter;
        this.clock = clock;
    }

    @Override
    public void execute() {
        Optional<User> user = currentUserDataAccessObject.currentUser();
        if (user.isEmpty()) {
            presenter.prepareFailView("You need to be logged in to see your dashboard.");
            return;
        }

        List<Workout> workouts;
        try {
            workouts = workoutHistoryDataAccessObject.getWorkouts(user.get().getUserID());
        } catch (WorkoutStorageUnavailableException exception) {
            presenter.prepareFailView("Couldn't load your dashboard right now. Please try again.");
            return;
        }

        YearMonth thisMonth = YearMonth.now(clock);
        YearMonth lastMonth = thisMonth.minusMonths(1);

        int workoutsThisMonth = 0;
        int workoutsLastMonth = 0;
        double volumeThisMonth = 0;
        double volumeLastMonth = 0;
        for (Workout workout : workouts) {
            YearMonth workoutMonth = YearMonth.from(workout.getDate());
            if (workoutMonth.equals(thisMonth)) {
                workoutsThisMonth++;
                volumeThisMonth += workout.getVolume();

            } else if (workoutMonth.equals(lastMonth)) {
                workoutsLastMonth++;
                volumeLastMonth += workout.getVolume();
            }
        }

        // Workouts already come newest first, so the first few are the latest
        List<LoadHomeOutputData.RecentWorkout> recentWorkouts = new ArrayList<>();
        for (Workout workout : workouts) {
            if (recentWorkouts.size() == RECENT_WORKOUTS_SHOWN) {
                break;
            }
            recentWorkouts.add(new LoadHomeOutputData.RecentWorkout(workout.getDate(), workout.getPlanName(),
                    workout.getExercises().size(), workout.getVolume()));
        }

        List<LoadHomeOutputData.PersonalRecord> personalRecords = personalRecordsIn(workouts, thisMonth);
        List<LoadHomeOutputData.PersonalRecord> recordsShown =
                personalRecords.subList(0, Math.min(PERSONAL_RECORDS_SHOWN, personalRecords.size()));

        presenter.prepareSuccessView(new LoadHomeOutputData(workoutsThisMonth, workoutsLastMonth,
                volumeThisMonth, volumeLastMonth, recentWorkouts, personalRecords.size(), recordsShown));
    }

    /**
     * This month's personal records, newest first. An exercise's heaviest this month has to beat its heaviest from
     * before this month, so doing an exercise for the first time isn't a record (like Finish Workout's rule).
     */
    private static List<LoadHomeOutputData.PersonalRecord> personalRecordsIn(List<Workout> workouts,
                                                                             YearMonth thisMonth) {
        List<Workout> thisMonthsWorkouts = new ArrayList<>();
        List<Workout> earlierWorkouts = new ArrayList<>();
        for (Workout workout : workouts) {
            YearMonth workoutMonth = YearMonth.from(workout.getDate());
            if (workoutMonth.equals(thisMonth)) {
                thisMonthsWorkouts.add(workout);

            } else if (workoutMonth.isBefore(thisMonth)) {
                earlierWorkouts.add(workout);
            }
        }

        List<LoadHomeOutputData.PersonalRecord> records = new ArrayList<>();
        List<String> checkedExerciseIds = new ArrayList<>();
        for (Workout workout : thisMonthsWorkouts) {
            for (LoggedExercise loggedExercise : workout.getExercises()) {
                String exerciseId = loggedExercise.getExercise().getExerciseID();
                if (checkedExerciseIds.contains(exerciseId)) {
                    continue;
                }
                checkedExerciseIds.add(exerciseId);

                // Never done before this month, so there's nothing to beat
                double previousBest = heaviestIn(earlierWorkouts, exerciseId);
                if (previousBest < 0) {
                    continue;
                }

                // No sets done this month is -1, so it never beats the old best (like bestLifts in history)
                double best = heaviestIn(thisMonthsWorkouts, exerciseId);
                if (best <= previousBest) {
                    continue;
                }

                Workout bestWorkout = workoutWithHeaviest(thisMonthsWorkouts, exerciseId);
                records.add(new LoadHomeOutputData.PersonalRecord(loggedExercise.getExercise().getName(),
                        best, previousBest, bestWorkout.getDate()));
            }
        }

        records.sort(Comparator.comparing(LoadHomeOutputData.PersonalRecord::getDate).reversed());
        return records;
    }

    /** Heaviest weight for this exercise over these workouts, or -1 when none of them have it. */
    private static double heaviestIn(List<Workout> workouts, String exerciseId) {
        double heaviest = -1;
        for (Workout workout : workouts) {
            heaviest = Math.max(heaviest, workout.getHeaviestWeight(exerciseId));
        }

        return heaviest;
    }

    /**
     * The workout where this exercise was heaviest. Workouts come newest first, so on a tie the older one wins,
     * which is the day the weight was first lifted. Only called when one of them has a set of this exercise.
     */
    private static Workout workoutWithHeaviest(List<Workout> workouts, String exerciseId) {
        Workout heaviestWorkout = null;
        double heaviest = -1;
        for (Workout workout : workouts) {
            double weight = workout.getHeaviestWeight(exerciseId);
            if (weight >= 0 && weight >= heaviest) {
                heaviestWorkout = workout;
                heaviest = weight;
            }
        }

        return heaviestWorkout;
    }
}
