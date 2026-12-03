package data_access;

import com.google.gson.JsonParser;
import entity.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import use_case.account.AuthSession;

import java.io.IOException;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

final class SupabaseSessionRefresherTest {
    private static final UUID ID = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final User SAM = new User(ID, "sam", "Sam");
    private static final String JWT_EXPIRED = "{\"code\":\"PGRST303\",\"message\":\"JWT expired\"}";

    private final InMemorySessionStore sessions = new InMemorySessionStore();
    private final AtomicInteger expiredSessions = new AtomicInteger();
    private LoopbackSupabase server;
    private SupabaseClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = new LoopbackSupabase();
        client = server.client(Duration.ofSeconds(3));
        client.onExpiredToken(new SupabaseSessionRefresher(new SupabaseAuthDataAccessObject(client), sessions,
                expiredSessions::incrementAndGet));
        sessions.start(new AuthSession(ID, "old.token", "old.refresh"), SAM);
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            401 | {"code":"PGRST303","message":"JWT expired"}
            403 | {"error_code":"bad_jwt","msg":"token is expired"}
            """)
    void expiredRequestRenewsTheSessionAndRetries(int status, String body) throws Exception {
        final long generation = sessions.generation();
        server.enqueue(status, body);
        server.enqueue(200, renewedSession());
        server.enqueue(200, "[]");

        assertEquals(200, client.get("/rest/v1/workout_plans", "old.token").statusCode());

        assertEquals("Bearer old.token", server.takeCall().authorization());
        final var refresh = server.takeCall();
        assertEquals("/auth/v1/token?grant_type=refresh_token", refresh.path());
        assertNull(refresh.authorization());
        assertEquals("old.refresh",
                JsonParser.parseString(refresh.body()).getAsJsonObject().get("refresh_token").getAsString());
        assertEquals("Bearer new.token", server.takeCall().authorization());
        assertEquals(Optional.of("new.token"), sessions.accessToken());
        assertEquals(generation, sessions.generation());
        assertEquals(0, expiredSessions.get());
    }

    @Test
    void requestsThatExpiredTogetherShareOneRefresh() throws Exception {
        server.enqueue(401, JWT_EXPIRED);
        server.enqueue(200, renewedSession());
        server.enqueue(200, "[]");
        client.get("/rest/v1/workout_plans", "old.token");
        server.enqueue(401, JWT_EXPIRED);
        server.enqueue(200, "[]");

        assertEquals(200, client.get("/rest/v1/workouts", "old.token").statusCode());

        for (int i = 0; i < 4; i++) {
            server.takeCall();
        }
        assertEquals("Bearer new.token", server.takeCall().authorization());
        assertNull(server.unexpectedCall());
    }

    @Test
    void refusedRefreshSignsTheUserOut() throws Exception {
        server.enqueue(401, JWT_EXPIRED);
        server.enqueue(400, "{\"error_code\":\"refresh_token_not_found\"}");

        assertEquals(401, client.get("/rest/v1/workout_plans", "old.token").statusCode());

        assertEquals(1, expiredSessions.get());
        server.takeCall();
        server.takeCall();
        assertNull(server.unexpectedCall());
    }

    @Test
    void unreachableAuthKeepsTheSessionForTheNextTry() throws Exception {
        server.enqueue(401, JWT_EXPIRED);
        server.enqueue(503, "");

        assertEquals(401, client.get("/rest/v1/workout_plans", "old.token").statusCode());

        assertEquals(0, expiredSessions.get());
        assertEquals(Optional.of("old.token"), sessions.accessToken());
    }

    @Test
    void tokenFromAnEndedSessionIsNotRenewed() throws Exception {
        sessions.endCurrentSession();
        server.enqueue(401, JWT_EXPIRED);

        assertEquals(401, client.get("/rest/v1/workout_plans", "old.token").statusCode());

        server.takeCall();
        assertNull(server.unexpectedCall());
        assertEquals(0, expiredSessions.get());
    }

    private static String renewedSession() {
        return """
                {"access_token":"new.token","refresh_token":"new.refresh","user":{"id":"%s"}}
                """.formatted(ID);
    }
}
