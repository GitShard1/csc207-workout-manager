package interface_adapter.following;

import use_case.following.FindFollowAccountInputBoundary;
import use_case.following.FindFollowAccountInputData;
import use_case.following.FollowAccountInputBoundary;
import use_case.following.FollowAccountInputData;
import use_case.following.LoadFollowingInputBoundary;
import use_case.following.LoadFollowingInputData;
import use_case.unfollow_account.UnfollowAccountInputBoundary;
import use_case.unfollow_account.UnfollowAccountInputData;

import java.util.UUID;

public final class FollowingController {
    private final LoadFollowingInputBoundary load;
    private final FindFollowAccountInputBoundary lookup;
    private final FollowAccountInputBoundary save;
    private final UnfollowAccountInputBoundary unfollow;

    public FollowingController(LoadFollowingInputBoundary load, FindFollowAccountInputBoundary lookup,
                               FollowAccountInputBoundary save, UnfollowAccountInputBoundary unfollow) {
        this.load = load;
        this.lookup = lookup;
        this.save = save;
        this.unfollow = unfollow;
    }

    public void loadFollowing() {
        load.execute(new LoadFollowingInputData());
    }

    public void findAccount(String username) {
        lookup.execute(new FindFollowAccountInputData(username));
    }

    public void follow(UUID followedId) {
        save.execute(new FollowAccountInputData(followedId));
    }

    public void unfollow(UUID followedId) {
        unfollow.execute(new UnfollowAccountInputData(followedId));
    }
}
