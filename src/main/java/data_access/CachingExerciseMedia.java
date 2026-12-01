package data_access;

import use_case.show_exercise_media.ExerciseMediaDataAccessInterface;
import use_case.show_exercise_media.ExerciseMediaUnavailableException;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Remembers each exercise's animation for the rest of the run, so picking an exercise again spends no request.
 * It wraps another media source and looks the same from outside (the Decorator pattern), like
 * {@link CachingExerciseSearch} does for searches. Failures are never remembered, so the next pick tries again.
 */
public class CachingExerciseMedia implements ExerciseMediaDataAccessInterface {
    private final ExerciseMediaDataAccessInterface wrapped;
    // Fetches run on background threads. shortcut: unbounded and lost on exit; fine for a session's few dozen GIFs
    private final Map<String, byte[]> animationsById = new ConcurrentHashMap<>();

    /**
     * Creates a cache in front of another media source.
     *
     * @param wrapped the source to ask when an animation isn't cached yet
     */
    public CachingExerciseMedia(ExerciseMediaDataAccessInterface wrapped) {
        this.wrapped = wrapped;
    }

    /**
     * Returns the cached animation, or asks the wrapped source and caches its answer.
     *
     * @param exerciseId the exercise's ID
     * @return the GIF's bytes
     * @throws ExerciseMediaUnavailableException if the animation isn't cached and the wrapped source fails
     */
    @Override
    public byte[] fetchAnimation(String exerciseId) throws ExerciseMediaUnavailableException {
        final byte[] cached = animationsById.get(exerciseId);
        if (cached != null) {
            return cached;
        }
        final byte[] animation = wrapped.fetchAnimation(exerciseId);
        animationsById.put(exerciseId, animation);
        return animation;
    }
}
