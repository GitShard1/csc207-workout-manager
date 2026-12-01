package use_case.following;

import java.util.List;

public record FollowingListOutputData(List<FollowingAccountSummary> accounts) {
    public FollowingListOutputData {
        accounts = List.copyOf(accounts);
    }
}
