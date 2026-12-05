package interface_adapter.exercise_media;

import interface_adapter.ViewModel;

/** The View Model for the exercise picture on the Exercise Library page. */
public class ExerciseMediaViewModel extends ViewModel<ExerciseMediaState> {

    public static final String VIEW_NAME = "Exercise media";

    /** Starts with no exercise picked. */
    public ExerciseMediaViewModel() {
        super(VIEW_NAME, ExerciseMediaState.empty());
    }
}
