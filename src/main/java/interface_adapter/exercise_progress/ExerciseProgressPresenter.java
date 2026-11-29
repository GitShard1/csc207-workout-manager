package interface_adapter.exercise_progress;

import interface_adapter.exercise_progress.ExerciseProgressState.Point;
import interface_adapter.exercise_progress.ExerciseProgressState.Series;
import use_case.view_exercise_progress.ViewExerciseProgressOutputBoundary;
import use_case.view_exercise_progress.ViewExerciseProgressOutputData;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Converts the use-case result into chart series and labels for the exercise picker. */
public final class ExerciseProgressPresenter implements ViewExerciseProgressOutputBoundary {
    private final ExerciseProgressViewModel viewModel;
    private final Consumer<Runnable> publish;

    public ExerciseProgressPresenter(ExerciseProgressViewModel viewModel) {
        this(viewModel, Runnable::run);
    }

    public ExerciseProgressPresenter(ExerciseProgressViewModel viewModel, Consumer<Runnable> publish) {
        this.viewModel = viewModel;
        this.publish = publish;
    }

    @Override
    public void prepareSuccessView(ViewExerciseProgressOutputData outputData) {
        final Map<String, Long> nameCounts = outputData.series().stream()
                .collect(Collectors.groupingBy(series -> series.exerciseName().toLowerCase(Locale.ROOT),
                        Collectors.counting()));
        final List<Series> series = outputData.series().stream().map(exercise -> {
            final String name = exercise.exerciseName();
            final String label = nameCounts.get(name.toLowerCase(Locale.ROOT)) > 1
                    ? name + " (" + exercise.exerciseId() + ")" : name;
            final List<Point> points = exercise.points().stream()
                    .map(point -> new Point(point.date(), point.kilograms()))
                    .toList();
            return new Series(label, points);
        }).toList();
        publish.accept(() -> viewModel.showSeries(outputData.requestId(), series));
    }

    @Override
    public void prepareFailView(long requestId, String message) {
        publish.accept(() -> viewModel.showFailure(requestId, message));
    }
}
