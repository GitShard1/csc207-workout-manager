package use_case.view_workout_history;

import entity.LoggedExercise;
import entity.User;
import entity.Workout;
import use_case.account.CurrentUserDataAccessInterface;
import use_case.workout_common.SetEntries;
import use_case.workout_common.WorkoutStorageUnavailableException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The View Workout History Interactor.
 * Loads the user's past workouts newest first, with every set, plus their best lift per exercise (#9).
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
                    workout.getDate(), workout.getPlanName(), doneExercises(workout), workout.getVolume()));
        }

        userPresenter.prepareSuccessView(new ViewWorkoutHistoryOutputData(pastWorkouts, bestLifts(workouts)));
    }

    /** The workout's exercises as plain data, so the outer layers never get the entities. */
    private static List<ViewWorkoutHistoryOutputData.DoneExercise> doneExercises(Workout workout) {
        List<ViewWorkoutHistoryOutputData.DoneExercise> exercises = new ArrayList<>();
        for (LoggedExercise exercise : workout.getExercises()) {
            exercises.add(new ViewWorkoutHistoryOutputData.DoneExercise(exercise.getExercise().getName(),
                    SetEntries.from(exercise.getCompletedSets())));
        }

        return exercises;
    }

    /**
     * #9 step 6: "their heaviest weight for each exercise they have logged".
     * Matched by exercise ID so two exercises with the same name stay separate, then sorted by name.
     */
    private static List<ViewWorkoutHistoryOutputData.BestLift> bestLifts(List<Workout> workouts) {
        Map<String, ViewWorkoutHistoryOutputData.BestLift> bestById = new HashMap<>();
        for (Workout workout : workouts) {
            for (LoggedExercise exercise : workout.getExercises()) {
                double heaviest = exercise.getHeaviestWeight();
                if (heaviest < 0) {
                    // No sets done, so nothing to count
                    continue;
                }

                String exerciseId = exercise.getExercise().getExerciseID();
                ViewWorkoutHistoryOutputData.BestLift oldBest = bestById.get(exerciseId);
                boolean heavierThanBefore = oldBest == null || heaviest > oldBest.getWeight();
                if (heavierThanBefore) {
                    bestById.put(exerciseId,
                            new ViewWorkoutHistoryOutputData.BestLift(exercise.getExercise().getName(), heaviest));
                }
            }
        }

        List<ViewWorkoutHistoryOutputData.BestLift> bestLifts = new ArrayList<>(bestById.values());
        bestLifts.sort(Comparator.comparing(ViewWorkoutHistoryOutputData.BestLift::getName));
        return bestLifts;
    }
}
