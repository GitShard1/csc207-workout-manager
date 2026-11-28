package use_case.view_exercise_progress;

/** Loads the exercise progress of the current user. */
@FunctionalInterface
public interface ViewExerciseProgressInputBoundary {
    void execute(ViewExerciseProgressInputData inputData);
}
