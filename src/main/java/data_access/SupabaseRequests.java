package data_access;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.function.Function;

/**
 * Sends a Supabase request and turns a network problem into the calling use case's own exception,
 * so use cases never see HTTP types. Shared by the DAOs (SupabasePlanDao has its own copy, it can move onto this).
 */
final class SupabaseRequests {
    private SupabaseRequests() { }

    /** One call on SupabaseClient, like {@code () -> client.get(path, token)}. */
    interface Request {
        HttpResponse<String> send() throws IOException, InterruptedException;
    }

    /** Sends the request. If it can't reach Supabase, throws whatever unreachable makes from the cause. */
    static <E extends Exception> HttpResponse<String> send(Request request, Function<Exception, E> unreachable)
            throws E {
        try {
            return request.send();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw unreachable.apply(exception);
        } catch (IOException exception) {
            throw unreachable.apply(exception);
        }
    }
}
