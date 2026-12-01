package view;

import interface_adapter.ViewManagerModel;
import interface_adapter.PageResponses;

import java.util.function.Consumer;

/**
 * Runs a page's controller calls in the background, one at a time, and ties each call to the visit that started it.
 * Shared by the signed-in pages so they all handle leaving (maybe to log out) the same way:
 * the page is cleared when left, a late result from an earlier visit is dropped, and the page loads again
 * for whoever is there now. Only used on the Swing thread.
 */
final class PageCalls {
    private final Consumer<Boolean> showBusy;
    private final Runnable dropStaleResults;

    private boolean busy;
    private boolean showing;
    private Runnable loadWhenFree;

    // Goes up every time the page is left, so a call from an earlier visit is known to be stale
    private int visit;
    private int busyVisit;

    /**
     * Watches the view manager for this page: onShow runs when the page opens, onLeave when it's left.
     * dropStaleResults should reset the page's view model, it runs after a stale call finishes.
     */
    PageCalls(String viewName, ViewManagerModel viewManagerModel, Consumer<Boolean> showBusy,
              Runnable onShow, Runnable onLeave, Runnable dropStaleResults) {
        this.showBusy = showBusy;
        this.dropStaleResults = dropStaleResults;
        showing = viewName.equals(viewManagerModel.getState());

        viewManagerModel.addPropertyChangeListener(event -> SwingThreads.onEdt(() -> {
            if (viewName.equals(event.getNewValue())) {
                showing = true;
                onShow.run();

            } else if (showing) {
                showing = false;

                // Cleared before the visit changes, so clearing itself still shows
                onLeave.run();
                visit++;
            }
        }));
    }

    boolean isBusy() {
        return busy;
    }

    /** False while a call from an earlier visit (maybe another account) is still out, so its results aren't shown. */
    boolean acceptsResults() {
        return !busyWithStaleCall();
    }

    /** Starts a load now, or as soon as a stale call finishes (instead of being skipped because the page is busy). */
    void load(Runnable startLoad) {
        if (busy) {
            loadWhenFree = startLoad;
            return;
        }

        startLoad.run();
    }

    /** Runs a call off the Swing thread with the page busy. Does nothing if a call is already running. */
    void run(Runnable call, Runnable onFailure) {
        if (busy) {
            return;
        }

        busyVisit = visit;
        setBusy(true);

        SwingThreads.inBackground(call, () -> {
            if (!busyWithStaleCall()) {
                onFailure.run();
            }
        }, this::finish);
    }

    /** Publishes presenter updates only while the page visit and initiating sign-in are current. */
    void run(Runnable call, Runnable onFailure, PageResponses responses) {
        final int currentVisit = visit;
        final long generation = responses.generation();
        run(() -> {
            final Runnable publication = responses.capture(generation, call);
            SwingThreads.onEdt(() -> {
                if (visit == currentVisit && responses.generation() == generation) {
                    publication.run();
                }
            });
        }, () -> {
            if (responses.generation() == generation) {
                onFailure.run();
            }
        });
    }

    private void finish() {
        final boolean stale = busyWithStaleCall();
        setBusy(false);

        // Throw away whatever the stale call left in the view model
        if (stale) {
            dropStaleResults.run();
        }

        if (loadWhenFree != null) {
            final Runnable startLoad = loadWhenFree;
            loadWhenFree = null;
            if (showing) {
                startLoad.run();
            }
        }
    }

    private boolean busyWithStaleCall() {
        return busy && busyVisit != visit;
    }

    private void setBusy(boolean newBusy) {
        busy = newBusy;
        showBusy.accept(newBusy);
    }
}
