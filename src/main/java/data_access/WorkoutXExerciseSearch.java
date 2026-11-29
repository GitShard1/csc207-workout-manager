package data_access;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import entity.Exercise;
import use_case.plan_common.ExerciseLookupDataAccessInterface;
import use_case.search_exercises.ExerciseLibraryUnavailableException;
import use_case.search_exercises.ExerciseSearchDataAccessInterface;
import use_case.search_exercises.ExerciseSearchQuery;

/**
 * Searches the real WorkoutX exercise library over HTTP. Every search spends one request of the API key's
 * quota, so the app should put a {@link CachingExerciseSearch} in front of it.
 *
 * <p>It also remembers every exercise its searches returned, so {@link #findById(String)} can turn an exercise
 * the user picked back into an {@link Exercise} without spending another request.
 */
public class WorkoutXExerciseSearch implements ExerciseSearchDataAccessInterface, ExerciseLookupDataAccessInterface {

    static final String EXERCISES_URL = "https://api.workoutxapp.com/v1/exercises";
    static final String API_KEY_HEADER = "X-WorkoutX-Key";
    // The most results the free plan returns per request.
    static final int RESULT_LIMIT = 10;
    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final int HTTP_OK = 200;

    private final String apiKey;
    private final Transport transport;
    private final WorkoutXExerciseParser parser = new WorkoutXExerciseParser();
    // Searches run on a background thread while plan use cases may look exercises up, hence a concurrent map.
    // shortcut: forgets everything on exit, so plans saved in an earlier run can't be looked up; add a
    // lookup-by-ID request (1 request each) if that's needed
    private final Map<String, Exercise> exercisesById = new ConcurrentHashMap<>();

    /**
     * Creates a search that sends real requests.
     *
     * @param apiKey the WorkoutX API key; read it from the environment, never from a tracked file
     * @throws IllegalArgumentException if the key is {@code null} or blank
     */
    public WorkoutXExerciseSearch(String apiKey) {
        this(apiKey, realTransport());
    }

    /**
     * Creates a search that sends its requests through {@code transport}. Tests pass a fake transport here, so
     * they spend no requests.
     *
     * @param apiKey    the WorkoutX API key
     * @param transport sends one request and returns the response
     * @throws IllegalArgumentException if the key is {@code null} or blank
     */
    WorkoutXExerciseSearch(String apiKey, Transport transport) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("A WorkoutX API key is required");
        }
        this.apiKey = apiKey;
        this.transport = transport;
    }

    /**
     * Asks WorkoutX for up to {@value #RESULT_LIMIT} exercises matching every part of the query. Parts the query
     * leaves out are not sent, so they don't filter.
     *
     * @param query what to search for
     * @return the matching exercises, in the order WorkoutX sent them; empty if nothing matches
     * @throws ExerciseLibraryUnavailableException if there is no network, the request times out, WorkoutX refuses
     *                                             it (bad key 401/403, quota or rate limit 429, any other non-200),
     *                                             or the response can't be read
     */
    @Override
    public List<Exercise> search(ExerciseSearchQuery query) throws ExerciseLibraryUnavailableException {
        Response response = send(buildRequest(query));
        if (response.statusCode() != HTTP_OK) {
            throw new ExerciseLibraryUnavailableException(describeFailure(response.statusCode()), null);
        }
        List<Exercise> exercises = parse(response.body());
        for (Exercise exercise : exercises) {
            exercisesById.put(exercise.getExerciseID(), exercise);
        }
        return exercises;
    }

    /**
     * Finds an exercise that an earlier search in this run returned. Sends no request.
     *
     * @param exerciseId the exercise's WorkoutX ID, such as "0025"
     * @return the exercise, or {@code null} if no search in this run returned it (including a {@code null} ID)
     */
    @Override
    public Exercise findById(String exerciseId) {
        if (exerciseId == null) {
            return null;
        }
        return exercisesById.get(exerciseId);
    }

    private HttpRequest buildRequest(ExerciseSearchQuery query) {
        List<String> parameters = new ArrayList<>();
        addParameter(parameters, "name", query.name());
        if (query.bodyPart() != null) {
            // UPPER_LEGS -> "upper legs", the spelling WorkoutX filters on
            addParameter(parameters, "bodyPart", query.bodyPart().name().replace('_', ' ').toLowerCase(Locale.ROOT));
        }
        addParameter(parameters, "equipment", query.equipment());
        parameters.add("limit=" + RESULT_LIMIT);

        return HttpRequest.newBuilder(URI.create(EXERCISES_URL + "?" + String.join("&", parameters)))
                .header(API_KEY_HEADER, apiKey)
                .timeout(TIMEOUT)
                .GET()
                .build();
    }

    private static void addParameter(List<String> parameters, String name, String value) {
        if (value != null) {
            // Encoding turns spaces and symbols like & into a form that can't break the URL.
            parameters.add(name + "=" + URLEncoder.encode(value, StandardCharsets.UTF_8));
        }
    }

    private Response send(HttpRequest request) throws ExerciseLibraryUnavailableException {
        try {
            return transport.send(request);
        } catch (IOException e) {
            throw new ExerciseLibraryUnavailableException("Could not reach WorkoutX", e);
        } catch (InterruptedException e) {
            // Keep the thread's interrupted flag set, so whoever cancelled this thread can still see it.
            Thread.currentThread().interrupt();
            throw new ExerciseLibraryUnavailableException("The WorkoutX request was interrupted", e);
        }
    }

    private List<Exercise> parse(String body) throws ExerciseLibraryUnavailableException {
        try {
            return parser.parse(body);
        } catch (RuntimeException e) {
            // Gson and the parser signal a malformed response with several unchecked exception types.
            throw new ExerciseLibraryUnavailableException("WorkoutX sent a response that couldn't be read", e);
        }
    }

    private static String describeFailure(int statusCode) {
        return switch (statusCode) {
            case 401, 403 -> "WorkoutX refused the API key (HTTP " + statusCode + ")";
            case 429 -> "WorkoutX request limit reached (HTTP 429)";
            default -> "WorkoutX answered HTTP " + statusCode;
        };
    }

    private static Transport realTransport() {
        HttpClient client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
        return request -> {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return new Response(response.statusCode(), response.body());
        };
    }

    /** Sends one HTTP request. The real one uses {@link HttpClient}; tests answer with a saved response. */
    @FunctionalInterface
    interface Transport {
        Response send(HttpRequest request) throws IOException, InterruptedException;
    }

    /** The two parts of an HTTP response this class reads. */
    record Response(int statusCode, String body) {
    }
}
