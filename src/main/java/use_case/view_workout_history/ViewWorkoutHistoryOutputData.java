package use_case.view_workout_history;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Output Data for the View Workout History Use Case.
 * Every past workout, newest first, each with the sets that were done (so opening one doesn't need another load).
 */
public class ViewWorkoutHistoryOutputData {

    private final List<PastWorkout> workouts;

    public ViewWorkoutHistoryOutputData(List<PastWorkout> workouts) {
        this.workouts = List.copyOf(workouts);
    }

    /** Newest first. */
    public List<PastWorkout> getWorkouts() {
        return workouts;
    }

    /** One past workout: when, which plan, and what was done. */
    public static class PastWorkout {
        private final UUID workoutId;
        private final LocalDate date;
        private final String planName;
        private final List<DoneExercise> exercises;

        public PastWorkout(UUID workoutId, LocalDate date, String planName, List<DoneExercise> exercises) {
            this.workoutId = workoutId;
            this.date = date;
            this.planName = planName;
            this.exercises = List.copyOf(exercises);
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
    }

    /** One exercise in a past workout, with its sets in order. */
    public static class DoneExercise {
        private final String name;
        private final List<DoneSet> sets;

        public DoneExercise(String name, List<DoneSet> sets) {
            this.name = name;
            this.sets = List.copyOf(sets);
        }

        public String getName() {
            return name;
        }

        public List<DoneSet> getSets() {
            return sets;
        }
    }

    /** One completed set: weight in kg and reps. */
    public static class DoneSet {
        private final double weight;
        private final int reps;

        public DoneSet(double weight, int reps) {
            this.weight = weight;
            this.reps = reps;
        }

        public double getWeight() {
            return weight;
        }

        public int getReps() {
            return reps;
        }
    }
}
