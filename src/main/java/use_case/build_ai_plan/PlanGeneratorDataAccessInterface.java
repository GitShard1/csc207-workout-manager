package use_case.build_ai_plan;

import entity.Exercise;

import java.util.List;

/** Builds a plan from a description of the user's goals, using only the exercises it is given. */
public interface PlanGeneratorDataAccessInterface {
    /** False when the generator isn't set up (for example, no API key), so no request should be sent. */
    boolean isAvailable();

    /**
     * Asks for a plan. Only the goals and the exercises are sent, nothing that identifies the user.
     *
     * @param goals     the user's description of their goals
     * @param exercises the exercises the plan may use
     * @return the plan as returned, not yet checked
     * @throws PlanGenerationException if no plan could be produced; its reason says why
     */
    GeneratedPlan generate(String goals, List<Exercise> exercises) throws PlanGenerationException;
}
