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

import javax.accessibility.AccessibleContext;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTable;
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
        final ExerciseProgressController controller = new ExerciseProgressController(interactor);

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
            final JTable table = find(view, JTable.class, component -> true);
            assertEquals(55.0, table.getValueAt(0, 1));
            assertFalse(table.isCellEditable(0, 1));
            picker().setSelectedIndex(1);
            assertEquals(80.0, table.getValueAt(0, 1));
            assertEquals(SQUAT.getName(), picker().getSelectedItem().toString());
            assertTrue(chartDescription().endsWith("80.0 kg."));
        });
        assertEquals(List.of(USER.getUserID()), historyReads);
    }

    @Test
    void refreshKeepsTheSelectedExerciseAndShowsItsNewSeries() throws Exception {
        history = ownerId -> List.of(workout(ownerId, BENCH_PRESS, DATE, 55), workout(ownerId, SQUAT, DATE, 80));
        onEdt(this::openProgress);
        await(() -> button(view, "Refresh").isEnabled());
        onEdt(() -> picker().setSelectedIndex(1));

        final Exercise renamedSquat = new Exercise(SQUAT.getExerciseID(), "Zercher Squat", "", SQUAT.getBodyPart(),
                "", List.of(), "", "", List.of());
        history = ownerId -> List.of(workout(ownerId, BENCH_PRESS, DATE, 57.5), workout(ownerId, SQUAT, DATE, 82.5),
                workout(ownerId, renamedSquat, DATE.plusDays(1), 85));
        onEdt(() -> button(view, "Refresh").doClick(0));
        await(() -> chartDescription().startsWith("2 logged dates."));

        onEdt(() -> {
            assertEquals(renamedSquat.getName(), picker().getSelectedItem().toString());
            assertTrue(chartDescription().endsWith("85.0 kg."));
            final JTable table = find(view, JTable.class, component -> true);
            assertEquals(DATE, table.getValueAt(0, 0));
            assertEquals(82.5, table.getValueAt(0, 1));
            assertEquals(DATE.plusDays(1), table.getValueAt(1, 0));
            assertEquals(85.0, table.getValueAt(1, 1));
        });
        assertEquals(List.of(USER.getUserID(), USER.getUserID()), historyReads);
    }

    @Test
    void refreshSelectsTheFirstExerciseWhenTheSelectedOneDisappears() throws Exception {
        history = ownerId -> List.of(workout(ownerId, BENCH_PRESS, DATE, 55), workout(ownerId, SQUAT, DATE, 80));
        onEdt(this::openProgress);
        await(() -> button(view, "Refresh").isEnabled());

        history = ownerId -> List.of(workout(ownerId, BENCH_PRESS, DATE, 60));
        onEdt(() -> {
            picker().setSelectedIndex(1);
            button(view, "Refresh").doClick(0);
        });
        await(() -> chartDescription().endsWith("60.0 kg."));

        onEdt(() -> assertEquals(BENCH_PRESS.getName(), picker().getSelectedItem().toString()));
    }

    @Test
    void emptyHistoryShowsGuidanceAndLeavesRefreshAvailable() throws Exception {
        onEdt(this::openProgress);
        await(() -> status().contains("No exercise progress yet.") && button(view, "Refresh").isEnabled());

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
        await(() -> status().contains("Try again.") && button(view, "Retry").isEnabled());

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
        await(() -> status().contains("Try again.") && button(view, "Retry").isEnabled());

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
            assertEquals(0, find(view, JTable.class, component -> true).getRowCount());
            assertEquals(0, picker().getItemCount());
            assertEquals("", chartDescription());
        });
    }

    @Test
    void lateSuccessFromThePreviousAccountIsDiscarded() throws Exception {
        assertLateRequestIsDiscarded(SECOND_USER, false);
    }

    @Test
    void lateFailureFromThePreviousAccountIsDiscarded() throws Exception {
        assertLateRequestIsDiscarded(SECOND_USER, true);
    }

    @Test
    void lateSuccessFromAnEarlierVisitInTheSameSessionIsDiscarded() throws Exception {
        assertLateRequestIsDiscarded(USER, false);
    }

    private void assertLateRequestIsDiscarded(User nextUser, boolean failFirstRequest) throws Exception {
        final CountDownLatch oldRequestStarted = new CountDownLatch(1);
        final CountDownLatch releaseOldRequest = new CountDownLatch(1);
        final CountDownLatch newRequestStarted = new CountDownLatch(1);
        final CountDownLatch releaseNewRequest = new CountDownLatch(1);
        final List<String> displayedCharts = new CopyOnWriteArrayList<>();
        final List<String> displayedStatuses = new CopyOnWriteArrayList<>();
        history = ownerId -> {
            if (historyReads.size() == 1) {
                oldRequestStarted.countDown();
                waitForRelease(releaseOldRequest);
                if (failFirstRequest) {
                    throw new WorkoutStorageUnavailableException("First account unavailable", null);
                }
                return List.of(workout(ownerId, BENCH_PRESS, DATE, 100));
            }
            newRequestStarted.countDown();
            waitForRelease(releaseNewRequest);
            return List.of(workout(ownerId, SQUAT, DATE, 65));
        };

        try {
            onEdt(() -> {
                find(view, ExerciseProgressChart.class, component -> true).getAccessibleContext()
                        .addPropertyChangeListener(event -> {
                            if (AccessibleContext.ACCESSIBLE_DESCRIPTION_PROPERTY.equals(event.getPropertyName())) {
                                displayedCharts.add((String) event.getNewValue());
                            }
                        });
                label(view, "Exercise progress status").addPropertyChangeListener("text",
                        event -> displayedStatuses.add((String) event.getNewValue()));
                openProgress();
            });
            assertTrue(oldRequestStarted.await(5, TimeUnit.SECONDS));
            onEdt(() -> {
                assertEquals("Loading exercise progress...", status());
                assertFalse(button(view, "Refresh").isEnabled());
                if (nextUser == USER) {
                    navigation.setState(HOME);
                } else {
                    signOut();
                    signIn(nextUser);
                }
                openProgress();
                assertEquals(0, picker().getItemCount());
                assertEquals("", chartDescription());
            });
            releaseOldRequest.countDown();
            assertTrue(newRequestStarted.await(5, TimeUnit.SECONDS));
            onEdt(() -> {
                assertEquals("Loading exercise progress...", status());
                assertEquals("", chartDescription());
            });
        } finally {
            releaseOldRequest.countDown();
            releaseNewRequest.countDown();
        }

        await(() -> chartDescription().endsWith("65.0 kg."));
        onEdt(() -> {
            assertEquals(1, picker().getItemCount());
            assertEquals(SQUAT.getName(), picker().getSelectedItem().toString());
            assertEquals(" ", status());
        });
        assertTrue(displayedCharts.stream().noneMatch(description -> description.endsWith("100.0 kg.")));
        assertTrue(displayedStatuses.stream().noneMatch(message -> message.contains("Try again.")));
        assertEquals(List.of(USER.getUserID(), nextUser.getUserID()), historyReads);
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
        session.start(new AuthSession(user.getUserID(), "test-token", "refresh-token"), user);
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
