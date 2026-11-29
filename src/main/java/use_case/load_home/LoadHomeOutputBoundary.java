package use_case.load_home;

/**
 * The output boundary for the Load Home Use Case.
 */
public interface LoadHomeOutputBoundary {

    /** The summary was loaded (it can have no workouts in it). */
    void prepareSuccessView(LoadHomeOutputData outputData);

    /** The summary couldn't be loaded, and errorMessage says why. */
    void prepareFailView(String errorMessage);
}
