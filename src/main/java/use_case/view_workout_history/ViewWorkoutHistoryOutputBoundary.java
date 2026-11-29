package use_case.view_workout_history;

/**
 * The output boundary for the View Workout History Use Case.
 */
public interface ViewWorkoutHistoryOutputBoundary {

    /** The workouts were loaded (the list can be empty). */
    void prepareSuccessView(ViewWorkoutHistoryOutputData outputData);

    /** The workouts couldn't be loaded, and errorMessage says why. */
    void prepareFailView(String errorMessage);
}
