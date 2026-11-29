package interface_adapter.plans;

import org.junit.jupiter.api.Test;
import use_case.delete_plan.DeletePlanOutputData;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PlansDeletePlanPresenterTest {
    private final UUID legDayId = UUID.randomUUID();
    private final PlansViewModel viewModel = new PlansViewModel();
    private final PlansDeletePlanPresenter presenter = new PlansDeletePlanPresenter(viewModel);

    PlansDeletePlanPresenterTest() {
        viewModel.setState(new PlansState(List.of(
                new PlansState.PlanItem(legDayId, "Leg day", "5 exercises"),
                new PlansState.PlanItem(UUID.randomUUID(), "Push day", "4 exercises")), "An earlier error"));
    }

    @Test
    void successRemovesOnlyTheDeletedPlan() {
        presenter.prepareSuccessView(new DeletePlanOutputData(legDayId, "Leg day"));

        final List<PlansState.PlanItem> plans = viewModel.getState().getPlans();
        assertEquals(1, plans.size());
        assertEquals("Push day", plans.get(0).getName());
        assertNull(viewModel.getState().getError());
    }

    @Test
    void failureKeepsThePlansAndShowsTheError() {
        presenter.prepareFailView("Your plan wasn't deleted. Please try again.");

        assertEquals(2, viewModel.getState().getPlans().size());
        assertEquals("Your plan wasn't deleted. Please try again.", viewModel.getState().getError());
    }
}
