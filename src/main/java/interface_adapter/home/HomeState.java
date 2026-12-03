package interface_adapter.home;

import java.util.List;

/**
 * The State information for the Home View (shown as the Dashboard).
 * Who's signed in, plus the workout summary once Load Home has run (or the error if it couldn't).
 */
public record HomeState(String signedInAs, String handle, Summary summary, String error) {

    // Just signed in, summary not loaded yet
    public HomeState(String signedInAs, String handle) {
        this(signedInAs, handle, Summary.empty(), null);
    }

    public static HomeState empty() {
        return new HomeState("", "");
    }

    /** Same person, new summary (clears any old error). */
    public HomeState withSummary(Summary newSummary) {
        return new HomeState(signedInAs, handle, newSummary, null);
    }

    /** Same person and summary, plus an error to show. */
    public HomeState withError(String newError) {
        return new HomeState(signedInAs, handle, summary, newError);
    }

    /**
     * The Dashboard's workout numbers, already worded for the screen ("8", "+2 from last month").
     * {@code loaded} is false until Load Home has succeeded, so the page doesn't claim there are no workouts yet.
     */
    public record Summary(boolean loaded, String workoutsThisMonth, String workoutsChange, String volumeThisMonth,
                          String volumeChange, String personalRecordsTitle, List<PersonalRecordCard> personalRecords,
                          List<RecentWorkoutRow> recentWorkouts) {

        public Summary {
            personalRecords = List.copyOf(personalRecords);
            recentWorkouts = List.copyOf(recentWorkouts);
        }

        /** Nothing loaded yet. */
        public static Summary empty() {
            return new Summary(false, "", "", "", "", "Personal records this month", List.of(), List.of());
        }
    }

    /** One personal record on the Dashboard: "Squat", "100 kg", "was 95 kg, Nov 7". */
    public record PersonalRecordCard(String exercise, String best, String previousBest) {
    }

    /** One row of the recent workouts table. */
    public record RecentWorkoutRow(String date, String workout, String exercises, String volume) {
    }
}
