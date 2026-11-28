package interface_adapter.plans;

import use_case.list_plans.ListPlansOutputBoundary;
import use_case.list_plans.ListPlansOutputData;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The Presenter for the List Plans Use Case.
 */
public class ListPlansPresenter implements ListPlansOutputBoundary {

    private final PlansViewModel plansViewModel;

    private final Consumer<Runnable> publish;

    public ListPlansPresenter(PlansViewModel plansViewModel) {
        this(plansViewModel, Runnable::run);
    }

    public ListPlansPresenter(PlansViewModel plansViewModel,
                              Consumer<Runnable> publish) {
        this.publish = publish;
        this.plansViewModel = plansViewModel;
    }

    @Override
    public void prepareSuccessView(ListPlansOutputData outputData) {
        publish.accept(() -> applySuccess(outputData));
    }

    private void applySuccess(ListPlansOutputData outputData) {
        List<PlansState.PlanItem> items = new ArrayList<>();
        for (ListPlansOutputData.PlanSummary plan : outputData.getPlans()) {
            items.add(new PlansState.PlanItem(plan.getPlanId(), plan.getName(),
                    exerciseCountText(plan.getExerciseCount())));
        }

        plansViewModel.setState(new PlansState(items, null));
    }

    @Override
    public void prepareFailView(String errorMessage) {
        publish.accept(() -> applyFail(errorMessage));
    }

    private void applyFail(String errorMessage) {
        plansViewModel.showError(errorMessage);
    }

    private static String exerciseCountText(int count) {
        if (count == 1) {
            return "1 exercise";
        }

        return count + " exercises";
    }
}
