package data_access;

import entity.Exercise;
import use_case.build_ai_plan.CuratedExercisesDataAccessInterface;
import use_case.plan_common.ExerciseLookupDataAccessInterface;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The popular exercises that Build with AI chooses from, bundled with the app. Each one's metadata was captured
 * once from WorkoutX, in WorkoutX's own response format, so building a plan never calls WorkoutX. It also lets the
 * plan use cases look up a curated exercise by ID when the user saves an AI draft.
 */
public final class CuratedExerciseLibrary implements CuratedExercisesDataAccessInterface,
        ExerciseLookupDataAccessInterface {
    static final String RESOURCE = "/workoutx/curated-exercises.json";

    private final Map<String, Exercise> exercisesById = new LinkedHashMap<>();

    private CuratedExerciseLibrary(List<Exercise> exercises) {
        for (Exercise exercise : exercises) {
            exercisesById.put(exercise.getExerciseID(), exercise);
        }
    }

    /**
     * Loads the bundled exercises.
     *
     * @throws IllegalStateException if the bundled file is missing or can't be read, which means a broken build
     */
    public static CuratedExerciseLibrary bundled() {
        try (InputStream resource = CuratedExerciseLibrary.class.getResourceAsStream(RESOURCE)) {
            if (resource == null) {
                throw new IllegalStateException("The curated exercises are missing from the app.");
            }
            final String json = new String(resource.readAllBytes(), StandardCharsets.UTF_8);
            return new CuratedExerciseLibrary(new WorkoutXExerciseParser().parse(json));
        } catch (IOException | IllegalArgumentException exception) {
            throw new IllegalStateException("The curated exercises can't be read.", exception);
        }
    }

    /** The curated exercises, in the order the bundled file lists them. */
    @Override
    public List<Exercise> curatedExercises() {
        return List.copyOf(exercisesById.values());
    }

    /** Returns the curated exercise with this ID, or {@code null} if it isn't curated (including a null ID). */
    @Override
    public Exercise findById(String exerciseId) {
        if (exerciseId == null) {
            return null;
        }
        return exercisesById.get(exerciseId);
    }
}
