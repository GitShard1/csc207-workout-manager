package interface_adapter.exercise_progress;

import interface_adapter.ViewModel;
import interface_adapter.exercise_progress.ExerciseProgressState.Series;
import interface_adapter.exercise_progress.ExerciseProgressState.Status;

import java.util.List;

/** Tracks the one request allowed to publish data to the Progress History card. */
public final class ExerciseProgressViewModel extends ViewModel<ExerciseProgressState> {
    public static final String VIEW_NAME = "Progress History";
    public static final String TITLE = "Progress History";
    private long lastRequestId;

    public ExerciseProgressViewModel() {
        super(VIEW_NAME, new ExerciseProgressState(0, Status.IDLE, List.of(), ""));
    }

    /** Clears any previously displayed series before starting a new load. */
    public synchronized long beginLoad() {
        final long requestId = ++lastRequestId;
        setState(new ExerciseProgressState(requestId, Status.LOADING, List.of(), "Loading exercise progress..."));
        return requestId;
    }

    /** Invalidates an in-flight load when the user leaves, including when they sign out. */
    public synchronized void clear() {
        setState(new ExerciseProgressState(lastRequestId, Status.IDLE, List.of(), ""));
    }

    synchronized void showSeries(long requestId, List<Series> series) {
        if (isLoading(requestId)) {
            setState(new ExerciseProgressState(requestId, Status.LOADED, series, ""));
        }
    }

    /** Reports a failed active load, including failures from the background worker. */
    public synchronized void showFailure(long requestId, String message) {
        if (isLoading(requestId)) {
            setState(new ExerciseProgressState(requestId, Status.FAILED, List.of(), message));
        }
    }

    // The worker publishes through the presenter while the EDT starts or invalidates requests.
    private boolean isLoading(long requestId) {
        return getState().requestId() == requestId && getState().status() == Status.LOADING;
    }
}
