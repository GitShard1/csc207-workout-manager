package interface_adapter.exercise_progress;

import interface_adapter.exercise_progress.ExerciseProgressState.Point;
import interface_adapter.exercise_progress.ExerciseProgressState.Series;
import interface_adapter.exercise_progress.ExerciseProgressState.Status;
import org.junit.jupiter.api.Test;
import use_case.view_exercise_progress.ViewExerciseProgressOutputData;
import use_case.view_exercise_progress.ViewExerciseProgressOutputData.DailyWeight;
import use_case.view_exercise_progress.ViewExerciseProgressOutputData.ExerciseSeries;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExerciseProgressAdaptersTest {
    private static final LocalDate DATE = LocalDate.of(2026, 11, 1);
    private final ExerciseProgressViewModel model = new ExerciseProgressViewModel();
    private final ExerciseProgressPresenter presenter = new ExerciseProgressPresenter(model);

    @Test
    void controllerStartsAHistoryLoad() {
        final AtomicBoolean executed = new AtomicBoolean();
        new ExerciseProgressController(() -> executed.set(true)).load();

        assertTrue(executed.get());
    }

    @Test
    void presenterRelaysPointsAndDisambiguatesExerciseLabels() {
        presenter.prepareSuccessView(new ViewExerciseProgressOutputData(List.of(
                new ExerciseSeries("1", "Press", List.of(new DailyWeight(DATE, 45))),
                new ExerciseSeries("2", "press", List.of(new DailyWeight(DATE, 50))),
                new ExerciseSeries("3", "Squat", List.of(new DailyWeight(DATE, 65))))));

        assertEquals(new ExerciseProgressState(Status.LOADED, List.of(
                new Series("1", "Press (1)", List.of(new Point(DATE, 45))),
                new Series("2", "press (2)", List.of(new Point(DATE, 50))),
                new Series("3", "Squat", List.of(new Point(DATE, 65)))), ""),
                model.getState());
    }

    @Test
    void newLoadsClearThePreviousSeries() {
        presenter.prepareSuccessView(new ViewExerciseProgressOutputData(
                List.of(new ExerciseSeries("1", "Press", List.of(new DailyWeight(DATE, 45))))));

        model.beginLoad();

        assertEquals(Status.LOADING, model.getState().status());
        assertTrue(model.getState().series().isEmpty());
    }

    @Test
    void failurePublishesAnEmptyRetryState() {
        presenter.prepareFailView("Try again.");

        assertEquals(new ExerciseProgressState(Status.FAILED, List.of(), "Try again."),
                model.getState());
    }
}
