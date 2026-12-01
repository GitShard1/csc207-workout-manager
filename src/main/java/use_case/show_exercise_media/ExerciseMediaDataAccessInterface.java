package use_case.show_exercise_media;

/** Where the Show Exercise Media use case gets an exercise's animation. Owned by the use case (DIP). */
public interface ExerciseMediaDataAccessInterface {

    /**
     * Fetches the exercise's animation, an animated GIF that also serves as its picture.
     *
     * @param exerciseId the exercise library's ID, such as "0025"
     * @return the GIF's bytes
     * @throws ExerciseMediaUnavailableException if the exercise has no animation or it can't be fetched right now
     */
    byte[] fetchAnimation(String exerciseId) throws ExerciseMediaUnavailableException;
}
