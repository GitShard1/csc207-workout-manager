package interface_adapter.exercise_media;

import use_case.show_exercise_media.ShowExerciseMediaOutputBoundary;
import use_case.show_exercise_media.ShowExerciseMediaOutputData;

/** The Presenter for Show Exercise Media: puts the animation, or the message, into the view model. */
public class ExerciseMediaPresenter implements ShowExerciseMediaOutputBoundary {
    private final ExerciseMediaViewModel viewModel;

    /**
     * Creates a presenter.
     *
     * @param viewModel the view model to update
     */
    public ExerciseMediaPresenter(ExerciseMediaViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(ShowExerciseMediaOutputData outputData) {
        viewModel.setState(new ExerciseMediaState(outputData.exerciseId(), outputData.animation(), null));
    }

    @Override
    public void prepareFailView(String exerciseId, String errorMessage) {
        viewModel.setState(new ExerciseMediaState(exerciseId, null, errorMessage));
    }
}
