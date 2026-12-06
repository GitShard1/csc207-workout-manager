package data_access;

import entity.User;
import use_case.account.AuthSession;
import use_case.account.CurrentUserDataAccessInterface;
import use_case.account.StartSessionDataAccessInterface;
import use_case.logout.LogOutSessionDataAccessInterface;

import java.util.Optional;
import java.util.UUID;

/**
 * Holds the signed-in user for the lifetime of the app. Supabase DAOs use the session token so their requests
 * run as that user and row-level security applies.
 */
public final class InMemorySessionStore
        implements StartSessionDataAccessInterface, LogOutSessionDataAccessInterface, CurrentUserDataAccessInterface {
    private AuthSession session;
    private String replacedAccessToken;
    private User user;
    private long generation;
    private final ThreadLocal<Long> requestGeneration = new ThreadLocal<>();

    @Override
    public synchronized void start(AuthSession newSession, User newUser) {
        if (!newSession.userId().equals(newUser.getUserID())) {
            throw new IllegalArgumentException("The profile does not belong to this session.");
        }
        session = newSession;
        replacedAccessToken = null;
        user = newUser;
        generation++;
    }

    @Override
    public synchronized Optional<AuthSession> endCurrentSession() {
        final Optional<AuthSession> ended = Optional.ofNullable(session);
        session = null;
        replacedAccessToken = null;
        user = null;
        generation++;
        return ended;
    }

    /** The signed-in session, unless this request belongs to an earlier sign-in. */
    synchronized Optional<AuthSession> currentSession() {
        return isCurrentRequest() ? Optional.ofNullable(session) : Optional.empty();
    }

    /**
     * Swaps in new tokens for the same sign-in, so pages keep their results and the user stays signed in.
     * Does nothing if {@code expired} is no longer the current session.
     *
     * @return whether the tokens were swapped
     */
    synchronized boolean renew(AuthSession expired, AuthSession renewed) {
        if (!expired.equals(session) || !renewed.userId().equals(expired.userId())) {
            return false;
        }
        session = renewed;
        replacedAccessToken = expired.accessToken();
        return true;
    }

    /** The current access token, if it is the one that replaced {@code expiredToken}. */
    synchronized Optional<String> tokenReplacing(String expiredToken) {
        return expiredToken.equals(replacedAccessToken) ? accessToken() : Optional.empty();
    }

    @Override
    public synchronized Optional<User> currentUser() {
        return isCurrentRequest() ? Optional.ofNullable(user) : Optional.empty();
    }

    public synchronized Optional<String> accessToken() {
        return session == null || !isCurrentRequest() ? Optional.empty() : Optional.of(session.accessToken());
    }

    /** Binds a request to the account checked by its use case, even if the current account changes. */
    public synchronized Optional<String> accessTokenFor(UUID userId) {
        return session != null && session.userId().equals(userId) ? accessToken() : Optional.empty();
    }

    /** Identifies a session lifecycle so the UI can discard results from a prior sign-in. */
    public synchronized long generation() {
        return generation;
    }

    /** Binds each session read on this worker to the sign-in that started the request. */
    public void runForGeneration(long expectedGeneration, Runnable action) {
        requestGeneration.set(expectedGeneration);
        try {
            if (generation() == expectedGeneration) {
                action.run();
            }
        } finally {
            requestGeneration.remove();
        }
    }

    private boolean isCurrentRequest() {
        final Long expected = requestGeneration.get();
        return expected == null || expected == generation;
    }
}
