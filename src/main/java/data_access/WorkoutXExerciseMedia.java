package data_access;

import use_case.show_exercise_media.ExerciseMediaDataAccessInterface;
import use_case.show_exercise_media.ExerciseMediaUnavailableException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Pattern;

/**
 * Downloads an exercise's animated GIF from WorkoutX. The GIF link needs the API key, so it can't be handed to Swing
 * as a URL; this class sends the key and returns the bytes. Each download spends one request of the key's quota, so
 * the app puts a {@link CachingExerciseMedia} in front of it. The GIF is kept in memory only: WorkoutX's terms don't
 * allow hosting its media.
 */
public class WorkoutXExerciseMedia implements ExerciseMediaDataAccessInterface {

    static final String GIF_URL = "https://api.workoutxapp.com/v1/gifs/";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final int HTTP_OK = 200;
    // WorkoutX IDs are like "0025"; anything else (such as a built-in "bw-crunch") never reaches the URL unchecked
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9]+");

    private final String apiKey;
    private final Transport transport;

    /**
     * Creates a media source that sends real requests.
     *
     * @param apiKey the WorkoutX API key; read it from the environment, never from a tracked file
     * @throws IllegalArgumentException if the key is {@code null} or blank
     */
    public WorkoutXExerciseMedia(String apiKey) {
        this(apiKey, realTransport());
    }

    /**
     * Creates a media source that sends its requests through {@code transport}. Tests pass a fake here.
     *
     * @param apiKey    the WorkoutX API key
     * @param transport sends one request and returns the response
     * @throws IllegalArgumentException if the key is {@code null} or blank
     */
    WorkoutXExerciseMedia(String apiKey, Transport transport) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("A WorkoutX API key is required");
        }
        this.apiKey = apiKey;
        this.transport = transport;
    }

    /**
     * Downloads the exercise's GIF.
     *
     * @param exerciseId the exercise's WorkoutX ID, such as "0025"
     * @return the GIF's bytes
     * @throws ExerciseMediaUnavailableException if the ID isn't a WorkoutX ID, there is no network, or WorkoutX
     *                                           answers anything but 200 (bad key, unknown exercise, quota used up)
     */
    @Override
    public byte[] fetchAnimation(String exerciseId) throws ExerciseMediaUnavailableException {
        if (exerciseId == null || !SAFE_ID.matcher(exerciseId).matches()) {
            throw new ExerciseMediaUnavailableException("Not a WorkoutX exercise ID: " + exerciseId, null);
        }
        final HttpRequest request = HttpRequest.newBuilder(URI.create(GIF_URL + exerciseId + ".gif"))
                .header(WorkoutXExerciseSearch.API_KEY_HEADER, apiKey)
                .timeout(TIMEOUT)
                .GET()
                .build();
        final Response response;
        try {
            response = transport.send(request);
        } catch (IOException e) {
            throw new ExerciseMediaUnavailableException("Could not reach WorkoutX", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ExerciseMediaUnavailableException("The WorkoutX request was interrupted", e);
        }
        if (response.statusCode() != HTTP_OK) {
            throw new ExerciseMediaUnavailableException("WorkoutX answered HTTP " + response.statusCode(), null);
        }
        return response.body();
    }

    private static Transport realTransport() {
        final HttpClient client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
        return request -> {
            final HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            return new Response(response.statusCode(), response.body());
        };
    }

    /** Sends one HTTP request. The real one uses {@link HttpClient}; tests answer with made-up bytes. */
    @FunctionalInterface
    interface Transport {
        Response send(HttpRequest request) throws IOException, InterruptedException;
    }

    /** The two parts of an HTTP response this class reads. */
    record Response(int statusCode, byte[] body) {
    }
}
