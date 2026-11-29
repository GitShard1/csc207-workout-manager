package interface_adapter.home;

import use_case.load_home.LoadHomeInputBoundary;

/**
 * Controller for the Load Home Use Case.
 */
public class LoadHomeController {
    private final LoadHomeInputBoundary loadHomeUseCaseInteractor;

    public LoadHomeController(LoadHomeInputBoundary loadHomeUseCaseInteractor) {
        this.loadHomeUseCaseInteractor = loadHomeUseCaseInteractor;
    }

    /** Executes the Load Home Use Case (loads the signed-in user's dashboard summary). */
    public void execute() {
        loadHomeUseCaseInteractor.execute();
    }
}
