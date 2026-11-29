package interface_adapter.plan_editor;

import interface_adapter.ViewManagerModel;
import interface_adapter.plans.PlansViewModel;
import use_case.create_plan.CreatePlanOutputBoundary;
import use_case.create_plan.CreatePlanOutputData;

import java.util.function.Consumer;

public class CreatePlanPresenter implements CreatePlanOutputBoundary {
    private final PlanEditorViewModel viewModel;
    private final ViewManagerModel viewManagerModel;

    private final Consumer<Runnable> publish;

    public CreatePlanPresenter(PlanEditorViewModel viewModel, ViewManagerModel viewManagerModel) {
        this(viewModel, viewManagerModel, Runnable::run);
    }

    public CreatePlanPresenter(PlanEditorViewModel viewModel, ViewManagerModel viewManagerModel,
                               Consumer<Runnable> publish) {
        this.publish = publish;
        this.viewModel = viewModel;
        this.viewManagerModel = viewManagerModel;
    }

    @Override
    public void prepareSuccessView(CreatePlanOutputData outputData) {
        publish.accept(() -> applySuccess());
    }

    private void applySuccess() {
        viewModel.setState(PlanEditorState.empty());
        viewManagerModel.setState(PlansViewModel.VIEW_NAME);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        publish.accept(() -> applyFail(errorMessage));
    }

    private void applyFail(String errorMessage) {
        viewModel.showError(errorMessage);
    }
}
