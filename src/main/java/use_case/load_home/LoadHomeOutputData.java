package use_case.load_home;

import java.time.LocalDate;
import java.util.List;

/**
 * Output Data for the Load Home Use Case.
 * This month's totals next to last month's (so the page can show the change), this month's personal records,
 * and the most recent workouts.
 */
public class LoadHomeOutputData {

    private final int workoutsThisMonth;
    private final int workoutsLastMonth;
    private final double volumeThisMonth;
    private final double volumeLastMonth;
    private final List<RecentWorkout> recentWorkouts;
    private final int personalRecordCount;
    private final List<PersonalRecord> personalRecords;

    public LoadHomeOutputData(int workoutsThisMonth, int workoutsLastMonth,
                              double volumeThisMonth, double volumeLastMonth,
                              List<RecentWorkout> recentWorkouts,
                              int personalRecordCount, List<PersonalRecord> personalRecords) {
        this.workoutsThisMonth = workoutsThisMonth;
        this.workoutsLastMonth = workoutsLastMonth;
        this.volumeThisMonth = volumeThisMonth;
        this.volumeLastMonth = volumeLastMonth;
        this.recentWorkouts = List.copyOf(recentWorkouts);
        this.personalRecordCount = personalRecordCount;
        this.personalRecords = List.copyOf(personalRecords);
    }

    public int getWorkoutsThisMonth() {
        return workoutsThisMonth;
    }

    public int getWorkoutsLastMonth() {
        return workoutsLastMonth;
    }

    /** Total kg lifted this month. */
    public double getVolumeThisMonth() {
        return volumeThisMonth;
    }

    /** Total kg lifted last month. */
    public double getVolumeLastMonth() {
        return volumeLastMonth;
    }

    /** Newest first. */
    public List<RecentWorkout> getRecentWorkouts() {
        return recentWorkouts;
    }

    /** How many exercises got a new personal record this month (can be more than the records listed). */
    public int getPersonalRecordCount() {
        return personalRecordCount;
    }

    /** This month's newest personal records, newest first. */
    public List<PersonalRecord> getPersonalRecords() {
        return personalRecords;
    }

    /** One row of the recent workouts table. */
    public static class RecentWorkout {
        private final LocalDate date;
        private final String planName;
        private final int exerciseCount;
        private final double volume;

        public RecentWorkout(LocalDate date, String planName, int exerciseCount, double volume) {
            this.date = date;
            this.planName = planName;
            this.exerciseCount = exerciseCount;
            this.volume = volume;
        }

        public LocalDate getDate() {
            return date;
        }

        public String getPlanName() {
            return planName;
        }

        public int getExerciseCount() {
            return exerciseCount;
        }

        /** Total kg lifted in this workout. */
        public double getVolume() {
            return volume;
        }
    }

    /** One exercise's new best this month, next to its best from before this month. */
    public static class PersonalRecord {
        private final String exerciseName;
        private final double weight;
        private final double previousBest;
        private final LocalDate date;

        public PersonalRecord(String exerciseName, double weight, double previousBest, LocalDate date) {
            this.exerciseName = exerciseName;
            this.weight = weight;
            this.previousBest = previousBest;
            this.date = date;
        }

        public String getExerciseName() {
            return exerciseName;
        }

        /** The new best, in kg. */
        public double getWeight() {
            return weight;
        }

        /** The best before this month, in kg. */
        public double getPreviousBest() {
            return previousBest;
        }

        /** The day the new best was lifted. */
        public LocalDate getDate() {
            return date;
        }
    }
}
