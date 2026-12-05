package data_access;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import entity.BodyPart;
import entity.Exercise;
import entity.ExerciseSet;
import entity.LoggedExercise;
import entity.User;
import entity.Workout;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.account.AuthSession;
import use_case.workout_common.WorkoutStorageUnavailableException;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** SupabaseWorkoutDao against a loopback server: the requests it sends and how it reads the replies. */
final class SupabaseWorkoutDaoTest {
    private static final User OWNER = new User(UUID.randomUUID(), "owner", "Owner");
    private static final UUID OWNER_ID = OWNER.getUserID();
    private static final Exercise BENCH_PRESS = new Exercise("0025", "Barbell Bench Press", "A chest press.",
            BodyPart.CHEST, "Pectorals", List.of("Triceps"), "Barbell", "compound",
            List.of("Lie on the bench.", "Press the bar up."));
    private static final Exercise PULL_UP = new Exercise("0652", "Pull-up", null, BodyPart.BACK, "Lats",
            List.of(), "Body weight", null, List.of());
    private static final Workout PUSH_PULL = new Workout(UUID.randomUUID(), OWNER_ID, UUID.randomUUID(),
            "Push Pull", LocalDate.of(2026, 11, 28), List.of(
                    new LoggedExercise(BENCH_PRESS, List.of(new ExerciseSet(60.0, 8), new ExerciseSet(62.5, 6))),
                    new LoggedExercise(PULL_UP, List.of(new ExerciseSet(0.0, 10)))));
    private static final String WORKOUTS_PATH = "/rest/v1/workouts?select="
            + "id,owner_id,plan_id,plan_name,performed_on,exercises&owner_id=eq.";

    private final InMemorySessionStore sessions = new InMemorySessionStore();
    private LoopbackSupabase server;
    private SupabaseWorkoutDao dao;

    @BeforeEach
    void setUp() throws IOException {
        server = new LoopbackSupabase();
        dao = new SupabaseWorkoutDao(server.client(Duration.ofSeconds(3)), sessions);
        sessions.start(new AuthSession(OWNER_ID, "owner.token", "refresh-token"), OWNER);
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    @Test
    void savesTheWorkoutAsOneRowWithItsSetsCopiedIn() throws Exception {
        server.enqueue(201, "");

        dao.save(PUSH_PULL);

        final LoopbackSupabase.Call call = server.takeCall();
        assertEquals("POST", call.method());
        assertEquals("/rest/v1/workouts", call.path());
        assertEquals("Bearer owner.token", call.authorization());

        final JsonObject body = JsonParser.parseString(call.body()).getAsJsonObject();
        assertEquals(PUSH_PULL.getWorkoutID().toString(), body.get("id").getAsString());
        assertEquals(PUSH_PULL.getPlanID().toString(), body.get("plan_id").getAsString());
        assertEquals("Push Pull", body.get("plan_name").getAsString());
        assertEquals("2026-11-28", body.get("performed_on").getAsString());

        // The database fills in the owner from the session, so the app never sends it
        assertFalse(body.has("owner_id"));

        final JsonArray exercises = body.getAsJsonArray("exercises");
        assertEquals(2, exercises.size());
        final JsonObject bench = exercises.get(0).getAsJsonObject();
        assertEquals("0025", bench.get("exercise_id").getAsString());
        assertEquals("CHEST", bench.get("body_part").getAsString());
        final JsonArray sets = bench.getAsJsonArray("sets");
        assertEquals(2, sets.size());
        assertEquals(62.5, sets.get(1).getAsJsonObject().get("weight").getAsDouble());
        assertEquals(6, sets.get(1).getAsJsonObject().get("reps").getAsInt());
    }

    @Test
    void aSavedWorkoutReadsBackUnchanged() throws Exception {
        server.enqueue(201, "");
        dao.save(PUSH_PULL);
        final JsonObject row = JsonParser.parseString(server.takeCall().body()).getAsJsonObject();
        row.addProperty("owner_id", OWNER_ID.toString());
        server.enqueue(200, "[" + row + "]");

        final Workout loaded = dao.getWorkouts(OWNER_ID).get(0);

        assertEquals(PUSH_PULL.getWorkoutID(), loaded.getWorkoutID());
        assertEquals(OWNER_ID, loaded.getUserOwnerID());
        assertEquals(PUSH_PULL.getPlanID(), loaded.getPlanID());
        assertEquals("Push Pull", loaded.getPlanName());
        assertEquals(LocalDate.of(2026, 11, 28), loaded.getDate());
        assertEquals(2, loaded.getExercises().size());
        for (int i = 0; i < 2; i++) {
            final LoggedExercise expected = PUSH_PULL.getExercises().get(i);
            final LoggedExercise actual = loaded.getExercises().get(i);
            assertEquals(expected.getExercise().getExerciseID(), actual.getExercise().getExerciseID());
            assertEquals(expected.getExercise().getName(), actual.getExercise().getName());
            assertEquals(expected.getExercise().getBodyPart(), actual.getExercise().getBodyPart());
            assertEquals(expected.getExercise().getSecondaryMuscles(), actual.getExercise().getSecondaryMuscles());
            assertEquals(expected.getExercise().getInstructions(), actual.getExercise().getInstructions());
            assertEquals(expected.getCompletedSets().size(), actual.getCompletedSets().size());
            for (int j = 0; j < expected.getCompletedSets().size(); j++) {
                assertEquals(expected.getCompletedSets().get(j).getWeight(),
                        actual.getCompletedSets().get(j).getWeight());
                assertEquals(expected.getCompletedSets().get(j).getReps(),
                        actual.getCompletedSets().get(j).getReps());
            }
        }
    }

    @Test
    void asksForTheOwnersWorkoutsNewestFirst() throws Exception {
        server.enqueue(200, "[]");

        assertTrue(dao.getWorkouts(OWNER_ID).isEmpty());

        final LoopbackSupabase.Call call = server.takeCall();
        assertEquals("GET", call.method());
        assertEquals(WORKOUTS_PATH + OWNER_ID + "&order=performed_on.desc,created_at.desc", call.path());
        assertEquals("Bearer owner.token", call.authorization());
    }

    @Test
    void aRejectedSaveBecomesAStorageFailure() {
        server.enqueue(409, "{\"code\":\"23505\"}");

        assertThrows(WorkoutStorageUnavailableException.class, () -> dao.save(PUSH_PULL));
    }

    @Test
    void aServerErrorWhileLoadingBecomesAStorageFailure() {
        server.enqueue(500, "");

        assertThrows(WorkoutStorageUnavailableException.class, () -> dao.getWorkouts(OWNER_ID));
    }

    @Test
    void notReachingSupabaseBecomesAStorageFailure() {
        server.close();

        assertThrows(WorkoutStorageUnavailableException.class, () -> dao.getWorkouts(OWNER_ID));
        assertThrows(WorkoutStorageUnavailableException.class, () -> dao.save(PUSH_PULL));
    }

    @Test
    void aBrokenStoredRowBecomesAStorageFailure() {
        server.enqueue(200, "[{\"id\":\"" + UUID.randomUUID() + "\",\"owner_id\":\"" + OWNER_ID
                + "\",\"plan_id\":\"" + UUID.randomUUID() + "\",\"plan_name\":\"Push Pull\","
                + "\"performed_on\":\"not a date\",\"exercises\":[]}]");

        assertThrows(WorkoutStorageUnavailableException.class, () -> dao.getWorkouts(OWNER_ID));
    }

    @Test
    void refusesToSaveWithoutASignedInSession() throws Exception {
        sessions.endCurrentSession();

        assertThrows(WorkoutStorageUnavailableException.class, () -> dao.save(PUSH_PULL));
        assertNull(server.unexpectedCall());
    }

    @Test
    void refusesToLoadAnotherAccountsWorkouts() throws Exception {
        assertThrows(WorkoutStorageUnavailableException.class, () -> dao.getWorkouts(UUID.randomUUID()));
        assertNull(server.unexpectedCall());
    }
}
