package view;

import entity.BodyPart;
import entity.Exercise;
import entity.ExerciseSet;
import entity.LoggedExercise;
import entity.User;
import entity.Workout;
import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.workout_history.ViewWorkoutHistoryController;
import interface_adapter.workout_history.ViewWorkoutHistoryPresenter;
import interface_adapter.workout_history.WorkoutHistoryViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.view_workout_history.ViewWorkoutHistoryInteractor;
import use_case.view_workout_history.ViewWorkoutHistoryUserDataAccessInterface;
import use_case.workout_common.WorkoutStorageUnavailableException;

import javax.swing.JPanel;
import javax.swing.JTable;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.await;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.label;
import static view.SwingTestSupport.onEdt;

/** Drives the Workout History page with the real interactor + presenter and an in-memory workout store. */
class WorkoutHistoryViewTest {
    private static final User SAM = new User(UUID.randomUUID(), "sam_1", "Sam");
    private static final Exercise SQUAT = new Exercise("0043", "Squat", null, BodyPart.UPPER_LEGS, "Quads",
            List.of(), "Barbell", null, List.of());

    private final ViewManagerModel viewManager = new ViewManagerModel("Log In");
    private final FakeWorkoutStore workoutStore = new FakeWorkoutStore();

    private WorkoutHistoryView history;

    @BeforeEach
    void buildViews() throws Exception {
        onEdt(() -> {
            final WorkoutHistoryViewModel viewModel = new WorkoutHistoryViewModel();

            // One account the whole time, so every response is current
            final PageResponses responses = new PageResponses(() -> 0L, (generation, request) -> request.run());
            final ViewWorkoutHistoryController controller = new ViewWorkoutHistoryController(
                    new ViewWorkoutHistoryInteractor(workoutStore, () -> Optional.of(SAM),
                            new ViewWorkoutHistoryPresenter(viewModel, responses::publish)));
            history = new WorkoutHistoryView(viewModel, controller, viewManager, responses);

            final ViewManager views = new ViewManager(viewManager);
            views.addView("Log In", new JPanel());
            views.addSignedInView(WorkoutHistoryViewModel.VIEW_NAME, WorkoutHistoryViewModel.TITLE, history);
            views.addSignedInView("Following", "Following", new JPanel());
        });
    }

    private static Workout workout(LocalDate date, String planName, double weight, int reps) {
        return new Workout(UUID.randomUUID(), SAM.getUserID(), UUID.randomUUID(), planName, date,
                List.of(new LoggedExercise(SQUAT, List.of(new ExerciseSet(weight, reps)))));
    }

    private JTable table(String name) {
        return find(history, JTable.class, table -> name.equals(table.getName()));
    }

    @Test
    void opensWithPastWorkoutsAndPickingOneShowsItsSets() throws Exception {
        workoutStore.workouts = List.of(
                workout(LocalDate.of(2026, 11, 27), "Leg day", 100, 5),
                workout(LocalDate.of(2026, 11, 20), "Back day", 60, 8));

        onEdt(() -> viewManager.setState(WorkoutHistoryViewModel.VIEW_NAME));
        await(() -> table("Workouts").getRowCount() == 2);

        onEdt(() -> {
            assertEquals("Nov 27, 2026", table("Workouts").getValueAt(0, 0));
            assertEquals("Leg day", table("Workouts").getValueAt(0, 1));
            assertEquals("500 kg", table("Workouts").getValueAt(0, 3));
            assertEquals(0, table("Sets").getRowCount());

            // #9 step 6: the total in the title, 100 kg beats 60 kg as the best squat
            assertEquals("Workouts (2)", label(history, "Total workouts").getText());
            assertEquals("Squat", table("Best lifts").getValueAt(0, 0));
            assertEquals("100 kg", table("Best lifts").getValueAt(0, 1));

            table("Workouts").setRowSelectionInterval(1, 1);
            assertEquals("Back day on Nov 20, 2026", label(history, "Picked workout").getText());
            assertEquals("Squat", table("Sets").getValueAt(0, 0));
            assertEquals("60 kg x 8", table("Sets").getValueAt(0, 1));
        });
    }

    @Test
    void noWorkoutsPointsToWorkoutPlans() throws Exception {
        onEdt(() -> viewManager.setState(WorkoutHistoryViewModel.VIEW_NAME));

        await(() -> label(history, "History status").getText().startsWith("No workouts yet"));
    }

    @Test
    void leavingClearsTheListSoTheNextAccountNeverSeesIt() throws Exception {
        workoutStore.workouts = List.of(workout(LocalDate.of(2026, 11, 27), "Leg day", 100, 5));
        onEdt(() -> viewManager.setState(WorkoutHistoryViewModel.VIEW_NAME));
        await(() -> table("Workouts").getRowCount() == 1);

        onEdt(() -> {
            viewManager.setState("Following");
            assertEquals(0, table("Workouts").getRowCount());
            assertEquals(0, table("Best lifts").getRowCount());
        });
    }

    @Test
    void storageDownShowsTheError() throws Exception {
        workoutStore.unreachable = true;

        onEdt(() -> viewManager.setState(WorkoutHistoryViewModel.VIEW_NAME));

        await(() -> label(history, "History status").getText().startsWith("Couldn't reach"));
    }

    @Test
    void listIsLockedWhileLoadingAndClickableOnceLoaded() throws Exception {
        workoutStore.workouts = List.of(workout(LocalDate.of(2026, 11, 27), "Leg day", 100, 5));
        final CountDownLatch releaseLoad = new CountDownLatch(1);
        workoutStore.releaseLoad = releaseLoad;

        try {
            onEdt(() -> viewManager.setState(WorkoutHistoryViewModel.VIEW_NAME));
            assertTrue(workoutStore.loadStarted.await(5, TimeUnit.SECONDS), "The load should have started");
            onEdt(() -> assertFalse(table("Workouts").isEnabled()));
        } finally {
            releaseLoad.countDown();
        }

        await(() -> table("Workouts").isEnabled() && table("Workouts").getRowCount() == 1);
    }

    private static class FakeWorkoutStore implements ViewWorkoutHistoryUserDataAccessInterface {
        final CountDownLatch loadStarted = new CountDownLatch(1);
        volatile List<Workout> workouts = List.of();
        volatile boolean unreachable;
        volatile CountDownLatch releaseLoad;

        @Override
        public List<Workout> getWorkouts(UUID ownerId) throws WorkoutStorageUnavailableException {
            loadStarted.countDown();
            if (releaseLoad != null) {
                try {
                    releaseLoad.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                }
            }

            if (unreachable) {
                throw new WorkoutStorageUnavailableException("offline", null);
            }

            return workouts;
        }
    }
}
