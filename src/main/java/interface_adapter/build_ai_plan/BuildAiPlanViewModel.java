package interface_adapter.build_ai_plan;

import interface_adapter.ViewModel;

/** The Build with AI dialog on Workout Plans. It isn't a page of its own, so nothing navigates to this name. */
public final class BuildAiPlanViewModel extends ViewModel<BuildAiPlanState> {
    public static final String VIEW_NAME = "Build with AI";

    public BuildAiPlanViewModel() {
        super(VIEW_NAME, BuildAiPlanState.empty());
    }
}
