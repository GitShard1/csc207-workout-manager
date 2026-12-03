package interface_adapter.workout_history;

import org.junit.jupiter.api.Test;
import use_case.view_workout_history.ViewWorkoutHistoryOutputData;
import use_case.workout_common.SetEntry;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ViewWorkoutHistoryPresenterTest {
    private final WorkoutHistoryViewModel viewModel = new WorkoutHistoryViewModel();
    private final ViewWorkoutHistoryPresenter presenter = new ViewWorkoutHistoryPresenter(viewModel);

    @Test
    void successListsEachWorkoutWithItsSetsWrittenOutTest() {
        UUID workoutId = UUID.randomUUID();

        presenter.prepareSuccessView(new ViewWorkoutHistoryOutputData(List.of(
                new ViewWorkoutHistoryOutputData.PastWorkout(workoutId, LocalDate.of(2026, 11, 27), "Leg day", List.of(
                        new ViewWorkoutHistoryOutputData.DoneExercise("Squat",
                                List.of(new SetEntry(100, 5), new SetEntry(62.5, 8))),
                        new ViewWorkoutHistoryOutputData.DoneExercise("Lunge", List.of(new SetEntry(20, 10)))),
                        1200.4)),
                List.of()));

        WorkoutHistoryState state = viewModel.getState();
        assertTrue(state.isLoaded());
        WorkoutHistoryState.WorkoutItem item = state.getWorkouts().get(0);
        assertEquals(workoutId, item.getWorkoutId());
        assertEquals("Nov 27, 2026", item.getDate());
        assertEquals("Leg day", item.getPlanName());

        // Same columns as the Dashboard's recent workouts, volume in whole kg
        assertEquals("2", item.getExerciseCount());
        assertEquals("1200 kg", item.getVolume());

        // Same set wording as the workout screens (WorkoutFormat)
        assertEquals(List.of(new WorkoutHistoryState.ExerciseRow("Squat", "100 kg x 5, 62.5 kg x 8"),
                new WorkoutHistoryState.ExerciseRow("Lunge", "20 kg x 10")), item.getExercises());
        assertNull(state.getError());
    }

    @Test
    void titleAndBestLiftsAreWordedForThePageTest() {
        presenter.prepareSuccessView(new ViewWorkoutHistoryOutputData(List.of(
                new ViewWorkoutHistoryOutputData.PastWorkout(UUID.randomUUID(), LocalDate.of(2026, 11, 27),
                        "Leg day", List.of(), 0)),
                List.of(new ViewWorkoutHistoryOutputData.BestLift("Pull-up", 0),
                        new ViewWorkoutHistoryOutputData.BestLift("Squat", 102.5))));

        assertEquals("Workouts (1)", viewModel.getState().getWorkoutsTitle());
        assertEquals(List.of(new WorkoutHistoryState.BestLiftRow("Pull-up", "0 kg"),
                new WorkoutHistoryState.BestLiftRow("Squat", "102.5 kg")), viewModel.getState().getBestLifts());
    }

    @Test
    void noWorkoutsIsLoadedButEmptyTest() {
        presenter.prepareSuccessView(new ViewWorkoutHistoryOutputData(List.of(), List.of()));

        assertTrue(viewModel.getState().isLoaded());
        assertTrue(viewModel.getState().getWorkouts().isEmpty());
        assertEquals("Workouts (0)", viewModel.getState().getWorkoutsTitle());
    }

    @Test
    void failKeepsTheListAndShowsTheErrorTest() {
        presenter.prepareSuccessView(new ViewWorkoutHistoryOutputData(List.of(
                new ViewWorkoutHistoryOutputData.PastWorkout(UUID.randomUUID(), LocalDate.of(2026, 11, 27),
                        "Leg day", List.of(), 0)), List.of()));

        presenter.prepareFailView("Couldn't reach your workouts right now. Please try again.");

        assertEquals(1, viewModel.getState().getWorkouts().size());
        assertEquals("Couldn't reach your workouts right now. Please try again.", viewModel.getState().getError());
    }

    @Test
    void failBeforeAnyLoadIsNotLoadedTest() {
        presenter.prepareFailView("Couldn't reach your workouts right now. Please try again.");

        // So the page doesn't also say "no workouts yet" under the error
        assertFalse(viewModel.getState().isLoaded());
    }
}
