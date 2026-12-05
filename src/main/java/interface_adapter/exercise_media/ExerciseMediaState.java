package interface_adapter.exercise_media;

/**
 * What the exercise picture box shows: the animation of one exercise, or a message instead of it.
 *
 * @param exerciseId the exercise this answer is about, so the view can ignore an answer for an earlier pick;
 *                   {@code null} before any exercise is picked
 * @param animation  the animated GIF's bytes, or {@code null} when there is none
 * @param message    what to show instead of the picture, or {@code null} when the animation is there
 */
public record ExerciseMediaState(String exerciseId, byte[] animation, String message) {

    /**
     * Nothing picked yet.
     *
     * @return an empty state
     */
    public static ExerciseMediaState empty() {
        return new ExerciseMediaState(null, null, null);
    }
}
