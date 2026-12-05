package use_case.account;

import java.util.Objects;
import java.util.UUID;

/**
 * Proof that the account service authenticated a user. The tokens are opaque to the use cases: the access token
 * authorizes requests, and the refresh token gets a new access token when that one expires.
 */
public record AuthSession(UUID userId, String accessToken, String refreshToken) {
    public AuthSession {
        Objects.requireNonNull(userId);
        Objects.requireNonNull(accessToken);
        Objects.requireNonNull(refreshToken);
    }

    @Override
    public String toString() {
        return "AuthSession[userId=" + userId + ", accessToken=redacted, refreshToken=redacted]";
    }
}
