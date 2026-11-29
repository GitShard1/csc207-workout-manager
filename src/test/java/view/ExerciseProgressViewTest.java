package view;

import data_access.InMemorySessionStore;
import entity.Exercise;
import entity.ExerciseSet;
import entity.User;
import entity.Workout;
import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.exercise_progress.ExerciseProgressController;
import interface_adapter.exercise_progress.ExerciseProgressPresenter;
import interface_adapter.exercise_progress.ExerciseProgressViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.account.AuthSession;
import use_case.view_exercise_progress.ExerciseProgressHistoryDataAccessInterface;
import use_case.view_exercise_progress.ViewExerciseProgressInteractor;
import use_case.workout_common.WorkoutStorageUnavailableException;

import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static use_case.workout_common.WorkoutFixtures.BENCH_PRESS;
import static use_case.workout_common.WorkoutFixtures.SQUAT;
import static use_case.workout_common.WorkoutFixtures.USER;
import static use_case.workout_common.WorkoutFixtures.logged;
import static view.SwingTestSupport.await;
import static view.SwingTestSupport.button;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.label;
import static view.SwingTestSupport.onEdt;

class ExerciseProgressViewTest {
    private static final String LOGIN = "Log In";
    private static final String HOME = "Home";
    private static final LocalDate DATE = LocalDate.of(2026, 11, 1);
    private static final User SECOND_USER = new User(UUID.randomUUID(), "second_user", "Second User");
    private final InMemorySessionStore session = new InMemorySessionStore();
    private final ViewManagerModel navigation = new ViewManagerModel(LOGIN);
    private final List<UUID> historyReads = new CopyOnWriteArrayList<>();
    private final List<Long> finishedRequests = new CopyOnWriteArrayList<>();
    private volatile ExerciseProgressHistoryDataAccessInterface history = ownerId -> List.of();
    private ViewManager cards;
    private ExerciseProgressView view;

    @BeforeEach
    void assembleTheSignedInCards() throws Exception {
        final ExerciseProgressViewModel model = new ExerciseProgressViewModel();
        final PageResponses responses = new PageResponses(session::generation, session::runForGeneration);
        final ViewExerciseProgressInteractor interactor = new ViewExerciseProgressInteractor(session, ownerId -> {
            assertFalse(SwingUtilities.isEventDispatchThread(), "Loading saved workouts must not block the EDT");
            historyReads.add(ownerId);
            return history.getWorkouts(ownerId);
        }, new ExerciseProgressPresenter(model, responses::publish));
        final ExerciseProgressController controller = new ExerciseProgressController(input -> {
            try {
                interactor.execute(input);
            } finally {
                finishedRequests.add(input.requestId());
            }
        });

        onEdt(() -> {
            cards = new ViewManager(navigation);
            cards.addView(LOGIN, new JPanel());
            cards.addSignedInView(HOME, "Dashboard", new JPanel());
            view = new ExerciseProgressView(model, controller, navigation, responses);
            cards.addSignedInView(model.getViewName(), ExerciseProgressViewModel.TITLE, view);
            signIn(USER);
        });
    }

    @Test
    void opensFromTheSidebarAndChangesExerciseWithoutAnotherRead() throws Exception {
        history = ownerId -> List.of(workout(ownerId, SQUAT, DATE, 80), workout(ownerId, BENCH_PRESS, DATE, 55));
        onEdt(this::openProgress);
        await(() -> picker().getItemCount() == 2);

        onEdt(() -> {
            assertEquals(BENCH_PRESS.getName(), picker().getSelectedItem().toString());
            assertTrue(chartDescription().endsWith("55.0 kg."));
            picker().setSelectedIndex(1);
            assertEquals(SQUAT.getName(), picker().getSelectedItem().toString());
            assertTrue(chartDescription().endsWith("80.0 kg."));
        });
        assertEquals(List.of(USER.getUserID()), historyReads);
    }

    @Test
    void refreshReplacesThePreviousSeries() throws Exception {
        history = ownerId -> List.of(workout(ownerId, BENCH_PRESS, DATE, 55));
        onEdt(this::openProgress);
        await(() -> chartDescription().endsWith("55.0 kg."));

        history = ownerId -> List.of(workout(ownerId, BENCH_PRESS, DATE, 57.5),
                workout(ownerId, BENCH_PRESS, DATE.plusDays(1), 60));
        onEdt(() -> button(view, "Refresh").doClick(0));
        await(() -> chartDescription().startsWith("2 logged dates."));

        onEdt(() -> assertTrue(chartDescription().endsWith("60.0 kg.")));
        assertEquals(List.of(USER.getUserID(), USER.getUserID()), historyReads);
    }

    @Test
    void emptyHistoryShowsGuidanceAndLeavesRefreshAvailable() throws Exception {
        onEdt(this::openProgress);
        await(() -> status().contains("No exercise progress yet."));

        onEdt(() -> {
            assertFalse(picker().isEnabled());
            assertEquals("", chartDescription());
            assertTrue(button(view, "Refresh").isEnabled());
        });
    }

    @Test
    void retryWorksAfterStorageFailure() throws Exception {
        history = ownerId -> {
            throw new WorkoutStorageUnavailableException("Offline", null);
        };
        onEdt(this::openProgress);
        await(() -> status().contains("Try again."));

        history = ownerId -> List.of(workout(ownerId, BENCH_PRESS, DATE, 0));
        onEdt(() -> {
            assertEquals("", chartDescription());
            button(view, "Retry").doClick(0);
        });
        await(() -> picker().getItemCount() == 1);
        onEdt(() -> assertTrue(chartDescription().endsWith("0.0 kg.")));
    }

    @Test
    void retryWorksAfterAnUnexpectedWorkerFailure() throws Exception {
        history = ownerId -> {
            throw new IllegalStateException("Test worker failure");
        };
        onEdt(this::openProgress);
        await(() -> status().contains("Try again."));

        history = ownerId -> List.of(workout(ownerId, BENCH_PRESS, DATE, 50));
        onEdt(() -> button(view, "Retry").doClick(0));
        await(() -> chartDescription().endsWith("50.0 kg."));
    }

    @Test
    void leavingClearsPreviouslyRenderedAccountData() throws Exception {
        history = ownerId -> List.of(workout(ownerId, BENCH_PRESS, DATE, 55));
        onEdt(this::openProgress);
        await(() -> picker().getItemCount() == 1);

        onEdt(() -> {
            signOut();
            assertEquals(0, picker().getItemCount());
            assertEquals("", chartDescription());
        });
    }

    @Test
    void lateSuccessFromThePreviousAccountCannotReplaceTheNewChart() throws Exception {
        assertLateRequestIsDiscarded(false);
    }

    @Test
    void lateFailureFromThePreviousAccountCannotReplaceTheNewChart() throws Exception {
        assertLateRequestIsDiscarded(true);
    }

    private void assertLateRequestIsDiscarded(boolean failFirstRequest) throws Exception {
        final CountDownLatch oldRequestStarted = new CountDownLatch(1);
        final CountDownLatch releaseOldRequest = new CountDownLatch(1);
        history = ownerId -> {
            if (ownerId.equals(USER.getUserID())) {
                oldRequestStarted.countDown();
                waitForRelease(releaseOldRequest);
                if (failFirstRequest) {
                    throw new WorkoutStorageUnavailableException("First account unavailable", null);
                }
                return List.of(workout(ownerId, BENCH_PRESS, DATE, 100));
            }
            return List.of(workout(ownerId, SQUAT, DATE, 65));
        };

        try {
            onEdt(this::openProgress);
            assertTrue(oldRequestStarted.await(5, TimeUnit.SECONDS));
            onEdt(() -> {
                assertEquals("Loading exercise progress...", status());
                assertFalse(button(view, "Refresh").isEnabled());
                signOut();
                signIn(SECOND_USER);
                openProgress();
            });
            await(() -> chartDescription().endsWith("65.0 kg."));
        } finally {
            releaseOldRequest.countDown();
        }

        await(() -> finishedRequests.size() == 2);
        onEdt(() -> {
            assertEquals(1, picker().getItemCount());
            assertEquals(SQUAT.getName(), picker().getSelectedItem().toString());
            assertTrue(chartDescription().endsWith("65.0 kg."));
            assertEquals(" ", status());
        });
        assertEquals(List.of(USER.getUserID(), SECOND_USER.getUserID()), historyReads);
    }

    private static void waitForRelease(CountDownLatch release) {
        try {
            assertTrue(release.await(5, TimeUnit.SECONDS));
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
            throw new AssertionError(failure);
        }
    }

    private void signIn(User user) {
        session.start(new AuthSession(user.getUserID(), "test-token"), user);
        navigation.setState(HOME);
    }

    private void signOut() {
        session.endCurrentSession();
        navigation.setState(LOGIN);
    }

    private void openProgress() {
        find(cards, JToggleButton.class, tab -> ExerciseProgressViewModel.TITLE.equals(tab.getText())).doClick(0);
    }

    private JComboBox<?> picker() {
        return find(view, JComboBox.class, component -> true);
    }

    private String status() {
        return label(view, "Exercise progress status").getText();
    }

    private String chartDescription() {
        return find(view, ExerciseProgressChart.class, component -> true)
                .getAccessibleContext().getAccessibleDescription();
    }

    private static Workout workout(UUID ownerId, Exercise exercise, LocalDate date, double weight) {
        return new Workout(UUID.randomUUID(), ownerId, UUID.randomUUID(), "Test plan",
                date, List.of(logged(exercise, new ExerciseSet(weight, 5))));
    }
}
