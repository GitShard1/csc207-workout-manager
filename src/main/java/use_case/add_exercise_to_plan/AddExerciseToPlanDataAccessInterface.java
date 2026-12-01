package use_case.add_exercise_to_plan;

import entity.WorkoutPlan;
import use_case.plan_common.PlanStorageUnavailableException;

import java.util.UUID;

/** The plan storage Add Exercise to Plan needs: read one plan and save it back. */
public interface AddExerciseToPlanDataAccessInterface {

    /**
     * Loads a plan.
     *
     * @param planId the plan's ID
     * @return the plan, or {@code null} if there is none with this ID
     * @throws PlanStorageUnavailableException if the plans can't be reached
     */
    WorkoutPlan getById(UUID planId) throws PlanStorageUnavailableException;

    /**
     * Saves a changed plan over the stored one with the same ID.
     *
     * @param workoutPlan the changed plan
     * @throws PlanStorageUnavailableException if the plan couldn't be saved
     */
    void update(WorkoutPlan workoutPlan) throws PlanStorageUnavailableException;
}
