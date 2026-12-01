package use_case.show_exercise_media;

/**
 * How the Show Exercise Media use case reports back. Both calls name the exercise, so the view can ignore an answer
 * that arrives after the user picked another one.
 */
public interface ShowExerciseMediaOutputBoundary {

    /**
     * Shows the animation.
     *
     * @param outputData the exercise's ID and animation
     */
    void prepareSuccessView(ShowExerciseMediaOutputData outputData);

    /**
     * Shows that there is no animation.
     *
     * @param exerciseId   the exercise asked about
     * @param errorMessage a message to show the user
     */
    void prepareFailView(String exerciseId, String errorMessage);
}
