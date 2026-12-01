package use_case.following;

import use_case.account.AccountProfile;

import java.util.Optional;
import java.util.UUID;

public interface FindFollowAccountDataAccessInterface {
    /** Looks up an exact username. An empty result means the account was not found. */
    Optional<AccountProfile> findByUsername(UUID viewerId, String username) throws FollowingRequestFailed;
}
