package use_case.logout;

import org.junit.jupiter.api.Test;
import use_case.account.AuthSession;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LogOutInteractorTest {
    private final List<String> events = new ArrayList<>();
    private final LogOutOutputBoundary presenter = new LogOutOutputBoundary() {
        @Override
        public void prepareSuccessView() {
            events.add("present signed out");
        }

        @Override
        public void prepareSessionExpiredView() {
            events.add("present session expired");
        }
    };
    private final SessionRevocationDataAccessInterface revocation =
            session -> events.add("revoke " + session.accessToken());

    @Test
    void signsOutLocallyBeforeRevokingTheEndedSession() {
        final AuthSession session = new AuthSession(UUID.randomUUID(), "token", "refresh-token");
        final LogOutSessionDataAccessInterface sessions = () -> {
            events.add("end local session");
            return Optional.of(session);
        };

        new LogOutInteractor(sessions, revocation, presenter).execute();

        assertEquals(List.of("end local session", "present signed out", "revoke token"), events);
    }

    @Test
    void signingOutWithoutASessionSkipsRevocation() {
        new LogOutInteractor(Optional::empty, revocation, presenter).execute();

        assertEquals(List.of("present signed out"), events);
    }

    @Test
    void expiredSessionEndsLocallyWithoutRevoking() {
        final AuthSession session = new AuthSession(UUID.randomUUID(), "token", "refresh-token");
        final LogOutSessionDataAccessInterface sessions = () -> {
            events.add("end local session");
            return Optional.of(session);
        };

        new LogOutInteractor(sessions, revocation, presenter).endExpiredSession();

        assertEquals(List.of("end local session", "present session expired"), events);
    }
}
