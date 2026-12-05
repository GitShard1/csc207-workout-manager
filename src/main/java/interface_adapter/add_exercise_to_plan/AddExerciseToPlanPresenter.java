package interface_adapter.add_exercise_to_plan;

import use_case.add_exercise_to_plan.AddExerciseToPlanOutputBoundary;
import use_case.add_exercise_to_plan.AddExerciseToPlanOutputData;

import java.util.function.Consumer;

/** The Presenter for Add Exercise to Plan: turns the result into the line shown under Add. */
public class AddExerciseToPlanPresenter implements AddExerciseToPlanOutputBoundary {
    private final AddExerciseToPlanViewModel viewModel;
    private final Consumer<Runnable> publish;

    /**
     * Creates a presenter.
     *
     * @param viewModel the view model to update
     * @param publish   runs each state change; the app passes {@code PageResponses::publish}, so an answer that
     *                  arrives after sign-out is dropped
     */
    public AddExerciseToPlanPresenter(AddExerciseToPlanViewModel viewModel, Consumer<Runnable> publish) {
        this.viewModel = viewModel;
        this.publish = publish;
    }

    @Override
    public void prepareSuccessView(AddExerciseToPlanOutputData outputData) {
        final String message = "Added " + outputData.exerciseName() + " to " + outputData.planName() + ".";
        publish.accept(() -> viewModel.setState(new AddExerciseToPlanState(message, true)));
    }

    @Override
    public void prepareFailView(String errorMessage) {
        publish.accept(() -> viewModel.setState(new AddExerciseToPlanState(errorMessage, false)));
    }
}
