package use_case.following;

import use_case.account.CurrentUserDataAccessInterface;
import use_case.following.FollowingOutputBoundary.Failure;
import use_case.following.FollowingOutputBoundary.Load;

public final class LoadFollowingInteractor implements LoadFollowingInputBoundary {
    private final CurrentUserDataAccessInterface currentUser;
    private final FollowingSummaryDataAccessInterface summaries;
    private final Load presenter;

    public LoadFollowingInteractor(CurrentUserDataAccessInterface currentUser,
                                   FollowingSummaryDataAccessInterface summaries, Load presenter) {
        this.currentUser = currentUser;
        this.summaries = summaries;
        this.presenter = presenter;
    }

    @Override
    public void execute(LoadFollowingInputData input) {
        currentUser.currentUser().ifPresentOrElse(user -> {
            try {
                presenter.showFollowing(new FollowingListOutputData(summaries.list(user.getUserID())));
            } catch (FollowingRequestFailed ignored) {
                presenter.showFailure(Failure.LOAD_FAILED);
            }
        }, () -> presenter.showFailure(Failure.SIGN_IN_REQUIRED));
    }
}
