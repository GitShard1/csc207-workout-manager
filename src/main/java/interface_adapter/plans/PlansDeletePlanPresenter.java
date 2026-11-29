package interface_adapter.plans;

import use_case.delete_plan.DeletePlanOutputBoundary;
import use_case.delete_plan.DeletePlanOutputData;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Presents Delete Plan when it's started from the Workout Plans page: the deleted plan leaves the list. */
public class PlansDeletePlanPresenter implements DeletePlanOutputBoundary {
    private final PlansViewModel plansViewModel;

    private final Consumer<Runnable> publish;

    public PlansDeletePlanPresenter(PlansViewModel plansViewModel) {
        this(plansViewModel, Runnable::run);
    }

    public PlansDeletePlanPresenter(PlansViewModel plansViewModel,
                                    Consumer<Runnable> publish) {
        this.publish = publish;
        this.plansViewModel = plansViewModel;
    }

    @Override
    public void prepareSuccessView(DeletePlanOutputData outputData) {
        publish.accept(() -> applySuccess(outputData));
    }

    private void applySuccess(DeletePlanOutputData outputData) {
        final List<PlansState.PlanItem> remaining = new ArrayList<>(plansViewModel.getState().getPlans());
        remaining.removeIf(plan -> plan.getPlanId().equals(outputData.planId()));
        plansViewModel.setState(new PlansState(remaining, null));
    }

    @Override
    public void prepareFailView(String errorMessage) {
        publish.accept(() -> applyFail(errorMessage));
    }

    private void applyFail(String errorMessage) {
        plansViewModel.showError(errorMessage);
    }
}
