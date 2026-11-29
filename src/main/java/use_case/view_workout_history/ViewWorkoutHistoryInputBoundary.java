package use_case.view_workout_history;

/**
 * The input boundary for the View Workout History Use Case.
 */
public interface ViewWorkoutHistoryInputBoundary {

    /** Loads the signed-in user's past workouts, newest first. */
    void execute();
}
