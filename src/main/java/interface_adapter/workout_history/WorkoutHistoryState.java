package interface_adapter.workout_history;

import java.util.List;
import java.util.UUID;

/**
 * The State information for the Workout History View.
 * The past workouts as the page shows them, the totals on top, whether they've loaded yet,
 * plus an error if they couldn't be.
 */
public class WorkoutHistoryState {

    private final List<WorkoutItem> workouts;
    private final String totalWorkouts;
    private final List<String> bestLifts;
    private final boolean loaded;
    private final String error;

    public WorkoutHistoryState(List<WorkoutItem> workouts, String totalWorkouts, List<String> bestLifts,
                               boolean loaded, String error) {
        this.workouts = List.copyOf(workouts);
        this.totalWorkouts = totalWorkouts;
        this.bestLifts = List.copyOf(bestLifts);
        this.loaded = loaded;
        this.error = error;
    }

    /** Nothing loaded yet. */
    public static WorkoutHistoryState empty() {
        return new WorkoutHistoryState(List.of(), "", List.of(), false, null);
    }

    /** Same workouts and totals, with a new error on top. */
    public WorkoutHistoryState withError(String newError) {
        return new WorkoutHistoryState(workouts, totalWorkouts, bestLifts, loaded, newError);
    }

    /** Newest first. */
    public List<WorkoutItem> getWorkouts() {
        return workouts;
    }

    /** Like "12 workouts", empty before anything loaded. */
    public String getTotalWorkouts() {
        return totalWorkouts;
    }

    /** One line per exercise, like "Squat: 100 kg", sorted by name. */
    public List<String> getBestLifts() {
        return bestLifts;
    }

    /** True once a load finished, so "no workouts yet" isn't shown while it's still loading. */
    public boolean isLoaded() {
        return loaded;
    }

    public String getError() {
        return error;
    }

    /** One past workout: the list row (date + plan) and what opening it shows. */
    public static class WorkoutItem {
        private final UUID workoutId;
        private final String date;
        private final String planName;
        private final List<String> exerciseLines;

        public WorkoutItem(UUID workoutId, String date, String planName, List<String> exerciseLines) {
            this.workoutId = workoutId;
            this.date = date;
            this.planName = planName;
            this.exerciseLines = List.copyOf(exerciseLines);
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

        /** One line per exercise, like "Squat: 100 kg x 5, 80 kg x 8". */
        public List<String> getExerciseLines() {
            return exerciseLines;
        }
    }
}
