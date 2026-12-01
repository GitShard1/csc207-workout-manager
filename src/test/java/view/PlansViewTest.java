package view;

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
import interface_adapter.plan_editor.DeletePlanController;
import interface_adapter.plan_editor.OpenPlanController;
import interface_adapter.plan_editor.PlanEditorViewModel;
import interface_adapter.plan_sharing.PlanSharingController;
import interface_adapter.plan_sharing.PlanSharingViewModel;
import interface_adapter.plans.ListPlansController;
import interface_adapter.plans.ListPlansPresenter;
import interface_adapter.plans.PlansViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.list_plans.ListPlansInteractor;
import use_case.list_plans.ListPlansOutputBoundary;
import use_case.list_plans.ListPlansOutputData;
import use_case.list_plans.ListPlansUserDataAccessInterface;
import use_case.plan_common.PlanStorageUnavailableException;

import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.await;
import static view.SwingTestSupport.button;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.onEdt;

/** Drives the Workout Plans page with the real List Plans interactor and an in-memory plan store. */
class PlansViewTest {
    private static final User SAM = new User(UUID.randomUUID(), "sam_1", "Sam");
    private static final User CASEY = new User(UUID.randomUUID(), "casey_1", "Casey");
    private static final Exercise PULL_UP = new Exercise("0652", "Pull-up", null, BodyPart.BACK, "Lats",
            List.of(), "Body weight", null, List.of());

    private final AtomicReference<User> currentUser = new AtomicReference<>(SAM);
    private final ViewManagerModel viewManager = new ViewManagerModel("Home");
    private final FakePlanStore planStore = new FakePlanStore();

    // How many loads have reached the presenter, so a test can wait for a late one too
    private final AtomicInteger loadsPresented = new AtomicInteger();

    private ViewManager views;
    private PlansView plansView;

    @BeforeEach
    void buildViews() throws Exception {
        planStore.plans.put(SAM.getUserID(), List.of(plan("Sam's plan", SAM)));
        planStore.plans.put(CASEY.getUserID(), List.of(plan("Casey's plan", CASEY)));

        onEdt(() -> {
            final PlansViewModel plansViewModel = new PlansViewModel();
            final ListPlansPresenter presenter = new ListPlansPresenter(plansViewModel);
            final ListPlansOutputBoundary countingPresenter = new ListPlansOutputBoundary() {
                @Override
                public void prepareSuccessView(ListPlansOutputData outputData) {
                    presenter.prepareSuccessView(outputData);
                    loadsPresented.incrementAndGet();
                }

                @Override
                public void prepareFailView(String errorMessage) {
                    presenter.prepareFailView(errorMessage);
                    loadsPresented.incrementAndGet();
                }
            };
            final ListPlansController listPlans = new ListPlansController(new ListPlansInteractor(
                    planStore, () -> Optional.ofNullable(currentUser.get()), countingPresenter));

            // Only listing is tested here, so every other action does nothing
            final PageResponses responses = new PageResponses(() -> 0L, (generation, request) -> request.run());
            plansView = new PlansView(plansViewModel, listPlans, new OpenPlanController(input -> { }),
                    new DeletePlanController(input -> { }), new StartWorkoutController(input -> { }),
                    new PlanEditorViewModel(), viewManager,
                    new PlanSharingController(new NoPlanSharing()), new PlanSharingViewModel(), responses,
                    new BuildAiPlanController(input -> { }), new BuildAiPlanViewModel());

            views = new ViewManager(viewManager);
            views.addView("Log In", new JPanel());
            views.addSignedInView("Home", "Dashboard", new JPanel());
            views.addSignedInView(PlansViewModel.VIEW_NAME, PlansViewModel.TITLE, plansView);
        });
    }

    @Test
    void opensWithTheSignedInUsersPlans() throws Exception {
        onEdt(() -> sidebarButton("Workout Plans").doClick(0));

        await(() -> button(plansView, "New plan").isEnabled() && planList().getModel().getSize() == 1);
        onEdt(() -> assertTrue(planList().getModel().getElementAt(0).toString().contains("Sam's plan")));
    }

    @Test
    void leavingClearsThePlansSoTheNextAccountNeverSeesThem() throws Exception {
        onEdt(() -> sidebarButton("Workout Plans").doClick(0));
        await(() -> planList().getModel().getSize() == 1);

        onEdt(() -> {
            sidebarButton("Dashboard").doClick(0);
            assertEquals(0, planList().getModel().getSize());
        });
    }

    @Test
    void aLateLoadFromThePreviousAccountIsDroppedAndTheNewAccountLoadsItsOwn() throws Exception {
        final CountDownLatch releaseSamsLoad = new CountDownLatch(1);
        planStore.releaseList = releaseSamsLoad;

        // Sam opens Workout Plans, but the load gets stuck on the network
        onEdt(() -> sidebarButton("Workout Plans").doClick(0));
        assertTrue(planStore.listStarted.await(5, TimeUnit.SECONDS));

        // Casey takes over and opens Workout Plans while Sam's load is still stuck
        onEdt(() -> {
            sidebarButton("Dashboard").doClick(0);
            currentUser.set(CASEY);
            planStore.releaseList = null;
            sidebarButton("Workout Plans").doClick(0);
        });

        // Sam's load comes back last: after Casey's, if Casey's was allowed to start at all
        planStore.caseyServed.await(500, TimeUnit.MILLISECONDS);
        releaseSamsLoad.countDown();

        // Wait for both loads (Sam's late one too) to finish
        await(() -> loadsPresented.get() == 2 && button(plansView, "New plan").isEnabled());

        // Sam's late result is thrown away, and only Casey's own plans are shown
        onEdt(() -> {
            assertEquals(1, planList().getModel().getSize());
            assertTrue(planList().getModel().getElementAt(0).toString().contains("Casey's plan"));
        });
    }

    private static WorkoutPlan plan(String name, User owner) {
        return new WorkoutPlan(UUID.randomUUID(), name, owner.getUserID(),
                List.of(new PlannedExercise(PULL_UP, 3, 8, null)), false, false, null);
    }

    private JToggleButton sidebarButton(String label) {
        return find(views, JToggleButton.class, button -> label.equals(button.getText()));
    }

    private JList<?> planList() {
        return find(plansView, JList.class, list -> true);
    }

    private static final class FakePlanStore implements ListPlansUserDataAccessInterface {
        private final Map<UUID, List<WorkoutPlan>> plans = new ConcurrentHashMap<>();
        private final CountDownLatch listStarted = new CountDownLatch(1);
        private final CountDownLatch caseyServed = new CountDownLatch(1);
        private volatile CountDownLatch releaseList;

        @Override
        public List<WorkoutPlan> getPlansFor(UUID ownerId) throws PlanStorageUnavailableException {
            final CountDownLatch release = releaseList;
            if (release != null) {
                listStarted.countDown();
                try {
                    assertTrue(release.await(5, TimeUnit.SECONDS), "The test should release the list");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new PlanStorageUnavailableException("interrupted", exception);
                }
            }

            if (CASEY.getUserID().equals(ownerId)) {
                caseyServed.countDown();
            }
            return plans.getOrDefault(ownerId, List.of());
        }
    }
}
