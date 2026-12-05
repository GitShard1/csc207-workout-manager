package data_access;

import use_case.account.AuthSession;

import java.util.Objects;
import java.util.Optional;

/**
 * Renews the signed-in session when Supabase says its access token has expired (after an hour).
 * Refresh tokens work only once, so requests that expire together share one refresh. If Auth refuses the refresh
 * token, the user has to log in again, and {@code onSessionExpired} runs.
 */
public final class SupabaseSessionRefresher implements SupabaseClient.ExpiredTokenHandler {
    private final SupabaseAuthDataAccessObject auth;
    private final InMemorySessionStore sessions;
    private final Runnable onSessionExpired;
    private final Object refreshing = new Object();

    public SupabaseSessionRefresher(SupabaseAuthDataAccessObject auth, InMemorySessionStore sessions,
                                    Runnable onSessionExpired) {
        this.auth = Objects.requireNonNull(auth);
        this.sessions = Objects.requireNonNull(sessions);
        this.onSessionExpired = Objects.requireNonNull(onSessionExpired);
    }

    @Override
    public Optional<String> renewedToken(String expiredToken) {
        synchronized (refreshing) {
            final Optional<String> alreadyRenewed = sessions.tokenReplacing(expiredToken);
            if (alreadyRenewed.isPresent()) {
                return alreadyRenewed;
            }
            final Optional<AuthSession> expired =
                    sessions.currentSession().filter(session -> session.accessToken().equals(expiredToken));
            if (expired.isEmpty()) {
                return Optional.empty();
            }
            return switch (auth.refresh(expired.get().refreshToken())) {
                case SupabaseAuthDataAccessObject.Refreshed(AuthSession renewed) ->
                        sessions.renew(expired.get(), renewed) ? Optional.of(renewed.accessToken()) : Optional.empty();
                case SupabaseAuthDataAccessObject.RefreshFailure.REJECTED -> {
                    onSessionExpired.run();
                    yield Optional.empty();
                }
                case SupabaseAuthDataAccessObject.RefreshFailure.UNREACHABLE -> Optional.empty();
            };
        }
    }
}
