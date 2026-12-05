package interface_adapter.add_exercise_to_plan;

import interface_adapter.ViewModel;

/** The View Model for the Exercise Library's Add to plan row. */
public class AddExerciseToPlanViewModel extends ViewModel<AddExerciseToPlanState> {

    public static final String VIEW_NAME = "Add exercise to plan";

    /** Starts with nothing added. */
    public AddExerciseToPlanViewModel() {
        super(VIEW_NAME, AddExerciseToPlanState.empty());
    }
}
