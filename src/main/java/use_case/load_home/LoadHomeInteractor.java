package use_case.load_home;

import entity.User;
import entity.Workout;
import use_case.account.CurrentUserDataAccessInterface;
import use_case.workout_common.WorkoutStorageUnavailableException;

import java.time.Clock;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The Load Home Interactor.
 * Sums up the user's workouts for the Dashboard: this month vs last month, plus the latest few workouts.
 */
public class LoadHomeInteractor implements LoadHomeInputBoundary {

    // Kept small on purpose, the full list is Workout History's job (#9)
    private static final int RECENT_WORKOUTS_SHOWN = 5;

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

        presenter.prepareSuccessView(new LoadHomeOutputData(workoutsThisMonth, workoutsLastMonth,
                volumeThisMonth, volumeLastMonth, recentWorkouts));
    }
}
