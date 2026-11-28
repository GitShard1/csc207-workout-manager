package interface_adapter.plans;

import use_case.delete_plan.DeletePlanOutputBoundary;
import use_case.delete_plan.DeletePlanOutputData;

import java.util.ArrayList;
import java.util.List;

/** Presents Delete Plan when it's started from the Workout Plans page: the deleted plan leaves the list. */
public class PlansDeletePlanPresenter implements DeletePlanOutputBoundary {
    private final PlansViewModel plansViewModel;

    public PlansDeletePlanPresenter(PlansViewModel plansViewModel) {
        this.plansViewModel = plansViewModel;
    }

    @Override
    public void prepareSuccessView(DeletePlanOutputData outputData) {
        final List<PlansState.PlanItem> remaining = new ArrayList<>(plansViewModel.getState().getPlans());
        remaining.removeIf(plan -> plan.getPlanId().equals(outputData.planId()));
        plansViewModel.setState(new PlansState(remaining, null));
    }

    @Override
    public void prepareFailView(String errorMessage) {
        plansViewModel.showError(errorMessage);
    }
}
