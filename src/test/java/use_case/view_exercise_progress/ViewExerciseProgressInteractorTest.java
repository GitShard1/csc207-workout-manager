package use_case.view_exercise_progress;

import entity.BodyPart;
import entity.Exercise;
import entity.ExerciseSet;
import entity.Workout;
import org.junit.jupiter.api.Test;
import use_case.view_exercise_progress.ViewExerciseProgressOutputData.DailyWeight;
import use_case.view_exercise_progress.ViewExerciseProgressOutputData.ExerciseSeries;
import use_case.workout_common.WorkoutStorageUnavailableException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;
import static use_case.workout_common.WorkoutFixtures.BENCH_PRESS;
import static use_case.workout_common.WorkoutFixtures.SQUAT;
import static use_case.workout_common.WorkoutFixtures.USER;
import static use_case.workout_common.WorkoutFixtures.earlierWorkout;
import static use_case.workout_common.WorkoutFixtures.logged;

class ViewExerciseProgressInteractorTest {
    private static final long REQUEST_ID = 42;
    private static final LocalDate FIRST = LocalDate.of(2026, 11, 1);
    private static final LocalDate LATER = FIRST.plusDays(4);
    private final RecordingOutput output = new RecordingOutput();

    @Test
    void asksForOnlyTheCurrentOwnersHistory() {
        final List<UUID> queries = new ArrayList<>();
        load(ownerId -> {
            queries.add(ownerId);
            return List.of();
        });

        assertEquals(List.of(USER.getUserID()), queries);
        assertEquals(new ViewExerciseProgressOutputData(REQUEST_ID, List.of()), output.success);
        assertNull(output.failure);
    }

    @Test
    void signedOutRequestsFailWithoutReadingHistory() {
        new ViewExerciseProgressInteractor(Optional::empty,
                ownerId -> fail("The gateway must never be called while signed out"), output).execute(request());

        assertEquals(new Failure(REQUEST_ID, "Sign in to view your exercise progress."), output.failure);
        assertNull(output.success);
    }

    @Test
    void storageFailureHasARetryMessageInsteadOfEmptyHistory() {
        load(ownerId -> {
            throw new WorkoutStorageUnavailableException("Private connection details", null);
        });

        assertEquals(new Failure(REQUEST_ID, "Couldn't load your exercise progress. Try again."), output.failure);
        assertNull(output.success);
    }

    @Test
    void keepsTheDailyMaximumAcrossUnsortedWorkoutsAndDuplicateExerciseRows() {
        load(ownerId -> List.of(
                earlierWorkout(LATER, logged(BENCH_PRESS, new ExerciseSet(57.5, 3))),
                earlierWorkout(FIRST, logged(BENCH_PRESS, new ExerciseSet(45, 8), new ExerciseSet(60, 3)),
                        logged(BENCH_PRESS, new ExerciseSet(62.5, 4))),
                earlierWorkout(LATER, logged(BENCH_PRESS, new ExerciseSet(56, 9))),
                earlierWorkout(FIRST, logged(BENCH_PRESS, new ExerciseSet(63, 3), new ExerciseSet(59, 4)))));

        assertEquals(List.of(new ExerciseSeries(BENCH_PRESS.getExerciseID(), BENCH_PRESS.getName(),
                List.of(new DailyWeight(FIRST, 63), new DailyWeight(LATER, 57.5)))), output.success.series());
    }

    @Test
    void usesTheLatestNameForAnExerciseAndOrdersTiedNamesById() {
        final Exercise benchRenamed = exercise(BENCH_PRESS.getExerciseID(), "Chest Press");
        final Exercise differentBench = exercise("0001", "chest press");
        load(ownerId -> List.of(
                earlierWorkout(FIRST, logged(BENCH_PRESS, new ExerciseSet(55, 4)),
                        logged(differentBench, new ExerciseSet(15, 8)), logged(SQUAT, new ExerciseSet(70, 9))),
                earlierWorkout(LATER, logged(benchRenamed, new ExerciseSet(60, 5)))));

        assertEquals(List.of(SQUAT.getExerciseID(), "0001", BENCH_PRESS.getExerciseID()),
                output.success.series().stream().map(ExerciseSeries::exerciseId).toList());
        assertEquals(new ExerciseSeries(BENCH_PRESS.getExerciseID(), "Chest Press",
                List.of(new DailyWeight(FIRST, 55), new DailyWeight(LATER, 60))), output.success.series().getLast());
    }

    @Test
    void keepsFirstLoggedNameWhenTwoEntriesShareTheNewestDate() {
        final Exercise olderName = exercise(BENCH_PRESS.getExerciseID(), "Old Press");
        load(ownerId -> List.of(
                earlierWorkout(LATER, logged(BENCH_PRESS, new ExerciseSet(50, 6))),
                earlierWorkout(LATER, logged(olderName, new ExerciseSet(60, 4)))));

        assertEquals(new ExerciseSeries(BENCH_PRESS.getExerciseID(), BENCH_PRESS.getName(),
                List.of(new DailyWeight(LATER, 60))), output.success.series().getFirst());
    }

    @Test
    void keepsZeroWeightAndOmitsDatesAndExercisesWithoutCompletedSets() {
        load(ownerId -> List.of(
                earlierWorkout(FIRST, logged(BENCH_PRESS), logged(SQUAT, new ExerciseSet(0, 10))),
                earlierWorkout(FIRST.plusDays(1)),
                earlierWorkout(LATER, logged(SQUAT))));

        assertEquals(List.of(new ExerciseSeries(SQUAT.getExerciseID(), SQUAT.getName(),
                List.of(new DailyWeight(FIRST, 0)))), output.success.series());
    }

    @Test
    void neverShowsWorkoutsReturnedForAnotherOwner() {
        final Workout foreign = new Workout(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Other",
                FIRST, List.of(logged(BENCH_PRESS, new ExerciseSet(90, 5))));
        load(ownerId -> List.of(foreign,
                earlierWorkout(FIRST, logged(BENCH_PRESS, new ExerciseSet(45, 8)))));

        assertEquals(List.of(new DailyWeight(FIRST, 45)), output.success.series().getFirst().points());
    }

    @Test
    void reportsAnEmptySeriesListWhenHistoryHasOnlySkippedExercises() {
        load(ownerId -> List.of(earlierWorkout(FIRST, logged(BENCH_PRESS))));

        assertEquals(new ViewExerciseProgressOutputData(REQUEST_ID, List.of()), output.success);
    }

    @Test
    void outputMakesDefensiveCopiesOfBothLists() {
        final List<DailyWeight> weights = new ArrayList<>(List.of(new DailyWeight(FIRST, 35)));
        final List<ExerciseSeries> series = new ArrayList<>(List.of(new ExerciseSeries("press", "Press", weights)));
        final ViewExerciseProgressOutputData result = new ViewExerciseProgressOutputData(REQUEST_ID, series);

        weights.clear();
        series.clear();
        assertEquals(List.of(new DailyWeight(FIRST, 35)), result.series().getFirst().points());
        assertThrows(UnsupportedOperationException.class, result.series()::clear);
        assertThrows(UnsupportedOperationException.class, result.series().getFirst().points()::clear);
    }

    private void load(ExerciseProgressHistoryDataAccessInterface history) {
        new ViewExerciseProgressInteractor(() -> Optional.of(USER), history, output).execute(request());
    }

    private static ViewExerciseProgressInputData request() {
        return new ViewExerciseProgressInputData(REQUEST_ID);
    }

    private static Exercise exercise(String id, String name) {
        return new Exercise(id, name, "", BodyPart.CHEST, "", List.of(), "", "", List.of());
    }

    private record Failure(long requestId, String message) {
    }

    private static final class RecordingOutput implements ViewExerciseProgressOutputBoundary {
        private ViewExerciseProgressOutputData success;
        private Failure failure;

        @Override
        public void prepareSuccessView(ViewExerciseProgressOutputData outputData) {
            success = outputData;
        }

        @Override
        public void prepareFailView(long requestId, String message) {
            failure = new Failure(requestId, message);
        }
    }
}
