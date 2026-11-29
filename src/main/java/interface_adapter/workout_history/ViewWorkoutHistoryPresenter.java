package interface_adapter.workout_history;

import interface_adapter.log_workout.WorkoutFormat;
import use_case.view_workout_history.ViewWorkoutHistoryOutputBoundary;
import use_case.view_workout_history.ViewWorkoutHistoryOutputData;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * The Presenter for the View Workout History Use Case.
 * Sets are written with Amgalan's WorkoutFormat, so they look the same as on the workout screens.
 */
public class ViewWorkoutHistoryPresenter implements ViewWorkoutHistoryOutputBoundary {

    // History goes back further than this month, so the year is kept: "Nov 27, 2026"
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);

    private final WorkoutHistoryViewModel workoutHistoryViewModel;

    private final Consumer<Runnable> publish;

    public ViewWorkoutHistoryPresenter(WorkoutHistoryViewModel workoutHistoryViewModel) {
        this(workoutHistoryViewModel, Runnable::run);
    }

    public ViewWorkoutHistoryPresenter(WorkoutHistoryViewModel workoutHistoryViewModel,
                                       Consumer<Runnable> publish) {
        this.workoutHistoryViewModel = workoutHistoryViewModel;
        this.publish = publish;
    }

    @Override
    public void prepareSuccessView(ViewWorkoutHistoryOutputData outputData) {
        publish.accept(() -> applySuccess(outputData));
    }

    private void applySuccess(ViewWorkoutHistoryOutputData outputData) {
        List<WorkoutHistoryState.WorkoutItem> items = new ArrayList<>();
        for (ViewWorkoutHistoryOutputData.PastWorkout workout : outputData.getWorkouts()) {
            List<String> exerciseLines = new ArrayList<>();
            for (ViewWorkoutHistoryOutputData.DoneExercise exercise : workout.getExercises()) {
                exerciseLines.add(exercise.getName() + ": " + WorkoutFormat.sets(exercise.getSets()));
            }

            items.add(new WorkoutHistoryState.WorkoutItem(workout.getWorkoutId(), workout.getDate().format(DATE),
                    workout.getPlanName(), exerciseLines));
        }

        // #9 step 6: total workouts + heaviest weight per exercise, same "Squat: 100 kg" wording as the summary page
        int total = outputData.getTotalWorkouts();
        String totalWorkouts = total + (total == 1 ? " workout" : " workouts");

        List<String> bestLifts = new ArrayList<>();
        for (ViewWorkoutHistoryOutputData.BestLift bestLift : outputData.getBestLifts()) {
            bestLifts.add(bestLift.getName() + ": " + WorkoutFormat.weight(bestLift.getWeight()) + " kg");
        }

        workoutHistoryViewModel.setState(new WorkoutHistoryState(items, totalWorkouts, bestLifts, true, null));
    }

    @Override
    public void prepareFailView(String errorMessage) {
        publish.accept(() -> applyFail(errorMessage));
    }

    // Keeps whatever was listed, just adds the error
    private void applyFail(String errorMessage) {
        workoutHistoryViewModel.setState(workoutHistoryViewModel.getState().withError(errorMessage));
    }
}
