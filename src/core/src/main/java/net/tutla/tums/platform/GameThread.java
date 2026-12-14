package net.tutla.tums.platform;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Runs a script's work on the game's own thread, as scripts run on threads where the game must not be touched. */
public final class GameThread {
    private static final int TIMEOUT_SECONDS = 10;

    private GameThread() {}

    /**
     * Runs the action through the executor and waits for it, so effects happen in the order they are written.
     *
     * @throws IllegalArgumentException as the action threw it
     * @throws IllegalStateException    if the action failed any other way, or the game did not get to it in time
     */
    public static void run(Executor thread, Runnable action) {
        CompletableFuture<Void> done = new CompletableFuture<>();
        thread.execute(() -> {
            if (done.isDone()) return; // given up on: do not surprise the script with it later
            try {
                action.run();
                done.complete(null);
            } catch (Throwable t) {
                done.completeExceptionally(t);
            }
        });
        try {
            done.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof IllegalArgumentException wrong) throw wrong;
            throw new IllegalStateException("The game could not do this: " + e.getCause(), e.getCause());
        } catch (TimeoutException e) {
            done.cancel(false);
            throw new IllegalStateException("The game did not respond in " + TIMEOUT_SECONDS + " seconds");
        } catch (InterruptedException e) {
            done.cancel(false);
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted");
        }
    }
}
