package use_case.load_home;

/**
 * The input boundary for the Load Home Use Case (the Dashboard).
 */
public interface LoadHomeInputBoundary {

    /** Loads the signed-in user's summary for the Dashboard. */
    void execute();
}
