package interface_adapter.plans;

import interface_adapter.ViewManagerModel;
import interface_adapter.plan_editor.OpenPlanPresenter;
import interface_adapter.plan_editor.PlanEditorViewModel;
import org.junit.jupiter.api.Test;
import use_case.open_plan.OpenPlanOutputData;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PlansOpenPlanPresenterTest {
    private final PlansViewModel plansViewModel = new PlansViewModel();
    private final PlanEditorViewModel editorViewModel = new PlanEditorViewModel();
    private final ViewManagerModel viewManager = new ViewManagerModel(PlansViewModel.VIEW_NAME);
    private final PlansOpenPlanPresenter presenter = new PlansOpenPlanPresenter(
            new OpenPlanPresenter(editorViewModel, viewManager), plansViewModel);

    @Test
    void successOpensThePlanInTheEditor() {
        final UUID planId = UUID.randomUUID();

        presenter.prepareSuccessView(new OpenPlanOutputData(planId, "Push Day", List.of()));

        assertEquals(planId, editorViewModel.getState().planId());
        assertEquals(PlanEditorViewModel.VIEW_NAME, viewManager.getState());
    }

    @Test
    void failureShowsOnThePlansPageAndStaysThere() {
        plansViewModel.setState(new PlansState(List.of(
                new PlansState.PlanItem(UUID.randomUUID(), "Leg day", "5 exercises")), null));

        presenter.prepareFailView("Couldn't reach your plans right now. Please try again.");

        assertEquals("Couldn't reach your plans right now. Please try again.", plansViewModel.getState().getError());
        assertEquals(1, plansViewModel.getState().getPlans().size());
        assertNull(editorViewModel.getState().error());
        assertEquals(PlansViewModel.VIEW_NAME, viewManager.getState());
    }
}
