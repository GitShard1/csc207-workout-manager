package interface_adapter.workout_history;

import interface_adapter.ViewModel;

/**
 * The View Model for the Workout History View.
 */
public class WorkoutHistoryViewModel extends ViewModel<WorkoutHistoryState> {

    public static final String VIEW_NAME = "Workout History";

    // What the user sees (heading + sidebar)
    public static final String TITLE = "Workout History";

    public WorkoutHistoryViewModel() {
        super(VIEW_NAME, WorkoutHistoryState.empty());
    }
}
