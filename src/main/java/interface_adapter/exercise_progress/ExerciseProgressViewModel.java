package interface_adapter.exercise_progress;

import interface_adapter.ViewModel;
import interface_adapter.exercise_progress.ExerciseProgressState.Series;
import interface_adapter.exercise_progress.ExerciseProgressState.Status;

import java.util.List;

/** Holds the display state of the Progress History card. */
public final class ExerciseProgressViewModel extends ViewModel<ExerciseProgressState> {
    public static final String VIEW_NAME = "Progress History";
    public static final String TITLE = "Progress History";
    private static final ExerciseProgressState EMPTY = new ExerciseProgressState(Status.IDLE, List.of(), "");

    public ExerciseProgressViewModel() {
        super(VIEW_NAME, EMPTY);
    }

    /** Clears any previously displayed series before starting a new load. */
    public void beginLoad() {
        setState(new ExerciseProgressState(Status.LOADING, List.of(), "Loading exercise progress..."));
    }

    /** Clears the card when the user leaves. */
    public void clear() {
        setState(EMPTY);
    }

    void showSeries(List<Series> series) {
        setState(new ExerciseProgressState(Status.LOADED, series, ""));
    }

    /** Reports a failed load, including failures from the background worker. */
    public void showFailure(String message) {
        setState(new ExerciseProgressState(Status.FAILED, List.of(), message));
    }
}
