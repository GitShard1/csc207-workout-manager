package use_case.build_ai_plan;

/**
 * Bounds on what the user sends and what a generated plan may contain. The generator should ask the model to stay
 * inside them, and the interactor rejects any result that doesn't.
 */
public final class AiPlanLimits {
    public static final int MAX_GOALS_LENGTH = 1000;
    public static final int MAX_EXERCISES = 12;
    public static final int MAX_SETS = 10;
    // High enough for timed holds, where reps are seconds
    public static final int MAX_REPS = 60;
    public static final double MAX_WEIGHT_KG = 300;

    private AiPlanLimits() {
    }
}
