package use_case.view_exercise_progress;

/**
 * A request to load progress for the current session.
 *
 * @param requestId identifies the response so the caller can discard it after leaving or refreshing
 */
public record ViewExerciseProgressInputData(long requestId) {
}
