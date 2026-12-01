package use_case.add_exercise_to_plan;

/** Starts the Add Exercise to Plan use case. */
public interface AddExerciseToPlanInputBoundary {

    /**
     * Adds the exercise to the end of the plan.
     *
     * @param inputData which exercise and which plan
     */
    void execute(AddExerciseToPlanInputData inputData);
}
