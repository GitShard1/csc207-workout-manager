package data_access;

import com.google.gson.JsonObject;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;
import java.util.regex.Pattern;

import static data_access.SupabaseJson.object;
import static data_access.SupabaseJson.parse;
import static data_access.SupabaseJson.string;

public final class SupabaseClient {
    private static final String URL_SETTING = "SUPABASE_URL";
    private static final String KEY_SETTING = "SUPABASE_PUBLISHABLE_KEY";
    private static final Pattern PROJECT_URL =
            Pattern.compile("https://[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.supabase\\.co/?");
    private static final Pattern PUBLISHABLE_KEY = Pattern.compile("sb_publishable_[A-Za-z0-9_-]+");
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(8);

    private final URI projectUrl;
    private final String publishableKey;
    private final HttpClient http;
    private final Duration requestTimeout;
    private volatile ExpiredTokenHandler expiredTokens = expiredToken -> Optional.empty();

    public static SupabaseClient fromEnvironment() {
        final Properties defaults = new Properties();
        try (InputStream resource = SupabaseClient.class.getResourceAsStream("/supabase.properties")) {
            if (resource != null) {
                defaults.load(resource);
            }
        } catch (IOException | IllegalArgumentException ignored) {
            throw new ConfigurationException("Cannot load the bundled Supabase settings.");
        }
        return fromConfiguration(System.getenv(), defaults);
    }

    static SupabaseClient fromConfiguration(Map<String, String> environment, Properties defaults) {
        final boolean urlOverridden = environment.containsKey(URL_SETTING);
        final boolean keyOverridden = environment.containsKey(KEY_SETTING);
        if (urlOverridden != keyOverridden) {
            final String missing = urlOverridden ? KEY_SETTING : URL_SETTING;
            throw new ConfigurationException("Set " + missing + " too, or use the bundled Supabase settings.");
        }
        final String url = environment.getOrDefault(URL_SETTING, defaults.getProperty(URL_SETTING, ""));
        final String key = environment.getOrDefault(KEY_SETTING, defaults.getProperty(KEY_SETTING, ""));
        if (!PROJECT_URL.matcher(url).matches()) {
            throw new ConfigurationException("SUPABASE_URL must be an HTTPS Supabase project origin.");
        }
        return new SupabaseClient(URI.create(url), key, CONNECT_TIMEOUT, REQUEST_TIMEOUT);
    }

    SupabaseClient(URI projectUrl, String publishableKey, Duration connectTimeout, Duration requestTimeout) {
        if (!PUBLISHABLE_KEY.matcher(publishableKey).matches()) {
            throw new ConfigurationException("SUPABASE_PUBLISHABLE_KEY must be a Supabase publishable key.");
        }
        this.projectUrl = projectUrl;
        this.publishableKey = publishableKey;
        this.requestTimeout = requestTimeout;
        this.http = HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    /**
     * Swaps an expired access token for a fresh one, so a request can be retried once without the user noticing.
     * The default has none to give, which leaves the expired reply as it is.
     */
    public interface ExpiredTokenHandler {
        /** A token to retry with in place of {@code expiredToken}, or empty if there is none. */
        Optional<String> renewedToken(String expiredToken);
    }

    public void onExpiredToken(ExpiredTokenHandler handler) {
        expiredTokens = Objects.requireNonNull(handler);
    }

    HttpResponse<String> get(String path, String accessToken) throws IOException, InterruptedException {
        return sendAs(accessToken, token -> request(path, token).GET().build());
    }

    HttpResponse<String> delete(String path, String accessToken) throws IOException, InterruptedException {
        return sendAs(accessToken, token -> request(path, token).header("Prefer", "return=minimal").DELETE().build());
    }

    HttpResponse<String> post(String path, JsonObject body, String accessToken)
            throws IOException, InterruptedException {
        if (body == null) {
            return sendAs(accessToken,
                    token -> request(path, token).POST(HttpRequest.BodyPublishers.noBody()).build());
        }
        return sendAs(accessToken, token -> request(path, token).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build());
    }

    /** Same as post, but PUT. Change Password (#22) uses it to update the user. */
    HttpResponse<String> put(String path, JsonObject body, String accessToken)
            throws IOException, InterruptedException {
        return sendAs(accessToken, token -> request(path, token).header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(body.toString())).build());
    }

    /** Same as post, but PATCH, and returns the changed rows so callers can tell whether anything changed. */
    HttpResponse<String> patch(String path, JsonObject body, String accessToken)
            throws IOException, InterruptedException {
        return sendAs(accessToken, token -> request(path, token).header("Content-Type", "application/json")
                .header("Prefer", "return=representation")
                .method("PATCH", HttpRequest.BodyPublishers.ofString(body.toString())).build());
    }

    // Supabase checks the token before running anything, so retrying after an expired-token reply is safe
    private HttpResponse<String> sendAs(String accessToken, Function<String, HttpRequest> build)
            throws IOException, InterruptedException {
        final HttpResponse<String> response = send(build.apply(accessToken));
        if (accessToken == null || !isExpiredToken(response)) {
            return response;
        }
        final Optional<String> renewed = expiredTokens.renewedToken(accessToken);
        return renewed.isPresent() ? send(build.apply(renewed.get())) : response;
    }

    // The database API answers 401 for an expired token, and Auth answers 403 with bad_jwt
    private static boolean isExpiredToken(HttpResponse<String> response) {
        if (response.statusCode() == 401) {
            return true;
        }
        return response.statusCode() == 403 && "bad_jwt".equals(string(object(parse(response.body())), "error_code"));
    }

    private HttpRequest.Builder request(String path, String accessToken) {
        final HttpRequest.Builder request = HttpRequest.newBuilder(projectUrl.resolve(path))
                .header("apikey", publishableKey)
                .header("Accept", "application/json");
        if (accessToken != null) {
            request.header("Authorization", "Bearer " + accessToken);
        }
        return request;
    }

    private HttpResponse<String> send(HttpRequest request) throws IOException, InterruptedException {
        // The deadline covers the entire exchange, including a response body that stalls after headers.
        final var exchange = http.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        try {
            return exchange.get(requestTimeout.toNanos(), TimeUnit.NANOSECONDS);
        } catch (TimeoutException ignored) {
            throw new HttpTimeoutException("Supabase request timed out.");
        } catch (ExecutionException exception) {
            if (exception.getCause() instanceof IOException failure) {
                throw failure;
            }
            throw new IOException("Supabase request failed.");
        } finally {
            exchange.cancel(true);
        }
    }

    public static final class ConfigurationException extends IllegalArgumentException {
        private ConfigurationException(String message) {
            super(message);
        }
    }
}
