package view;

import data_access.CuratedExerciseLibrary;
import data_access.InMemorySessionStore;
import entity.Exercise;
import entity.User;
import interface_adapter.PageResponses;
import interface_adapter.ViewManagerModel;
import interface_adapter.build_ai_plan.BuildAiPlanController;
import interface_adapter.build_ai_plan.BuildAiPlanPresenter;
import interface_adapter.build_ai_plan.BuildAiPlanViewModel;
import interface_adapter.log_workout.StartWorkoutController;
import interface_adapter.plan_editor.CreatePlanController;
import interface_adapter.plan_editor.DeletePlanController;
import interface_adapter.plan_editor.EditPlanController;
import interface_adapter.plan_editor.OpenPlanController;
import interface_adapter.plan_editor.PlanEditorViewModel;
import interface_adapter.plan_sharing.PlanSharingController;
import interface_adapter.plan_sharing.PlanSharingViewModel;
import interface_adapter.plans.ListPlansController;
import interface_adapter.plans.ListPlansPresenter;
import interface_adapter.plans.PlansViewModel;
import interface_adapter.search_exercises.SearchExercisesController;
import interface_adapter.search_exercises.SearchExercisesViewModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.account.AuthSession;
import use_case.build_ai_plan.BuildAiPlanInteractor;
import use_case.build_ai_plan.GeneratedPlan;
import use_case.build_ai_plan.PlanGenerationException;
import use_case.build_ai_plan.PlanGeneratorDataAccessInterface;
import use_case.create_plan.CreatePlanInputData;
import use_case.list_plans.ListPlansInteractor;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JToggleButton;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static view.SwingTestSupport.await;
import static view.SwingTestSupport.button;
import static view.SwingTestSupport.field;
import static view.SwingTestSupport.find;
import static view.SwingTestSupport.label;
import static view.SwingTestSupport.onEdt;

/**
 * Drives Build with AI from the Workout Plans page into the plan editor, with the real interactor, presenter and
 * curated exercises, and a scripted generator in place of OpenAI.
 */
class BuildAiPlanViewTest {
    private static final User SAM = new User(UUID.randomUUID(), "sam_1", "Sam");
    private static final String GOALS = "Get stronger, three days a week, full gym.";

    private final InMemorySessionStore sessions = new InMemorySessionStore();
    private final ViewManagerModel navigation = new ViewManagerModel("home");
    private final ScriptedGenerator generator = new ScriptedGenerator();

    private volatile CreatePlanInputData created;
    private JPanel dialog;
    private boolean dialogShowing;
    private PlansView page;
    private PlanEditorView editor;

    @BeforeEach
    void buildViews() throws Exception {
        sessions.start(new AuthSession(SAM.getUserID(), "sam.token", "refresh-token"), SAM);
        onEdt(() -> {
            final PageResponses responses = new PageResponses(sessions::generation, sessions::runForGeneration);
            final PlansViewModel plansModel = new PlansViewModel();
            final PlanEditorViewModel editorModel = new PlanEditorViewModel();
            final BuildAiPlanViewModel aiModel = new BuildAiPlanViewModel();
            final ListPlansController list = new ListPlansController(new ListPlansInteractor(owner -> List.of(),
                    sessions, new ListPlansPresenter(plansModel, responses::publish)));
            final BuildAiPlanController buildAiPlan = new BuildAiPlanController(new BuildAiPlanInteractor(
                    generator, CuratedExerciseLibrary.bundled(),
                    new BuildAiPlanPresenter(aiModel, editorModel, navigation, responses::publish)));

            page = new PlansView(plansModel, list, new OpenPlanController(input -> { }),
                    new DeletePlanController(input -> { }), new StartWorkoutController(input -> { }),
                    editorModel, navigation, new PlanSharingController(new NoPlanSharing()),
                    new PlanSharingViewModel(), responses, buildAiPlan, aiModel) {
                @Override
                void showAiPlanDialog(JPanel content) {
                    dialog = content;
                    dialogShowing = true;
                }

                @Override
                void hideAiPlanDialog() {
                    dialogShowing = false;
                }
            };
            editor = new PlanEditorView(editorModel, new CreatePlanController(input -> created = input),
                    new EditPlanController(input -> { }), navigation, responses,
                    new SearchExercisesViewModel(), new SearchExercisesController(input -> { }));

            final ViewManager views = new ViewManager(navigation);
            views.addView("log in", new JPanel());
            views.addSignedInView("home", "Dashboard", new JPanel());
            views.addSignedInView(PlansViewModel.VIEW_NAME, PlansViewModel.TITLE, page);
            views.addSignedInDetailView(PlanEditorViewModel.VIEW_NAME, PlansViewModel.VIEW_NAME, editor);
            find(views, JToggleButton.class, button -> PlansViewModel.TITLE.equals(button.getText())).doClick(0);
        });
        await(() -> button(page, "Build with AI").isEnabled());
        onEdt(() -> button(page, "Build with AI").doClick(0));
    }

    @Test
    void aBuiltPlanOpensInTheEditorUnsavedAndSavesThroughCreatePlan() throws Exception {
        generator.plan = new GeneratedPlan("Strength Starter", List.of(
                new GeneratedPlan.Entry("0043", 5, 5, 60.0), new GeneratedPlan.Entry("0652", 3, 8, null)));

        onEdt(() -> {
            assertTrue(dialogShowing);
            goals().setText(GOALS);
            button(dialog, "Build plan").doClick(0);
        });
        await(() -> PlanEditorViewModel.VIEW_NAME.equals(navigation.getState()));

        assertEquals(GOALS, generator.receivedGoals);
        onEdt(() -> {
            assertFalse(dialogShowing);
            assertEquals("", goals().getText());
            find(editor, JLabel.class, title -> "New plan".equals(title.getText()));
            assertEquals("Strength Starter", field(editor, "Plan name").getText());
            final JTable table = find(editor, JTable.class, t -> "Plan exercises".equals(t.getName()));
            assertEquals(2, table.getModel().getRowCount());
            assertEquals("Barbell Full Squat", table.getModel().getValueAt(0, 1));
            assertEquals(60.0, table.getModel().getValueAt(0, 4));
            assertEquals("Pull-up", table.getModel().getValueAt(1, 1));
            assertNull(created);
            button(editor, "Save plan").doClick(0);
        });
        await(() -> created != null);

        assertEquals("Strength Starter", created.name());
        assertEquals(List.of(new CreatePlanInputData.ExerciseEntry("0043", 5, 5, 60.0),
                new CreatePlanInputData.ExerciseEntry("0652", 3, 8, null)), created.exercises());
    }

    @Test
    void aFailureStaysInTheDialogAndKeepsTheDescription() throws Exception {
        generator.failure = new PlanGenerationException(PlanGenerationException.Reason.UNREACHABLE, "down", null);

        onEdt(() -> {
            goals().setText(GOALS);
            button(dialog, "Build plan").doClick(0);
        });
        await(() -> button(dialog, "Build plan").isEnabled() && generator.receivedGoals != null);

        onEdt(() -> {
            assertTrue(dialogShowing);
            assertEquals(GOALS, goals().getText());
            assertEquals(PlansViewModel.VIEW_NAME, navigation.getState());
            assertTrue(label(dialog, "AI plan status").getText().startsWith("Couldn't get a plan from OpenAI"));
        });
    }

    @Test
    void theDialogCountsCharactersAndSaysTheDescriptionGoesToOpenAi() throws Exception {
        onEdt(() -> {
            goals().setText("  Run a 5k  ");
            assertEquals("8 / 1000 characters", label(dialog, "AI plan length").getText());
            find(dialog, JLabel.class, l -> l.getText().contains(AiPlanPanel.PRIVACY_NOTICE));
        });
    }

    @Test
    void leavingThePageForgetsTheDescription() throws Exception {
        onEdt(() -> {
            goals().setText(GOALS);
            navigation.setState("home");
            assertFalse(dialogShowing);
            assertEquals("", goals().getText());
        });
    }

    private JTextArea goals() {
        return find(dialog, JTextArea.class, area -> "AI plan goals".equals(area.getName()));
    }

    private static final class ScriptedGenerator implements PlanGeneratorDataAccessInterface {
        private volatile GeneratedPlan plan;
        private volatile PlanGenerationException failure;
        private volatile String receivedGoals;

        @Override
        public boolean isAvailable() {
            return true;
        }

        @Override
        public GeneratedPlan generate(String goals, List<Exercise> exercises) throws PlanGenerationException {
            receivedGoals = goals;
            if (failure != null) {
                throw failure;
            }
            return plan;
        }
    }
}
