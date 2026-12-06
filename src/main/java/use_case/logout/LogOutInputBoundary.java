package use_case.logout;

public interface LogOutInputBoundary {
    void execute();

    /** Signs the user out because the account service no longer accepts their session. */
    void endExpiredSession();
}
