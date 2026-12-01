package use_case.following;

import entity.Follow;

public interface FollowAccountDataAccessInterface {
    SaveResult save(Follow follow) throws FollowingRequestFailed;

    enum SaveResult {
        SAVED,
        ALREADY_FOLLOWING
    }
}
