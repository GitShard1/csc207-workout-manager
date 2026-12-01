package use_case.build_ai_plan;

public interface BuildAiPlanOutputBoundary {
    void prepareSuccessView(BuildAiPlanOutputData outputData);

    void prepareFailView(String errorMessage);
}
