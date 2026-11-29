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
                        new ViewWorkoutHistoryOutputData.DoneExercise("Lunge", List.of(new SetEntry(20, 10)))))),
                List.of()));

        WorkoutHistoryState state = viewModel.getState();
        assertTrue(state.isLoaded());
        WorkoutHistoryState.WorkoutItem item = state.getWorkouts().get(0);
        assertEquals(workoutId, item.getWorkoutId());
        assertEquals("Nov 27, 2026", item.getDate());
        assertEquals("Leg day", item.getPlanName());

        // Same set wording as the workout screens (WorkoutFormat)
        assertEquals(List.of("Squat: 100 kg x 5, 62.5 kg x 8", "Lunge: 20 kg x 10"), item.getExerciseLines());
        assertNull(state.getError());
    }

    @Test
    void totalAndBestLiftsAreWordedForThePageTest() {
        presenter.prepareSuccessView(new ViewWorkoutHistoryOutputData(List.of(
                new ViewWorkoutHistoryOutputData.PastWorkout(UUID.randomUUID(), LocalDate.of(2026, 11, 27),
                        "Leg day", List.of())),
                List.of(new ViewWorkoutHistoryOutputData.BestLift("Pull-up", 0),
                        new ViewWorkoutHistoryOutputData.BestLift("Squat", 102.5))));

        // "1 workout" not "1 workouts"
        assertEquals("1 workout", viewModel.getState().getTotalWorkouts());
        assertEquals(List.of("Pull-up: 0 kg", "Squat: 102.5 kg"), viewModel.getState().getBestLifts());
    }

    @Test
    void noWorkoutsIsLoadedButEmptyTest() {
        presenter.prepareSuccessView(new ViewWorkoutHistoryOutputData(List.of(), List.of()));

        assertTrue(viewModel.getState().isLoaded());
        assertTrue(viewModel.getState().getWorkouts().isEmpty());
        assertEquals("0 workouts", viewModel.getState().getTotalWorkouts());
    }

    @Test
    void failKeepsTheListAndShowsTheErrorTest() {
        presenter.prepareSuccessView(new ViewWorkoutHistoryOutputData(List.of(
                new ViewWorkoutHistoryOutputData.PastWorkout(UUID.randomUUID(), LocalDate.of(2026, 11, 27),
                        "Leg day", List.of())), List.of()));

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
