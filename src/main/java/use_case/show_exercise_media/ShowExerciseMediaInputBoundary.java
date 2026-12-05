package use_case.show_exercise_media;

/** Starts the Show Exercise Media use case. */
public interface ShowExerciseMediaInputBoundary {

    /**
     * Fetches the exercise's animation and reports it, or why it's missing, to the presenter.
     *
     * @param inputData which exercise
     */
    void execute(ShowExerciseMediaInputData inputData);
}
