package interface_adapter.exercise_media;

import use_case.show_exercise_media.ShowExerciseMediaInputBoundary;
import use_case.show_exercise_media.ShowExerciseMediaInputData;

/** Controller for Show Exercise Media: asks for the picked exercise's animation. */
public class ExerciseMediaController {
    private final ShowExerciseMediaInputBoundary interactor;

    /**
     * Creates a controller.
     *
     * @param interactor the use case to run
     */
    public ExerciseMediaController(ShowExerciseMediaInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Fetches the exercise's animation. The answer arrives through the presenter. May wait on the network, so call
     * it off the Swing thread.
     *
     * @param exerciseId the picked exercise's ID
     */
    public void execute(String exerciseId) {
        interactor.execute(new ShowExerciseMediaInputData(exerciseId));
    }
}
