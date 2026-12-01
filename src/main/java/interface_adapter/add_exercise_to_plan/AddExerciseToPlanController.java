package interface_adapter.add_exercise_to_plan;

import use_case.add_exercise_to_plan.AddExerciseToPlanInputBoundary;
import use_case.add_exercise_to_plan.AddExerciseToPlanInputData;

import java.util.UUID;

/** Controller for Add Exercise to Plan. */
public class AddExerciseToPlanController {
    private final AddExerciseToPlanInputBoundary interactor;

    /**
     * Creates a controller.
     *
     * @param interactor the use case to run
     */
    public AddExerciseToPlanController(AddExerciseToPlanInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Adds the exercise to the plan. The answer arrives through the presenter. Goes over the network, so call it
     * off the Swing thread.
     *
     * @param planId     the chosen plan
     * @param exerciseId the picked exercise
     */
    public void execute(UUID planId, String exerciseId) {
        interactor.execute(new AddExerciseToPlanInputData(planId, exerciseId));
    }
}
