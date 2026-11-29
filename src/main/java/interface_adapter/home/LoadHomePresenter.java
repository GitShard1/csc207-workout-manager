package interface_adapter.home;

import use_case.load_home.LoadHomeOutputBoundary;
import use_case.load_home.LoadHomeOutputData;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * The Presenter for the Load Home Use Case.
 * Turns the numbers into what the Dashboard shows ("24,850 kg", "+2 from last month", "Nov 7").
 */
public class LoadHomePresenter implements LoadHomeOutputBoundary {

    // Short like the Figma's table: "Nov 7"
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);

    private final HomeViewModel homeViewModel;

    private final Consumer<Runnable> publish;

    public LoadHomePresenter(HomeViewModel homeViewModel) {
        this(homeViewModel, Runnable::run);
    }

    public LoadHomePresenter(HomeViewModel homeViewModel, Consumer<Runnable> publish) {
        this.homeViewModel = homeViewModel;
        this.publish = publish;
    }

    @Override
    public void prepareSuccessView(LoadHomeOutputData outputData) {
        publish.accept(() -> applySuccess(outputData));
    }

    private void applySuccess(LoadHomeOutputData outputData) {
        List<HomeState.RecentWorkoutRow> rows = new ArrayList<>();
        for (LoadHomeOutputData.RecentWorkout workout : outputData.getRecentWorkouts()) {
            rows.add(new HomeState.RecentWorkoutRow(workout.getDate().format(DATE), workout.getPlanName(),
                    String.valueOf(workout.getExerciseCount()), kilograms(workout.getVolume())));
        }

        long workoutsChange = outputData.getWorkoutsThisMonth() - outputData.getWorkoutsLastMonth();
        long volumeChange = Math.round(outputData.getVolumeThisMonth()) - Math.round(outputData.getVolumeLastMonth());
        HomeState.Summary summary = new HomeState.Summary(
                String.valueOf(outputData.getWorkoutsThisMonth()), changeText(workoutsChange, ""),
                kilograms(outputData.getVolumeThisMonth()), changeText(volumeChange, " kg"),
                rows);

        homeViewModel.setState(homeViewModel.getState().withSummary(summary));
    }

    @Override
    public void prepareFailView(String errorMessage) {
        publish.accept(() -> homeViewModel.setState(homeViewModel.getState().withError(errorMessage)));
    }

    /** Whole kg with thousands commas, like "24,850 kg". */
    private static String kilograms(double kilograms) {
        return String.format(Locale.ROOT, "%,d kg", Math.round(kilograms));
    }

    /** "+2 from last month", "-1,500 kg from last month" or "Same as last month". */
    private static String changeText(long change, String unit) {
        if (change == 0) {
            return "Same as last month";
        }

        String sign = change > 0 ? "+" : "-";
        return sign + String.format(Locale.ROOT, "%,d", Math.abs(change)) + unit + " from last month";
    }
}
