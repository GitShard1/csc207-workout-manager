package use_case.following;

import entity.Follow;
import entity.User;
import use_case.account.CurrentUserDataAccessInterface;
import use_case.following.FollowAccountDataAccessInterface.SaveResult;
import use_case.following.FollowingOutputBoundary.Failure;
import use_case.following.FollowingOutputBoundary.Save;

import java.util.Optional;
import java.util.UUID;

public final class FollowAccountInteractor implements FollowAccountInputBoundary {
    private final CurrentUserDataAccessInterface currentUser;
    private final FollowAccountDataAccessInterface bookmarks;
    private final FollowingSummaryDataAccessInterface summaries;
    private final Save presenter;

    public FollowAccountInteractor(CurrentUserDataAccessInterface currentUser,
                                   FollowAccountDataAccessInterface bookmarks,
                                   FollowingSummaryDataAccessInterface summaries, Save presenter) {
        this.currentUser = currentUser;
        this.bookmarks = bookmarks;
        this.summaries = summaries;
        this.presenter = presenter;
    }

    @Override
    public void execute(FollowAccountInputData input) {
        currentUser.currentUser().ifPresentOrElse(user -> follow(user, input.followedId()),
                () -> presenter.showFailure(Failure.SIGN_IN_REQUIRED));
    }

    private void follow(User viewer, UUID followedId) {
        if (followedId == null) {
            presenter.showFailure(Failure.ACCOUNT_NOT_FOUND);
            return;
        }
        final Follow follow;
        try {
            follow = new Follow(viewer.getUserID(), followedId);
        } catch (IllegalArgumentException ignored) {
            presenter.showFailure(Failure.CANNOT_FOLLOW_SELF);
            return;
        }
        final SaveResult result;
        try {
            result = bookmarks.save(follow);
        } catch (FollowingRequestFailed ignored) {
            presenter.showFailure(Failure.SAVE_FAILED);
            return;
        }
        presenter.showSaved(new FollowSavedOutputData(followedId, result == SaveResult.ALREADY_FOLLOWING,
                refresh(viewer.getUserID())));
    }

    private Optional<FollowingListOutputData> refresh(UUID viewerId) {
        try {
            return Optional.of(new FollowingListOutputData(summaries.list(viewerId)));
        } catch (FollowingRequestFailed ignored) {
            return Optional.empty();
        }
    }
}
