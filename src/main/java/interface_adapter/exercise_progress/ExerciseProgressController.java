package interface_adapter.exercise_progress;

import use_case.view_exercise_progress.ViewExerciseProgressInputBoundary;

/** Starts a history load for the current user. */
public final class ExerciseProgressController {
    private final ViewExerciseProgressInputBoundary inputBoundary;

    public ExerciseProgressController(ViewExerciseProgressInputBoundary inputBoundary) {
        this.inputBoundary = inputBoundary;
    }

    public void load() {
        inputBoundary.execute();
    }
}
