package interface_adapter.workout_history;

import java.util.List;
import java.util.UUID;

/**
 * The State information for the Workout History View.
 * The past workouts and best lifts as the page's tables show them, whether they've loaded yet,
 * plus an error if they couldn't be.
 */
public class WorkoutHistoryState {
    private final List<WorkoutItem> workouts;
    private final String workoutsTitle;
    private final List<BestLiftRow> bestLifts;
    private final boolean loaded;
    private final String error;

    public WorkoutHistoryState(List<WorkoutItem> workouts, String workoutsTitle, List<BestLiftRow> bestLifts,
                               boolean loaded, String error) {
        this.workouts = List.copyOf(workouts);
        this.workoutsTitle = workoutsTitle;
        this.bestLifts = List.copyOf(bestLifts);
        this.loaded = loaded;
        this.error = error;
    }

    /** Nothing loaded yet. */
    public static WorkoutHistoryState empty() {
        return new WorkoutHistoryState(List.of(), "Workouts", List.of(), false, null);
    }

    /** Same workouts and best lifts, with a new error on top. */
    public WorkoutHistoryState withError(String newError) {
        return new WorkoutHistoryState(workouts, workoutsTitle, bestLifts, loaded, newError);
    }

    /** Newest first. */
    public List<WorkoutItem> getWorkouts() {
        return workouts;
    }

    /** The workouts card's title with the total, like "Workouts (12)". */
    public String getWorkoutsTitle() {
        return workoutsTitle;
    }

    /** One row per exercise, sorted by name. */
    public List<BestLiftRow> getBestLifts() {
        return bestLifts;
    }

    /** True once a load finished, so "no workouts yet" isn't shown while it's still loading. */
    public boolean isLoaded() {
        return loaded;
    }

    public String getError() {
        return error;
    }

    /** One past workout: its row in the workouts table, and the exercises shown when it's picked. */
    public static class WorkoutItem {
        private final UUID workoutId;
        private final String date;
        private final String planName;
        private final String exerciseCount;
        private final String volume;
        private final List<ExerciseRow> exercises;

        public WorkoutItem(UUID workoutId, String date, String planName, String exerciseCount, String volume,
                           List<ExerciseRow> exercises) {
            this.workoutId = workoutId;
            this.date = date;
            this.planName = planName;
            this.exerciseCount = exerciseCount;
            this.volume = volume;
            this.exercises = List.copyOf(exercises);
        }

        public UUID getWorkoutId() {
            return workoutId;
        }

        public String getDate() {
            return date;
        }

        public String getPlanName() {
            return planName;
        }

        public String getExerciseCount() {
            return exerciseCount;
        }

        /** Like "4280 kg". */
        public String getVolume() {
            return volume;
        }

        public List<ExerciseRow> getExercises() {
            return exercises;
        }
    }

    /** One exercise in a picked workout: "Squat", "100 kg x 5, 80 kg x 8". */
    public record ExerciseRow(String exercise, String sets) {
    }

    /** One best lift: "Squat", "100 kg". */
    public record BestLiftRow(String exercise, String best) {
    }
}
