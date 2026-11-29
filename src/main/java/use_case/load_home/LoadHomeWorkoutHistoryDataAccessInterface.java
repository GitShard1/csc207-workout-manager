package use_case.load_home;

import entity.Workout;
import use_case.workout_common.WorkoutStorageUnavailableException;

import java.util.List;
import java.util.UUID;

/**
 * What Load Home needs from wherever workouts are stored. Only reads, never changes a workout.
 */
public interface LoadHomeWorkoutHistoryDataAccessInterface {

    /** Returns this user's saved workouts, newest first (empty if none). Throws if they can't be reached. */
    List<Workout> getWorkouts(UUID ownerId) throws WorkoutStorageUnavailableException;
}
