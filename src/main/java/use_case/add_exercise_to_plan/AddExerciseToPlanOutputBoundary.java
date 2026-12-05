package use_case.add_exercise_to_plan;

/** How Add Exercise to Plan reports back. */
public interface AddExerciseToPlanOutputBoundary {

    /**
     * The exercise was added and the plan saved.
     *
     * @param outputData what was added where
     */
    void prepareSuccessView(AddExerciseToPlanOutputData outputData);

    /**
     * Nothing was saved.
     *
     * @param errorMessage why, for the user
     */
    void prepareFailView(String errorMessage);
}
