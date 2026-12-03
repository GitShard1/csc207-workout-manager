package use_case.view_workout_history;

import use_case.workout_common.SetEntry;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Output Data for the View Workout History Use Case.
 * Every past workout, newest first, each with the sets that were done (so opening one doesn't need another load),
 * plus the heaviest weight for each exercise ever logged (#9 step 6).
 */
public class ViewWorkoutHistoryOutputData {

    private final List<PastWorkout> workouts;
    private final List<BestLift> bestLifts;

    public ViewWorkoutHistoryOutputData(List<PastWorkout> workouts, List<BestLift> bestLifts) {
        this.workouts = List.copyOf(workouts);
        this.bestLifts = List.copyOf(bestLifts);
    }

    /** Newest first. */
    public List<PastWorkout> getWorkouts() {
        return workouts;
    }

    /** Every workout counts, same list as above. */
    public int getTotalWorkouts() {
        return workouts.size();
    }

    /** One per exercise, sorted by name. */
    public List<BestLift> getBestLifts() {
        return bestLifts;
    }

    /** One past workout: when, which plan, and what was done. */
    public static class PastWorkout {
        private final UUID workoutId;
        private final LocalDate date;
        private final String planName;
        private final List<DoneExercise> exercises;
        private final double volume;

        public PastWorkout(UUID workoutId, LocalDate date, String planName, List<DoneExercise> exercises,
                           double volume) {
            this.workoutId = workoutId;
            this.date = date;
            this.planName = planName;
            this.exercises = List.copyOf(exercises);
            this.volume = volume;
        }

        public UUID getWorkoutId() {
            return workoutId;
        }

        public LocalDate getDate() {
            return date;
        }

        public String getPlanName() {
            return planName;
        }

        /** In the order they were done. */
        public List<DoneExercise> getExercises() {
            return exercises;
        }

        /** Total kg lifted in this workout (Workout.getVolume(), same as the Dashboard). */
        public double getVolume() {
            return volume;
        }
    }

    /** One exercise in a past workout, with its sets in order (the shared SetEntry, same as Log Workout). */
    public static class DoneExercise {
        private final String name;
        private final List<SetEntry> sets;

        public DoneExercise(String name, List<SetEntry> sets) {
            this.name = name;
            this.sets = List.copyOf(sets);
        }

        public String getName() {
            return name;
        }

        public List<SetEntry> getSets() {
            return sets;
        }
    }

    /** The heaviest weight ever lifted for one exercise (its personal record). */
    public static class BestLift {
        private final String name;
        private final double weight;

        public BestLift(String name, double weight) {
            this.name = name;
            this.weight = weight;
        }

        public String getName() {
            return name;
        }

        public double getWeight() {
            return weight;
        }
    }
}
