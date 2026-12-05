package use_case.show_exercise_media;

/**
 * An exercise's animation.
 *
 * @param exerciseId the exercise it belongs to
 * @param animation  the animated GIF's bytes
 */
public record ShowExerciseMediaOutputData(String exerciseId, byte[] animation) {
}
