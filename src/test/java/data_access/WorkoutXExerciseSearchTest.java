package data_access;

import java.io.IOException;
import java.io.InputStream;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import entity.BodyPart;
import entity.Exercise;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import use_case.search_exercises.ExerciseLibraryUnavailableException;
import use_case.search_exercises.ExerciseSearchQuery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkoutXExerciseSearchTest {
    private static final String KEY = "test-key";
    private static final ExerciseSearchQuery CHEST_BARBELL_PRESS =
            new ExerciseSearchQuery("press", BodyPart.CHEST, "barbell");

    // The fake transport records every request and answers with whatever the test chose.
    private final List<HttpRequest> sentRequests = new ArrayList<>();

    private WorkoutXExerciseSearch answering(int statusCode, String body) {
        return new WorkoutXExerciseSearch(KEY, request -> {
            sentRequests.add(request);
            return new WorkoutXExerciseSearch.Response(statusCode, body);
        });
    }

    @Test
    void sendsEveryFilterAndTheKey() throws Exception {
        answering(200, fixture("search-no-results.json")).search(CHEST_BARBELL_PRESS);

        HttpRequest request = sentRequests.get(0);
        assertEquals("https://api.workoutxapp.com/v1/exercises?name=press&bodyPart=chest&equipment=barbell&limit=10",
                request.uri().toString());
        assertEquals("GET", request.method());
        assertEquals(KEY, request.headers().firstValue("X-WorkoutX-Key").orElseThrow());
    }

    @Test
    void leavesOutFiltersTheQueryDoesNotSet() throws Exception {
        answering(200, fixture("search-no-results.json")).search(new ExerciseSearchQuery("bench", null, null));

        assertEquals("https://api.workoutxapp.com/v1/exercises?name=bench&limit=10",
                sentRequests.get(0).uri().toString());
    }

    @Test
    void encodesSpacesAndSymbols() throws Exception {
        answering(200, fixture("search-no-results.json"))
                .search(new ExerciseSearchQuery("curl & press", BodyPart.UPPER_LEGS, null));

        assertEquals("https://api.workoutxapp.com/v1/exercises?name=curl+%26+press&bodyPart=upper+legs&limit=10",
                sentRequests.get(0).uri().toString());
    }

    @Test
    void returnsTheParsedExercises() throws Exception {
        List<Exercise> exercises = answering(200, fixture("search-chest-barbell-press.json"))
                .search(CHEST_BARBELL_PRESS);

        assertEquals(9, exercises.size());
        assertEquals("0025", exercises.get(0).getExerciseID());
        assertEquals("Barbell Bench Press", exercises.get(0).getName());
    }

    @Test
    void noResultsIsAnEmptyListNotAnError() throws Exception {
        assertTrue(answering(200, fixture("search-no-results.json")).search(CHEST_BARBELL_PRESS).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(ints = {401, 403, 429, 500})
    void refusedRequestsMakeTheLibraryUnavailable(int statusCode) throws IOException {
        WorkoutXExerciseSearch search = answering(statusCode, fixture("error-401-missing-key.json"));

        ExerciseLibraryUnavailableException e =
                assertThrows(ExerciseLibraryUnavailableException.class, () -> search.search(CHEST_BARBELL_PRESS));
        assertTrue(e.getMessage().contains(String.valueOf(statusCode)));
    }

    @Test
    void noNetworkMakesTheLibraryUnavailable() {
        IOException offline = new IOException("No route to host");
        WorkoutXExerciseSearch search = new WorkoutXExerciseSearch(KEY, request -> {
            throw offline;
        });

        ExerciseLibraryUnavailableException e =
                assertThrows(ExerciseLibraryUnavailableException.class, () -> search.search(CHEST_BARBELL_PRESS));
        assertSame(offline, e.getCause());
    }

    @Test
    void interruptionKeepsTheThreadInterrupted() {
        WorkoutXExerciseSearch search = new WorkoutXExerciseSearch(KEY, request -> {
            throw new InterruptedException();
        });

        assertThrows(ExerciseLibraryUnavailableException.class, () -> search.search(CHEST_BARBELL_PRESS));
        // interrupted() also clears the flag, so later tests on this thread aren't affected.
        assertTrue(Thread.interrupted());
    }

    @Test
    void unreadableResponseMakesTheLibraryUnavailable() {
        ExerciseLibraryUnavailableException e = assertThrows(ExerciseLibraryUnavailableException.class,
                () -> answering(200, "<html>Service down</html>").search(CHEST_BARBELL_PRESS));
        assertInstanceOf(IllegalArgumentException.class, e.getCause());
    }

    @Test
    void findsExercisesFromEarlierSearchesWithoutARequest() throws Exception {
        WorkoutXExerciseSearch search = answering(200, fixture("search-chest-barbell-press.json"));
        search.search(CHEST_BARBELL_PRESS);

        Exercise found = search.findById("0025");

        assertEquals("Barbell Bench Press", found.getName());
        assertEquals(1, sentRequests.size());
    }

    @Test
    void unknownOrNullIdIsNotFound() throws Exception {
        WorkoutXExerciseSearch search = answering(200, fixture("search-chest-barbell-press.json"));
        assertNull(search.findById("0025"));

        search.search(CHEST_BARBELL_PRESS);

        assertNull(search.findById("9999"));
        assertNull(search.findById(null));
    }

    @Test
    void blankKeyIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new WorkoutXExerciseSearch(" "));
    }

    private static String fixture(String fileName) throws IOException {
        try (InputStream in = WorkoutXExerciseSearchTest.class.getResourceAsStream("/workoutx/" + fileName)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
