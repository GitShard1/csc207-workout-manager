package use_case.show_exercise_media;

/** An exercise's animation couldn't be fetched: no API key, no network, an unknown exercise or a refused request. */
public class ExerciseMediaUnavailableException extends Exception {

    /**
     * Creates the exception.
     *
     * @param message what went wrong, for the log
     * @param cause   the underlying failure, or {@code null}
     */
    public ExerciseMediaUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
