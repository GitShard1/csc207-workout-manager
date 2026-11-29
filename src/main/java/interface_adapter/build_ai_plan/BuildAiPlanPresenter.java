package interface_adapter.build_ai_plan;

import interface_adapter.ViewManagerModel;
import interface_adapter.plan_editor.PlanEditorState;
import interface_adapter.plan_editor.PlanEditorViewModel;
import use_case.build_ai_plan.BuildAiPlanOutputBoundary;
import use_case.build_ai_plan.BuildAiPlanOutputData;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Opens a built plan in the plan editor as a new, unsaved plan, so saving it goes through Create Plan. A failure
 * stays in the Build with AI dialog, which keeps what the user typed.
 */
public class BuildAiPlanPresenter implements BuildAiPlanOutputBoundary {
    private final BuildAiPlanViewModel viewModel;
    private final PlanEditorViewModel editorViewModel;
    private final ViewManagerModel viewManagerModel;
    private final Consumer<Runnable> publish;

    public BuildAiPlanPresenter(BuildAiPlanViewModel viewModel, PlanEditorViewModel editorViewModel,
                                ViewManagerModel viewManagerModel) {
        this(viewModel, editorViewModel, viewManagerModel, Runnable::run);
    }

    public BuildAiPlanPresenter(BuildAiPlanViewModel viewModel, PlanEditorViewModel editorViewModel,
                                ViewManagerModel viewManagerModel, Consumer<Runnable> publish) {
        this.viewModel = viewModel;
        this.editorViewModel = editorViewModel;
        this.viewManagerModel = viewManagerModel;
        this.publish = publish;
    }

    @Override
    public void prepareSuccessView(BuildAiPlanOutputData outputData) {
        publish.accept(() -> applySuccess(outputData));
    }

    private void applySuccess(BuildAiPlanOutputData outputData) {
        final List<PlanEditorState.ExerciseRow> rows = new ArrayList<>();
        for (BuildAiPlanOutputData.ExerciseEntry entry : outputData.exercises()) {
            rows.add(new PlanEditorState.ExerciseRow(entry.exerciseId(), entry.exerciseName(), entry.sets(),
                    entry.reps(), entry.weight()));
        }

        viewModel.setState(BuildAiPlanState.empty());
        editorViewModel.setState(new PlanEditorState(null, outputData.planName(), rows, null));
        viewManagerModel.setState(PlanEditorViewModel.VIEW_NAME);
    }

    @Override
    public void prepareFailView(String errorMessage) {
        publish.accept(() -> viewModel.setState(new BuildAiPlanState(errorMessage)));
    }
}
