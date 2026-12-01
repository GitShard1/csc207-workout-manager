package use_case.build_ai_plan;

import use_case.plan_common.PlanRow;

import java.util.List;

/**
 * A plan exactly as the generator returned it. Nothing about it is trusted yet: the interactor checks it before
 * it becomes a draft.
 */
public record GeneratedPlan(String name, List<Entry> exercises) {
    public GeneratedPlan {
        exercises = exercises == null ? List.of() : List.copyOf(exercises);
    }

    public record Entry(String exerciseId, int sets, int reps, Double weight) implements PlanRow {
    }
}
