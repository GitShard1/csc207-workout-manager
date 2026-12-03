package view;

import data_access.InMemorySessionStore;
import entity.BodyPart;
import entity.Exercise;
import entity.PlannedExercise;
import entity.User;
import entity.WorkoutPlan;
import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.build_ai_plan.BuildAiPlanController;
import interface_adapter.build_ai_plan.BuildAiPlanViewModel;
import interface_adapter.log_workout.StartWorkoutController;
import interface_adapter.plan_editor.CreatePlanController;
import interface_adapter.plan_editor.DeletePlanController;
import interface_adapter.plan_editor.EditPlanController;
import interface_adapter.plan_editor.OpenPlanController;
import interface_adapter.plan_editor.OpenPlanPresenter;
import interface_adapter.plan_editor.PlanEditorViewModel;
import interface_adapter.plan_sharing.PlanSharingController;
import interface_adapter.plan_sharing.PlanSharingPresenter;
import interface_adapter.plan_sharing.PlanSharingState;
import interface_adapter.plan_sharing.PlanSharingViewModel;
import interface_adapter.plans.ListPlansController;
import interface_adapter.plans.ListPlansPresenter;
import interface_adapter.plans.PlansOpenPlanPresenter;
import interface_adapter.plans.PlansViewModel;
import interface_adapter.search_exercises.SearchExercisesController;
import interface_adapter.search_exercises.SearchExercisesViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.account.AuthSession;
import use_case.list_plans.ListPlansInteractor;
import use_case.open_plan.OpenPlanOutputData;
import use_case.plan_common.PlanStorageUnavailableException;
import use_case.plan_sharing.PlanSharingException;
import use_case.plan_sharing.PlanSharingGateway;
import use_case.plan_sharing.PlanSharingInteractor;
import use_case.start_workout.StartWorkoutInputData;

import javax.swing.JButton;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.await;
import static view.SwingTestSupport.button;
import static view.SwingTestSupport.field;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.label;
import static view.SwingTestSupport.onEdt;

class WorkoutPlansViewTest {
    private static final User OWNER = new User(UUID.randomUUID(), "sam_1", "Sam");
    private static final User RECIPIENT = new User(UUID.randomUUID(), "casey_1", "Casey");
    private static final UUID OTHER = UUID.randomUUID();
    private static final UUID SOURCE = UUID.randomUUID();
    private static final String CODE = "238b5b84-fded-4fda-9c3b-20a8a4454fef";
    private static final String REVISION = "a".repeat(64);
    private static final Exercise PUSH_UP = new Exercise("push", "Push-up", null, BodyPart.CHEST, null,
            List.of(), null, null, List.of());

    private final InMemorySessionStore sessions = new InMemorySessionStore();
    private final ViewManagerModel navigation = new ViewManagerModel("log in");
    private final PlanEditorViewModel editorModel = new PlanEditorViewModel();
    private final FakeSharing gateway = new FakeSharing();
    private final List<StartWorkoutInputData> started = new CopyOnWriteArrayList<>();
    private final CountDownLatch openStarted = new CountDownLatch(1);
    private final CountDownLatch releaseOpen = new CountDownLatch(1);
    private boolean pauseOpen;
    private ViewManager views;
    private PlansView page;
    private PlanSharingViewModel sharingModel;
    private JPanel dialogContent;
    private PlanEditorView editor;

    @BeforeEach
    void buildViews() throws Exception {
        signIn(OWNER);
        onEdt(() -> {
            final PageResponses responses = new PageResponses(sessions::generation, sessions::runForGeneration);
            final PlansViewModel plansModel = new PlansViewModel();
            sharingModel = new PlanSharingViewModel();
            final ListPlansController list = new ListPlansController(new ListPlansInteractor(gateway::plans,
                    sessions, new ListPlansPresenter(plansModel, responses::publish)));
            final var openPresenter = new PlansOpenPlanPresenter(new OpenPlanPresenter(editorModel, navigation),
                    plansModel, responses::publish);
            final OpenPlanController open = new OpenPlanController(input -> {
                if (pauseOpen) {
                    openStarted.countDown();
                    waitForRelease(releaseOpen);
                }
                openPresenter.prepareSuccessView(new OpenPlanOutputData(input.planId(), "Push Day", List.of(
                        new OpenPlanOutputData.ExerciseEntry("push", "Push-up", 3, 12, null))));
            });
            final PlanSharingController controller = new PlanSharingController(new PlanSharingInteractor(
                    gateway, sessions, new PlanSharingPresenter(sharingModel, responses)));
            page = new PlansView(plansModel, list, open, new DeletePlanController(input -> { }),
                    new StartWorkoutController(started::add),
                    editorModel, navigation, controller, sharingModel, responses,
                    new BuildAiPlanController(input -> { }), new BuildAiPlanViewModel()) {
                @Override
                void showRedemption(JPanel content) {
                    dialogContent = content;
                }

                @Override
                void closeRedemption() {
                    super.closeRedemption();
                    dialogContent = null;
                }
            };
            editor = new PlanEditorView(editorModel, new CreatePlanController(input -> { }),
                    new EditPlanController(input -> { }), navigation, responses,
                    new SearchExercisesViewModel(), new SearchExercisesController(input -> { }));
            views = new ViewManager(navigation);
            views.addView("log in", new JPanel());
            views.addSignedInView("home", "Dashboard", new JPanel());
            views.addSignedInView(PlansViewModel.VIEW_NAME, PlansViewModel.TITLE, page);
            views.addSignedInDetailView(PlanEditorViewModel.VIEW_NAME, PlansViewModel.VIEW_NAME, editor);
        });
    }

    @Test
    void ownerSharesAndRecipientCopiesThroughTheExistingPlansPage() throws Exception {
        openPlans();
        onEdt(() -> {
            assertTrue(list().getModel().getElementAt(0).toString().contains("1 exercise"));
            assertFalse(action("Share plan").isEnabled());
            list().setSelectedIndex(0);
            action("Share plan").doClick(0);
        });
        await(() -> status().equals("Share code generated."));
        onEdt(() -> {
            assertEquals(CODE, field(page, "Your share code").getText());
            assertTrue(label(page, "Share code expiration").getText().startsWith("Expires "));
        });

        switchToRecipient();
        onEdt(() -> {
            assertEquals("", field(page, "Your share code").getText());
            assertEquals(0, list().getModel().getSize());
            assertTrue(action("Add from code...").isEnabled());
        });
        preview();
        onEdt(() -> {
            assertEquals("Push Day", label(dialogContent, "Shared plan name").getText());
            final JTable exercises = find(dialogContent, JTable.class, table -> true);
            assertEquals(2, exercises.getRowCount());
            assertEquals("Push-up", exercises.getValueAt(0, 0));
            assertEquals(17.5, exercises.getValueAt(1, 3));
            assertFalse(exercises.isCellEditable(0, 0));
            action("Save copy").doClick(0);
        });
        await(() -> list().getModel().getSize() == 1 && action("Edit plan").isEnabled());
        onEdt(() -> {
            assertNull(dialogContent);
            assertEquals("Saved Push Day (copy).", status());
            assertTrue(list().getSelectedValue().toString().contains("Push Day (copy)"));
            action("Edit plan").doClick(0);
        });
        await(() -> editor.isVisible());
        onEdt(() -> {
            assertTrue(sidebar(PlansViewModel.TITLE).isSelected());
            assertEquals(gateway.requests.getFirst(), gateway.copies.keySet().iterator().next());
            button(editor, "Back to Workout Plans").doClick(0);
            assertTrue(page.isVisible());
        });
    }

    @Test
    void selectionChangesDuringLookupIgnoreThePreviousPlansResult() throws Exception {
        checkLateStatus(false);
    }

    @Test
    void signingOutDuringLookupDiscardsThePreviousAccountsStatus() throws Exception {
        checkLateStatus(true);
    }

    private void checkLateStatus(boolean changeAccount) throws Exception {
        final CountDownLatch stalePublication = new CountDownLatch(1);
        sharingModel.addPropertyChangeListener(event -> {
            if (event.getNewValue() instanceof PlanSharingState.Status result
                    && result.expiresAt() != null) {
                stalePublication.countDown();
            }
        });
        gateway.pauseLookup = true;
        gateway.sourceExpiry = Instant.now().plusSeconds(3600);
        openPlans();
        onEdt(() -> list().setSelectedIndex(0));
        try {
            assertTrue(gateway.lookupStarted.await(5, TimeUnit.SECONDS));
            if (changeAccount) {
                switchToRecipient();
            } else {
                onEdt(() -> list().setSelectedIndex(1));
                await(() -> label(page, "Share code expiration").getText().equals("No active code"));
            }
        } finally {
            gateway.releaseLookup.countDown();
        }
        assertTrue(gateway.lookupReturned.await(5, TimeUnit.SECONDS));
        assertFalse(stalePublication.await(250, TimeUnit.MILLISECONDS));
        onEdt(() -> assertFalse(action("Revoke code").isEnabled()));
    }

    @Test
    void retriesStatusAndCanRevokeAnExternalCodeUntilItExpires() throws Exception {
        gateway.failLookup = true;
        openPlans();
        onEdt(() -> list().setSelectedIndex(0));
        await(() -> action("Retry status").isVisible());
        onEdt(() -> {
            assertFalse(action("Revoke code").isEnabled());
            gateway.failLookup = false;
            gateway.sourceExpiry = Instant.now().plusMillis(900);
            action("Retry status").doClick(0);
        });
        await(() -> action("Revoke code").isEnabled());
        onEdt(() -> assertFalse(action("Copy code").isEnabled()));
        await(() -> label(page, "Share code expiration").getText().equals("No active code"));
        onEdt(() -> assertFalse(action("Revoke code").isEnabled()));
    }

    @Test
    void startWorkoutNeedsAPlanPickedAndStartsThatPlan() throws Exception {
        openPlans();
        onEdt(() -> {
            assertFalse(action("Start workout").isEnabled());
            list().setSelectedIndex(0);
            action("Start workout").doClick(0);
        });
        await(() -> !started.isEmpty() && action("Start workout").isEnabled());
        onEdt(() -> {
            assertEquals(1, started.size());
            assertEquals(SOURCE, started.getFirst().planId());
        });
    }

    @Test
    void ownerRevokesACodeAndChangingInputClearsThePreview() throws Exception {
        openPlans();
        onEdt(() -> {
            list().setSelectedIndex(0);
            action("Share plan").doClick(0);
        });
        await(() -> action("Copy code").isEnabled());
        onEdt(() -> action("Revoke code").doClick(0));
        await(() -> status().equals("Share code revoked."));
        onEdt(() -> assertEquals("", field(page, "Your share code").getText()));

        switchToRecipient();
        preview();
        onEdt(() -> {
            field(dialogContent, "Share code").setText("different");
            assertFalse(action("Save copy").isEnabled());
            assertTrue(label(dialogContent, "Shared plan name").getText().isBlank());
        });
    }

    @Test
    void repreviewAfterALostSaveResponseReusesThePendingCopy() throws Exception {
        switchToRecipient();
        preview();
        gateway.loseResponse = true;
        onEdt(() -> action("Save copy").doClick(0));
        await(() -> status().contains("Please try again.") && action("Preview plan").isEnabled());
        onEdt(() -> action("Cancel").doClick(0));
        preview();
        onEdt(() -> action("Save copy").doClick(0));
        await(() -> action("New plan").isEnabled() && list().getModel().getSize() == 1);
        onEdt(() -> {
            assertEquals(2, gateway.requests.size());
            assertEquals(gateway.requests.getFirst(), gateway.requests.getLast());
            assertEquals(1, gateway.copies.size());
        });
    }

    @Test
    void signingInAgainStartsANewCopyEvenForTheSameRecipientAndCode() throws Exception {
        switchToRecipient();
        preview();
        gateway.loseResponse = true;
        onEdt(() -> action("Save copy").doClick(0));
        await(() -> status().contains("Please try again.") && action("Save copy").isEnabled());

        switchToRecipient();
        preview();
        onEdt(() -> action("Save copy").doClick(0));
        await(() -> status().startsWith("Saved ") && action("New plan").isEnabled());
        onEdt(() -> {
            assertEquals(2, gateway.requests.size());
            assertNotEquals(gateway.requests.getFirst(), gateway.requests.getLast());
            assertEquals(2, list().getModel().getSize());
        });
    }

    @Test
    void aFailedListRefreshKeepsTheSaveConfirmationAndCanBeRetried() throws Exception {
        switchToRecipient();
        preview();
        gateway.failListAfterCopy = true;
        onEdt(() -> action("Save copy").doClick(0));
        await(() -> action("New plan").isEnabled() && status().startsWith("Saved "));
        onEdt(() -> {
            assertEquals(0, list().getModel().getSize());
            assertNull(dialogContent);
            assertTrue(action("Retry").isVisible());
            assertTrue(label(page, "Plans error").getText().contains("Couldn't reach your plans"));
        });
        gateway.failListAfterCopy = false;
        onEdt(() -> action("Retry").doClick(0));
        await(() -> list().getModel().getSize() == 1);
        onEdt(() -> {
            assertTrue(list().getSelectedValue().toString().contains("Push Day (copy)"));
            assertFalse(action("Retry").isVisible());
        });
        assertEquals(1, gateway.requests.size());
    }

    @Test
    void leavingWhileOpeningAPlanDoesNotOpenThePreviousAccountsEditor() throws Exception {
        pauseOpen = true;
        openPlans();
        try {
            onEdt(() -> {
                list().setSelectedIndex(0);
                action("Edit plan").doClick(0);
            });
            assertTrue(openStarted.await(5, TimeUnit.SECONDS));
            onEdt(() -> {
                navigation.setState("log in");
                sessions.endCurrentSession();
                signIn(RECIPIENT);
                navigation.setState("home");
                sidebar(PlansViewModel.TITLE).doClick(0);
            });
        } finally {
            releaseOpen.countDown();
        }
        await(() -> action("New plan").isEnabled());
        onEdt(() -> {
            assertEquals(PlansViewModel.VIEW_NAME, navigation.getState());
            assertEquals(0, list().getModel().getSize());
            assertTrue(editorModel.getState().isNewPlan());
        });
    }

    private void signIn(User user) {
        sessions.start(new AuthSession(user.getUserID(), user.getUsername() + ".token", "refresh-token"), user);
    }

    private void switchToRecipient() throws Exception {
        onEdt(() -> {
            navigation.setState("log in");
            sessions.endCurrentSession();
            signIn(RECIPIENT);
        });
        openPlans();
    }

    private void openPlans() throws Exception {
        onEdt(() -> {
            navigation.setState("home");
            sidebar(PlansViewModel.TITLE).doClick(0);
        });
        await(() -> action("New plan").isEnabled());
    }

    private void preview() throws Exception {
        onEdt(() -> {
            action("Add from code...").doClick(0);
            field(dialogContent, "Share code").setText(CODE);
            action("Preview plan").doClick(0);
        });
        await(() -> action("Save copy").isEnabled());
    }

    private static void waitForRelease(CountDownLatch release) {
        try {
            assertTrue(release.await(5, TimeUnit.SECONDS));
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
            throw new AssertionError(failure);
        }
    }

    private JList<?> list() {
        return find(page, JList.class, item -> true);
    }

    private JButton action(String name) {
        return switch (name) {
            case "Preview plan", "Save copy", "Cancel" -> button(dialogContent, name);
            default -> button(page, name);
        };
    }

    private JToggleButton sidebar(String title) {
        return find(views, JToggleButton.class, button -> title.equals(button.getText()));
    }

    private String status() {
        if (dialogContent != null) {
            return label(dialogContent, "Redemption status").getText();
        }
        final String saved = label(page, "Saved plan confirmation").getText();
        return saved.isEmpty() ? label(page, "Workout plans status").getText() : saved;
    }

    private static WorkoutPlan plan(UUID id, UUID owner, String name) {
        return new WorkoutPlan(id, name, owner, List.of(new PlannedExercise(PUSH_UP, 3, 12, null)),
                false, false, null);
    }

    private static final class FakeSharing implements PlanSharingGateway {
        private final List<UUID> requests = new ArrayList<>();
        private final Map<UUID, WorkoutPlan> copies = new HashMap<>();
        private final CountDownLatch lookupStarted = new CountDownLatch(1);
        private final CountDownLatch releaseLookup = new CountDownLatch(1);
        private final CountDownLatch lookupReturned = new CountDownLatch(1);
        private volatile boolean pauseLookup;
        private volatile boolean failLookup;
        private volatile Instant sourceExpiry;
        private volatile boolean loseResponse;
        private volatile boolean failListAfterCopy;

        List<WorkoutPlan> plans(UUID viewer) throws PlanStorageUnavailableException {
            assertFalse(SwingUtilities.isEventDispatchThread());
            if (OWNER.getUserID().equals(viewer)) {
                return List.of(plan(SOURCE, viewer, "Push Day"), plan(OTHER, viewer, "Recovery"));
            }
            assertEquals(RECIPIENT.getUserID(), viewer);
            if (!copies.isEmpty() && failListAfterCopy) {
                throw new PlanStorageUnavailableException("offline", null);
            }
            return List.copyOf(copies.values());
        }

        @Override
        public ShareStatus status(UUID viewer, UUID planId) throws PlanSharingException {
            assertFalse(SwingUtilities.isEventDispatchThread());
            if (SOURCE.equals(planId)) {
                assertEquals(OWNER.getUserID(), viewer);
                if (pauseLookup) {
                    lookupStarted.countDown();
                    waitForRelease(releaseLookup);
                    lookupReturned.countDown();
                }
                if (failLookup) {
                    throw new PlanSharingException(PlanSharingException.Reason.REQUEST_FAILED);
                }
                return new ShareStatus(sourceExpiry);
            }
            return new ShareStatus(null);
        }

        @Override
        public GeneratedCode generate(UUID viewer, UUID planId) {
            assertEquals(OWNER.getUserID(), viewer);
            assertEquals(SOURCE, planId);
            return new GeneratedCode(CODE, Instant.now().plusSeconds(3600));
        }

        @Override
        public void revoke(UUID viewer, UUID planId) {
            assertEquals(OWNER.getUserID(), viewer);
            assertEquals(SOURCE, planId);
        }

        @Override
        public Preview preview(UUID viewer, String code) {
            assertEquals(RECIPIENT.getUserID(), viewer);
            assertEquals(CODE, code);
            return new Preview("Push Day", List.of(new ExerciseTarget("Push-up", 3, 12, null),
                    new ExerciseTarget("Chest press", 2, 8, 17.5)), REVISION);
        }

        @Override
        public CopyResult copy(UUID viewer, String code, String revision, UUID requestId)
                throws PlanSharingException {
            assertEquals(RECIPIENT.getUserID(), viewer);
            assertEquals(CODE, code);
            assertEquals(REVISION, revision);
            requests.add(requestId);
            final WorkoutPlan copy = copies.computeIfAbsent(requestId,
                    ignored -> plan(UUID.randomUUID(), viewer, "Push Day (copy)"));
            if (loseResponse) {
                loseResponse = false;
                throw new PlanSharingException(PlanSharingException.Reason.REQUEST_FAILED);
            }
            return new CopyResult(copy.getWorkoutPlanID(), copy.getName());
        }
    }
}
