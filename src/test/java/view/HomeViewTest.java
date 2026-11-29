package view;

import entity.BodyPart;
import entity.Exercise;
import entity.ExerciseSet;
import entity.LoggedExercise;
import entity.User;
import entity.Workout;
import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.home.HomeState;
import interface_adapter.home.HomeViewModel;
import interface_adapter.home.LoadHomeController;
import interface_adapter.home.LoadHomePresenter;
import interface_adapter.logout.LogOutController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.load_home.LoadHomeInteractor;
import use_case.load_home.LoadHomeWorkoutHistoryDataAccessInterface;
import use_case.workout_common.WorkoutStorageUnavailableException;

import javax.swing.JPanel;
import javax.swing.JTable;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.await;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.label;
import static view.SwingTestSupport.onEdt;

/** Drives the Dashboard with the real Load Home interactor + presenter and an in-memory workout store. */
class HomeViewTest {
    private static final User SAM = new User(UUID.randomUUID(), "sam_1", "Sam");
    private static final Exercise SQUAT = new Exercise("0043", "Squat", null, BodyPart.UPPER_LEGS, "Quads",
            List.of(), "Barbell", null, List.of());

    // Nov 28, 2026 is "today" for the dashboard
    private static final Clock TODAY = Clock.fixed(
            LocalDate.of(2026, 11, 28).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private final ViewManagerModel viewManager = new ViewManagerModel("Log In");
    private final FakeWorkoutStore workoutStore = new FakeWorkoutStore();

    private HomeView home;

    @BeforeEach
    void buildViews() throws Exception {
        onEdt(() -> {
            final HomeViewModel homeViewModel = new HomeViewModel();
            homeViewModel.setState(new HomeState("Signed in as Sam", "@sam_1"));

            // One account the whole time, so every response is current
            final PageResponses responses = new PageResponses(() -> 0L, (generation, request) -> request.run());
            final LoadHomeController loadHome = new LoadHomeController(new LoadHomeInteractor(workoutStore,
                    () -> Optional.of(SAM), new LoadHomePresenter(homeViewModel, responses::publish), TODAY));
            home = new HomeView(homeViewModel, new LogOutController(() -> { }), loadHome, viewManager, responses);

            final ViewManager views = new ViewManager(viewManager);
            views.addView("Log In", new JPanel());
            views.addSignedInView(HomeViewModel.VIEW_NAME, HomeViewModel.TITLE, home);
            views.addSignedInView("Following", "Following", new JPanel());
        });
    }

    private static Workout workout(LocalDate date, String planName, double weight, int reps) {
        return new Workout(UUID.randomUUID(), SAM.getUserID(), UUID.randomUUID(), planName, date,
                List.of(new LoggedExercise(SQUAT, List.of(new ExerciseSet(weight, reps)))));
    }

    private JTable recentTable() {
        return find(home, JTable.class, table -> "Recent workouts".equals(table.getName()));
    }

    @Test
    void openingTheDashboardShowsThisMonthsSummary() throws Exception {
        workoutStore.workouts = List.of(
                workout(LocalDate.of(2026, 11, 7), "Lower body A", 100, 5),
                workout(LocalDate.of(2026, 10, 31), "Upper body A", 50, 4));

        onEdt(() -> viewManager.setState(HomeViewModel.VIEW_NAME));

        await(() -> recentTable().getRowCount() == 2);
        onEdt(() -> {
            assertEquals("1", label(home, "Workouts this month").getText());
            assertEquals("Same as last month", label(home, "Workouts this month change").getText());
            assertEquals("500 kg", label(home, "Volume this month").getText());
            assertEquals("Nov 7", recentTable().getValueAt(0, 0));
            assertEquals("Lower body A", recentTable().getValueAt(0, 1));
            assertFalse(label(home, "No workouts").isVisible());
            assertEquals("Signed in as Sam", label(home, "Signed in as").getText());
        });
    }

    @Test
    void noWorkoutsSaysSo() throws Exception {
        onEdt(() -> viewManager.setState(HomeViewModel.VIEW_NAME));

        await(() -> label(home, "No workouts").isVisible());
        onEdt(() -> assertEquals("0", label(home, "Workouts this month").getText()));
    }

    @Test
    void leavingClearsTheSummarySoTheNextAccountNeverSeesIt() throws Exception {
        workoutStore.workouts = List.of(workout(LocalDate.of(2026, 11, 7), "Lower body A", 100, 5));
        onEdt(() -> viewManager.setState(HomeViewModel.VIEW_NAME));
        await(() -> recentTable().getRowCount() == 1);

        onEdt(() -> {
            viewManager.setState("Following");
            assertEquals(0, recentTable().getRowCount());
            assertEquals("", label(home, "Workouts this month").getText());
        });
    }

    @Test
    void storageDownShowsTheError() throws Exception {
        workoutStore.unreachable = true;

        onEdt(() -> viewManager.setState(HomeViewModel.VIEW_NAME));

        await(() -> label(home, "Dashboard error").getText().startsWith("Couldn't load"));
        onEdt(() -> assertTrue(label(home, "Workouts this month").getText().isEmpty()));
    }

    private static class FakeWorkoutStore implements LoadHomeWorkoutHistoryDataAccessInterface {
        volatile List<Workout> workouts = List.of();
        volatile boolean unreachable;

        @Override
        public List<Workout> getWorkouts(UUID ownerId) throws WorkoutStorageUnavailableException {
            if (unreachable) {
                throw new WorkoutStorageUnavailableException("offline", null);
            }

            return workouts;
        }
    }
}
