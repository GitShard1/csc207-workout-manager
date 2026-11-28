package use_case.view_exercise_progress;

import entity.Workout;
import use_case.workout_common.WorkoutStorageUnavailableException;

import java.util.List;
import java.util.UUID;

/** The read operation needed by exercise progress. */
@FunctionalInterface
public interface ExerciseProgressHistoryDataAccessInterface {
    /**
     * Loads the signed-in owner's saved workouts, newest first.
     *
     * @param ownerId the owner whose credentials and saved workouts to use
     * @return the saved workouts, or an empty list if the owner has none
     * @throws WorkoutStorageUnavailableException if the history could not be loaded
     */
    List<Workout> getWorkouts(UUID ownerId) throws WorkoutStorageUnavailableException;
}
