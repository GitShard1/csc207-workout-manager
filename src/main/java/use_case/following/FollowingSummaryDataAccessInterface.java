package use_case.following;

import java.util.List;
import java.util.UUID;

public interface FollowingSummaryDataAccessInterface {
    /** Returns summaries for the viewer's bookmarks, newest follow first. */
    List<FollowingAccountSummary> list(UUID viewerId) throws FollowingRequestFailed;
}
