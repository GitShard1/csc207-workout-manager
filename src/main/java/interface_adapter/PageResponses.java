package interface_adapter;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.LongSupplier;

/** Collects a page request's presenter updates until its view can publish them on the EDT. */
public final class PageResponses {
    private final LongSupplier sessionGeneration;
    private final BiConsumer<Long, Runnable> runInSession;
    private final ThreadLocal<List<Runnable>> updates = new ThreadLocal<>();

    public PageResponses(LongSupplier sessionGeneration, BiConsumer<Long, Runnable> runInSession) {
        this.sessionGeneration = sessionGeneration;
        this.runInSession = runInSession;
    }

    public long generation() {
        return sessionGeneration.getAsLong();
    }

    public Runnable capture(long generation, Runnable request) {
        final List<Runnable> pending = new ArrayList<>();
        updates.set(pending);
        try {
            runInSession.accept(generation, request);
            return () -> pending.forEach(Runnable::run);
        } finally {
            updates.remove();
        }
    }

    public void publish(Runnable update) {
        final List<Runnable> pending = updates.get();
        if (pending == null) {
            update.run();
        } else {
            pending.add(update);
        }
    }
}
