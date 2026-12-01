package use_case.add_exercise_to_plan;

import java.util.UUID;

/**
 * What to add where.
 *
 * @param planId     the plan to add to
 * @param exerciseId the exercise library's ID of the exercise to add
 */
public record AddExerciseToPlanInputData(UUID planId, String exerciseId) {
}
