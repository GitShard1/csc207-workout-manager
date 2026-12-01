package use_case.add_exercise_to_plan;

import java.util.UUID;

/**
 * What was added where.
 *
 * @param planId        the changed plan
 * @param planName      its name
 * @param exerciseName  the added exercise's name
 * @param exerciseCount how many exercises the plan has now
 */
public record AddExerciseToPlanOutputData(UUID planId, String planName, String exerciseName, int exerciseCount) {
}
