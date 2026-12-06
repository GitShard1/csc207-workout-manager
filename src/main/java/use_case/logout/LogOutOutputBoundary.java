package use_case.logout;

public interface LogOutOutputBoundary {
    void prepareSuccessView();

    void prepareSessionExpiredView();
}
