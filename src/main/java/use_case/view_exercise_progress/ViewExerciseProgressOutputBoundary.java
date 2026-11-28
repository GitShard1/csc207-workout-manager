package use_case.view_exercise_progress;

/** Reports the result of loading the current user's exercise progress. */
public interface ViewExerciseProgressOutputBoundary {
    void prepareSuccessView(ViewExerciseProgressOutputData outputData);

    void prepareFailView(long requestId, String message);
}
