package interface_adapter.build_ai_plan;

import use_case.build_ai_plan.BuildAiPlanInputBoundary;
import use_case.build_ai_plan.BuildAiPlanInputData;

public class BuildAiPlanController {
    private final BuildAiPlanInputBoundary interactor;

    public BuildAiPlanController(BuildAiPlanInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void execute(String goals) {
        interactor.execute(new BuildAiPlanInputData(goals == null ? null : goals.strip()));
    }
}
