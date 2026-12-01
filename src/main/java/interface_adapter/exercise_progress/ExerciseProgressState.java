package interface_adapter.exercise_progress;

import java.time.LocalDate;
import java.util.List;

/** Immutable display state for the Progress History card. */
public record ExerciseProgressState(Status status, List<Series> series, String message) {
    public ExerciseProgressState {
        series = List.copyOf(series);
    }

    public enum Status {
        IDLE, LOADING, LOADED, FAILED
    }

    /** One option in the exercise picker and the points to show when it is selected. */
    public record Series(String exerciseId, String label, List<Point> points) {
        public Series {
            points = List.copyOf(points);
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public record Point(LocalDate date, double kilograms) {
    }
}
