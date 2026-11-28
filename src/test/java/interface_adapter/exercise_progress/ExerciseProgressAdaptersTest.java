package interface_adapter.exercise_progress;

import org.junit.jupiter.api.Test;
import use_case.view_exercise_progress.ViewExerciseProgressInputData;
import use_case.view_exercise_progress.ViewExerciseProgressOutputData;
import use_case.view_exercise_progress.ViewExerciseProgressOutputData.DailyWeight;
import use_case.view_exercise_progress.ViewExerciseProgressOutputData.ExerciseSeries;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExerciseProgressAdaptersTest {
    private static final LocalDate DATE = LocalDate.of(2026, 11, 1);
    private final ExerciseProgressViewModel model = new ExerciseProgressViewModel();
    private final ExerciseProgressPresenter presenter = new ExerciseProgressPresenter(model);

    @Test
    void controllerForwardsTheRequestId() {
        final AtomicReference<ViewExerciseProgressInputData> received = new AtomicReference<>();
        new ExerciseProgressController(received::set).load(42);

        assertEquals(new ViewExerciseProgressInputData(42), received.get());
    }

    @Test
    void presenterRelaysPointsAndDisambiguatesExerciseLabels() {
        final long request = model.beginLoad();
        presenter.prepareSuccessView(new ViewExerciseProgressOutputData(request, List.of(
                new ExerciseSeries("1", "Press", List.of(new DailyWeight(DATE, 45))),
                new ExerciseSeries("2", "press", List.of(new DailyWeight(DATE, 50))),
                new ExerciseSeries("3", "Squat", List.of(new DailyWeight(DATE, 65))))));

        assertEquals(new ExerciseProgressState(request, ExerciseProgressState.Status.LOADED, List.of(
                new ExerciseProgressState.Series("Press (1)", List.of(new ExerciseProgressState.Point(DATE, 45))),
                new ExerciseProgressState.Series("press (2)", List.of(new ExerciseProgressState.Point(DATE, 50))),
                new ExerciseProgressState.Series("Squat", List.of(new ExerciseProgressState.Point(DATE, 65)))), ""),
                model.getState());
    }

    @Test
    void newLoadsClearThePreviousSeriesAndDiscardSupersededResults() {
        final long completed = model.beginLoad();
        presenter.prepareSuccessView(singleSeries(completed));
        final long superseded = model.beginLoad();
        final long active = model.beginLoad();
        final ExerciseProgressState loading = model.getState();

        presenter.prepareSuccessView(singleSeries(superseded));
        presenter.prepareFailView(superseded, "Previous load failed.");
        assertSame(loading, model.getState());
        assertEquals(active, loading.requestId());
        assertTrue(loading.series().isEmpty());

        presenter.prepareSuccessView(singleSeries(active));
        assertEquals(ExerciseProgressState.Status.LOADED, model.getState().status());
    }

    @Test
    void leavingInvalidatesBothSuccessAndFailure() {
        final long request = model.beginLoad();
        model.clear();
        final ExerciseProgressState cleared = model.getState();

        presenter.prepareSuccessView(singleSeries(request));
        presenter.prepareFailView(request, "Previous load failed.");
        assertSame(cleared, model.getState());
        assertEquals(ExerciseProgressState.Status.IDLE, cleared.status());
        assertTrue(cleared.series().isEmpty());
    }

    @Test
    void currentFailurePublishesAnEmptyRetryState() {
        final long request = model.beginLoad();
        presenter.prepareFailView(request, "Try again.");

        assertEquals(new ExerciseProgressState(request, ExerciseProgressState.Status.FAILED, List.of(), "Try again."),
                model.getState());
    }

    private static ViewExerciseProgressOutputData singleSeries(long request) {
        return new ViewExerciseProgressOutputData(request,
                List.of(new ExerciseSeries("1", "Press", List.of(new DailyWeight(DATE, 45)))));
    }
}
