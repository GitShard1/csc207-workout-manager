package use_case.view_workout_history;

import entity.ExerciseSet;
import entity.LoggedExercise;
import entity.User;
import entity.Workout;
import use_case.account.CurrentUserDataAccessInterface;
import use_case.workout_common.WorkoutStorageUnavailableException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The View Workout History Interactor.
 * Loads the user's past workouts newest first, with every set, for the Workout History page (#9).
 */
public class ViewWorkoutHistoryInteractor implements ViewWorkoutHistoryInputBoundary {
    private final ViewWorkoutHistoryUserDataAccessInterface userDataAccessObject;
    private final CurrentUserDataAccessInterface currentUserDataAccessObject;
    private final ViewWorkoutHistoryOutputBoundary userPresenter;

    public ViewWorkoutHistoryInteractor(ViewWorkoutHistoryUserDataAccessInterface workoutHistoryDataAccessInterface,
                                        CurrentUserDataAccessInterface currentUserDataAccessObject,
                                        ViewWorkoutHistoryOutputBoundary workoutHistoryOutputBoundary) {
        this.userDataAccessObject = workoutHistoryDataAccessInterface;
        this.currentUserDataAccessObject = currentUserDataAccessObject;
        this.userPresenter = workoutHistoryOutputBoundary;
    }

    @Override
    public void execute() {
        Optional<User> user = currentUserDataAccessObject.currentUser();
        if (user.isEmpty()) {
            userPresenter.prepareFailView("You need to be logged in to see your workout history.");
            return;
        }

        List<Workout> workouts;
        try {
            workouts = userDataAccessObject.getWorkouts(user.get().getUserID());
        } catch (WorkoutStorageUnavailableException exception) {
            userPresenter.prepareFailView("Couldn't reach your workouts right now. Please try again.");
            return;
        }

        // Already newest first, so the order is kept as is
        List<ViewWorkoutHistoryOutputData.PastWorkout> pastWorkouts = new ArrayList<>();
        for (Workout workout : workouts) {
            pastWorkouts.add(new ViewWorkoutHistoryOutputData.PastWorkout(workout.getWorkoutID(),
                    workout.getDate(), workout.getPlanName(), doneExercises(workout)));
        }

        userPresenter.prepareSuccessView(new ViewWorkoutHistoryOutputData(pastWorkouts));
    }

    /** The workout's exercises as plain data, so the outer layers never get the entities. */
    private static List<ViewWorkoutHistoryOutputData.DoneExercise> doneExercises(Workout workout) {
        List<ViewWorkoutHistoryOutputData.DoneExercise> exercises = new ArrayList<>();
        for (LoggedExercise exercise : workout.getExercises()) {
            List<ViewWorkoutHistoryOutputData.DoneSet> sets = new ArrayList<>();
            for (ExerciseSet set : exercise.getCompletedSets()) {
                sets.add(new ViewWorkoutHistoryOutputData.DoneSet(set.getWeight(), set.getReps()));
            }
            exercises.add(new ViewWorkoutHistoryOutputData.DoneExercise(exercise.getExercise().getName(), sets));
        }

        return exercises;
    }
}
