package interface_adapter.workout_history;

import use_case.view_workout_history.ViewWorkoutHistoryInputBoundary;

/**
 * Controller for the View Workout History Use Case.
 */
public class ViewWorkoutHistoryController {
    private final ViewWorkoutHistoryInputBoundary viewWorkoutHistoryUseCaseInteractor;

    public ViewWorkoutHistoryController(ViewWorkoutHistoryInputBoundary viewWorkoutHistoryUseCaseInteractor) {
        this.viewWorkoutHistoryUseCaseInteractor = viewWorkoutHistoryUseCaseInteractor;
    }

    /** Executes the View Workout History Use Case (loads the signed-in user's past workouts). */
    public void execute() {
        viewWorkoutHistoryUseCaseInteractor.execute();
    }
}
