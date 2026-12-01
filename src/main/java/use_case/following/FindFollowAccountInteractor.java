package use_case.following;

import entity.User;
import use_case.account.CurrentUserDataAccessInterface;
import use_case.following.FollowingOutputBoundary.Failure;
import use_case.following.FollowingOutputBoundary.Lookup;

public final class FindFollowAccountInteractor implements FindFollowAccountInputBoundary {
    private final CurrentUserDataAccessInterface currentUser;
    private final FindFollowAccountDataAccessInterface accounts;
    private final Lookup presenter;

    public FindFollowAccountInteractor(CurrentUserDataAccessInterface currentUser,
                                       FindFollowAccountDataAccessInterface accounts, Lookup presenter) {
        this.currentUser = currentUser;
        this.accounts = accounts;
        this.presenter = presenter;
    }

    @Override
    public void execute(FindFollowAccountInputData input) {
        currentUser.currentUser().ifPresentOrElse(user -> findAccount(user, input.username()),
                () -> presenter.showFailure(Failure.SIGN_IN_REQUIRED));
    }

    private void findAccount(User viewer, String input) {
        final String username = input == null ? "" : input.strip();
        if (!User.isValidUsername(username)) {
            presenter.showFailure(Failure.ACCOUNT_NOT_FOUND);
            return;
        }
        try {
            accounts.findByUsername(viewer.getUserID(), username).ifPresentOrElse(
                    account -> presenter.showAccount(new FollowingAccountOutputData(account)),
                    () -> presenter.showFailure(Failure.ACCOUNT_NOT_FOUND));
        } catch (FollowingRequestFailed ignored) {
            presenter.showFailure(Failure.LOOKUP_FAILED);
        }
    }
}
