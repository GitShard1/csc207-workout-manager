package use_case.following;

public interface FollowingOutputBoundary {
    interface Load extends FollowingOutputBoundary {
        void showFollowing(FollowingListOutputData output);
    }

    interface Lookup extends FollowingOutputBoundary {
        void showAccount(FollowingAccountOutputData output);
    }

    interface Save extends FollowingOutputBoundary {
        void showSaved(FollowSavedOutputData output);
    }

    void showFailure(Failure failure);

    enum Failure {
        SIGN_IN_REQUIRED,
        ACCOUNT_NOT_FOUND,
        CANNOT_FOLLOW_SELF,
        LOAD_FAILED,
        LOOKUP_FAILED,
        SAVE_FAILED
    }
}
