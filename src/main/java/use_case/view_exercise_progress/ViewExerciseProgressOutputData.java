package use_case.view_exercise_progress;

import java.time.LocalDate;
import java.util.List;

/** A snapshot of the owner's progress, with the series ordered by exercise name and ID. */
public record ViewExerciseProgressOutputData(long requestId, List<ExerciseSeries> series) {
    public ViewExerciseProgressOutputData {
        series = List.copyOf(series);
    }

    /** One exercise and its daily results in chronological order. */
    public record ExerciseSeries(String exerciseId, String exerciseName, List<DailyWeight> points) {
        public ExerciseSeries {
            points = List.copyOf(points);
        }
    }

    /** The heaviest completed set for an exercise on this workout date. */
    public record DailyWeight(LocalDate date, double kilograms) {
    }
}
