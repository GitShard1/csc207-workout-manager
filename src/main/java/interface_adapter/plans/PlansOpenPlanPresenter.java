package interface_adapter.plans;

import use_case.open_plan.OpenPlanOutputBoundary;
import use_case.open_plan.OpenPlanOutputData;

/**
 * Presents Open Plan when it's started from the Workout Plans page. The opened plan goes to the plan editor as usual,
 * but a failure is shown on this page, since the editor isn't on screen yet.
 */
public class PlansOpenPlanPresenter implements OpenPlanOutputBoundary {
    private final OpenPlanOutputBoundary editorPresenter;
    private final PlansViewModel plansViewModel;

    public PlansOpenPlanPresenter(OpenPlanOutputBoundary editorPresenter, PlansViewModel plansViewModel) {
        this.editorPresenter = editorPresenter;
        this.plansViewModel = plansViewModel;
    }

    @Override
    public void prepareSuccessView(OpenPlanOutputData outputData) {
        editorPresenter.prepareSuccessView(outputData);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        plansViewModel.showError(errorMessage);
    }
}
