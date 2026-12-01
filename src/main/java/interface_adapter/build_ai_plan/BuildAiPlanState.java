package interface_adapter.build_ai_plan;

/** What the Build with AI dialog shows besides the user's text. {@code error} is null when there's nothing to say. */
public record BuildAiPlanState(String error) {
    public static BuildAiPlanState empty() {
        return new BuildAiPlanState(null);
    }
}
