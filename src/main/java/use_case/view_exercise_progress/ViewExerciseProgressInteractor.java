package use_case.view_exercise_progress;

import entity.Exercise;
import entity.ExerciseSet;
import entity.LoggedExercise;
import entity.User;
import entity.Workout;
import use_case.account.CurrentUserDataAccessInterface;
import use_case.view_exercise_progress.ViewExerciseProgressOutputData.DailyWeight;
import use_case.view_exercise_progress.ViewExerciseProgressOutputData.ExerciseSeries;
import use_case.workout_common.WorkoutStorageUnavailableException;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.TreeMap;

/** Builds daily heaviest-set series from the signed-in user's saved workouts. */
public final class ViewExerciseProgressInteractor implements ViewExerciseProgressInputBoundary {
    private final CurrentUserDataAccessInterface session;
    private final ExerciseProgressHistoryDataAccessInterface history;
    private final ViewExerciseProgressOutputBoundary presenter;

    public ViewExerciseProgressInteractor(CurrentUserDataAccessInterface session,
                                          ExerciseProgressHistoryDataAccessInterface history,
                                          ViewExerciseProgressOutputBoundary presenter) {
        this.session = session;
        this.history = history;
        this.presenter = presenter;
    }

    @Override
    public void execute(ViewExerciseProgressInputData inputData) {
        final Optional<User> currentUser = session.currentUser();
        if (currentUser.isEmpty()) {
            presenter.prepareFailView(inputData.requestId(), "Sign in to view your exercise progress.");
            return;
        }

        final UUID ownerId = currentUser.get().getUserID();
        final List<Workout> workouts;
        try {
            workouts = history.getWorkouts(ownerId);
        } catch (WorkoutStorageUnavailableException failure) {
            presenter.prepareFailView(inputData.requestId(), "Couldn't load your exercise progress. Try again.");
            return;
        }

        presenter.prepareSuccessView(new ViewExerciseProgressOutputData(inputData.requestId(),
                dailySeries(ownerId, workouts)));
    }

    private static List<ExerciseSeries> dailySeries(UUID ownerId, List<Workout> workouts) {
        final Map<String, ExerciseHistory> byExerciseId = new HashMap<>();
        for (Workout workout : workouts) {
            if (ownerId.equals(workout.getUserOwnerID())) {
                for (LoggedExercise logged : workout.getExercises()) {
                    addCompletedSets(byExerciseId, workout.getDate(), logged);
                }
            }
        }
        return byExerciseId.entrySet().stream()
                .map(entry -> entry.getValue().toSeries(entry.getKey()))
                .sorted(Comparator.comparing(ExerciseSeries::exerciseName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(ExerciseSeries::exerciseId))
                .toList();
    }

    private static void addCompletedSets(Map<String, ExerciseHistory> byExerciseId, LocalDate date,
                                         LoggedExercise logged) {
        final Exercise exercise = logged.getExercise();
        logged.getCompletedSets().stream().mapToDouble(ExerciseSet::getWeight).max().ifPresent(heaviest ->
                byExerciseId.computeIfAbsent(exercise.getExerciseID(), id -> new ExerciseHistory())
                        .record(date, exercise.getName(), heaviest));
    }

    private static final class ExerciseHistory {
        private final Map<LocalDate, Double> byDate = new TreeMap<>();
        private LocalDate latestDate;
        private String latestName;

        private void record(LocalDate date, String name, double kilograms) {
            byDate.merge(date, kilograms, Math::max);
            // For two names on the same date, keep the first one from the newest-first history.
            if (latestDate == null || date.isAfter(latestDate)) {
                latestDate = date;
                latestName = name;
            }
        }

        private ExerciseSeries toSeries(String exerciseId) {
            final List<DailyWeight> points = byDate.entrySet().stream()
                    .map(entry -> new DailyWeight(entry.getKey(), entry.getValue()))
                    .toList();
            return new ExerciseSeries(exerciseId, latestName, points);
        }
    }
}
