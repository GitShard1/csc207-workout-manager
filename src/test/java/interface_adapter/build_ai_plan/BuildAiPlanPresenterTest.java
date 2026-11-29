package interface_adapter.build_ai_plan;

import interface_adapter.ViewManagerModel;
import interface_adapter.plan_editor.PlanEditorState;
import interface_adapter.plan_editor.PlanEditorViewModel;
import interface_adapter.plans.PlansViewModel;
import org.junit.jupiter.api.Test;
import use_case.build_ai_plan.BuildAiPlanOutputData;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildAiPlanPresenterTest {
    private final BuildAiPlanViewModel viewModel = new BuildAiPlanViewModel();
    private final PlanEditorViewModel editorViewModel = new PlanEditorViewModel();
    private final ViewManagerModel viewManagerModel = new ViewManagerModel(PlansViewModel.VIEW_NAME);
    private final BuildAiPlanPresenter presenter =
            new BuildAiPlanPresenter(viewModel, editorViewModel, viewManagerModel);

    @Test
    void aBuiltPlanOpensInTheEditorAsANewUnsavedPlan() {
        viewModel.setState(new BuildAiPlanState("An earlier error."));

        presenter.prepareSuccessView(new BuildAiPlanOutputData("Strength Starter", List.of(
                new BuildAiPlanOutputData.ExerciseEntry("0652", "Pull-up", 3, 8, null),
                new BuildAiPlanOutputData.ExerciseEntry("0025", "Barbell Bench Press", 5, 5, 40.0))));

        final PlanEditorState draft = editorViewModel.getState();
        assertTrue(draft.isNewPlan());
        assertEquals("Strength Starter", draft.name());
        assertEquals(List.of(new PlanEditorState.ExerciseRow("0652", "Pull-up", 3, 8, null),
                new PlanEditorState.ExerciseRow("0025", "Barbell Bench Press", 5, 5, 40.0)), draft.exercises());
        assertNull(draft.error());
        assertEquals(PlanEditorViewModel.VIEW_NAME, viewManagerModel.getState());
        assertNull(viewModel.getState().error());
    }

    @Test
    void aFailureStaysInTheDialogAndLeavesTheEditorAlone() {
        presenter.prepareFailView("Couldn't get a plan.");

        assertEquals("Couldn't get a plan.", viewModel.getState().error());
        assertEquals(PlanEditorState.empty(), editorViewModel.getState());
        assertEquals(PlansViewModel.VIEW_NAME, viewManagerModel.getState());
    }
}
