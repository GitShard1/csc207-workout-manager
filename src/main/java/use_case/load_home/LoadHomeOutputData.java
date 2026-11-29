package use_case.load_home;

import java.time.LocalDate;
import java.util.List;

/**
 * Output Data for the Load Home Use Case.
 * This month's totals next to last month's (so the page can show the change), and the most recent workouts.
 */
public class LoadHomeOutputData {

    private final int workoutsThisMonth;
    private final int workoutsLastMonth;
    private final double volumeThisMonth;
    private final double volumeLastMonth;
    private final List<RecentWorkout> recentWorkouts;

    public LoadHomeOutputData(int workoutsThisMonth, int workoutsLastMonth,
                              double volumeThisMonth, double volumeLastMonth,
                              List<RecentWorkout> recentWorkouts) {
        this.workoutsThisMonth = workoutsThisMonth;
        this.workoutsLastMonth = workoutsLastMonth;
        this.volumeThisMonth = volumeThisMonth;
        this.volumeLastMonth = volumeLastMonth;
        this.recentWorkouts = List.copyOf(recentWorkouts);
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
}
