package interface_adapter.exercise_progress;

import use_case.view_exercise_progress.ViewExerciseProgressInputBoundary;
import use_case.view_exercise_progress.ViewExerciseProgressInputData;

/** Starts a history load and associates the response with that request. */
public final class ExerciseProgressController {
    private final ViewExerciseProgressInputBoundary inputBoundary;

    public ExerciseProgressController(ViewExerciseProgressInputBoundary inputBoundary) {
        this.inputBoundary = inputBoundary;
    }

    public void load(long requestId) {
        inputBoundary.execute(new ViewExerciseProgressInputData(requestId));
    }
}
