package interface_adapter.plans;

import use_case.open_plan.OpenPlanOutputBoundary;
import use_case.open_plan.OpenPlanOutputData;
import java.util.function.Consumer;

/**
 * Presents Open Plan when it's started from the Workout Plans page. The opened plan goes to the plan editor as usual,
 * but a failure is shown on this page, since the editor isn't on screen yet.
 */
public class PlansOpenPlanPresenter implements OpenPlanOutputBoundary {
    private final OpenPlanOutputBoundary editorPresenter;
    private final PlansViewModel plansViewModel;

    private final Consumer<Runnable> publish;

    public PlansOpenPlanPresenter(OpenPlanOutputBoundary editorPresenter, PlansViewModel plansViewModel) {
        this(editorPresenter, plansViewModel, Runnable::run);
    }

    public PlansOpenPlanPresenter(OpenPlanOutputBoundary editorPresenter, PlansViewModel plansViewModel,
                                  Consumer<Runnable> publish) {
        this.publish = publish;
        this.editorPresenter = editorPresenter;
        this.plansViewModel = plansViewModel;
    }

    @Override
    public void prepareSuccessView(OpenPlanOutputData outputData) {
        publish.accept(() -> applySuccess(outputData));
    }

    private void applySuccess(OpenPlanOutputData outputData) {
        editorPresenter.prepareSuccessView(outputData);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        publish.accept(() -> applyFail(errorMessage));
    }

    private void applyFail(String errorMessage) {
        plansViewModel.showError(errorMessage);
    }
}
