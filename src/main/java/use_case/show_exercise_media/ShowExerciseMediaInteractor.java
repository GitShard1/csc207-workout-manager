package use_case.show_exercise_media;

/**
 * Show Exercise Media: fetches the picked exercise's animation. Media is looked up by exercise ID rather than
 * stored on the exercise, because the library's media links need the API key.
 */
public class ShowExerciseMediaInteractor implements ShowExerciseMediaInputBoundary {
    static final String NO_EXERCISE_MESSAGE = "No exercise picked.";
    static final String UNAVAILABLE_MESSAGE = "No picture for this exercise.";

    private final ExerciseMediaDataAccessInterface media;
    private final ShowExerciseMediaOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param media     where animations come from
     * @param presenter where the result goes
     */
    public ShowExerciseMediaInteractor(ExerciseMediaDataAccessInterface media,
                                       ShowExerciseMediaOutputBoundary presenter) {
        this.media = media;
        this.presenter = presenter;
    }

    /**
     * Reports the animation, or a message when the ID is blank or the animation can't be fetched. Never throws for
     * a missing animation: the rest of the exercise's details still show.
     *
     * @param inputData which exercise
     */
    @Override
    public void execute(ShowExerciseMediaInputData inputData) {
        final String exerciseId = inputData.exerciseId();
        if (exerciseId == null || exerciseId.isBlank()) {
            presenter.prepareFailView(exerciseId, NO_EXERCISE_MESSAGE);
            return;
        }
        try {
            presenter.prepareSuccessView(new ShowExerciseMediaOutputData(exerciseId, media.fetchAnimation(exerciseId)));
        } catch (ExerciseMediaUnavailableException e) {
            presenter.prepareFailView(exerciseId, UNAVAILABLE_MESSAGE);
        }
    }
}
