package net.tutla.tums.tusan.interpreter;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * One run of a script or of one of its event handlers, on a thread of its own. Runs of the same script take turns, in
 * the order their events happened. A run gives up its turn when it is done or starts to wait, or when it takes long,
 * so a slow one never holds up the others for more than a moment.
 */
public final class ScriptRun {
    private static final long TURN_MILLIS = 250;
    private static final long FRESH_NANOS = TimeUnit.MILLISECONDS.toNanos(250);

    /** What the runs of one script share */
    public static final class Script {
        private volatile long actedAt = System.nanoTime();
        private CountDownLatch last = new CountDownLatch(0);

        /** Puts a run in line. Call this in the order the events happen, and {@link #begin} on its own thread */
        public synchronized ScriptRun next() {
            ScriptRun run = new ScriptRun(this, last);
            last = run.done;
            return run;
        }
    }

    // a script that is run from Java, or is still loading, has no others to wait for
    private static final ThreadLocal<ScriptRun> CURRENT = ThreadLocal.withInitial(() -> new Script().next());

    private final Script script;
    private final CountDownLatch before;
    private final CountDownLatch done = new CountDownLatch(1);

    private ScriptRun(Script script, CountDownLatch before) {
        this.script = script;
        this.before = before;
    }

    public void begin() {
        CURRENT.set(this);
        try {
            before.await(TURN_MILLIS, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public void end() {
        done.countDown();
        CURRENT.remove();
    }

    /** This run is going to wait, so the next one can begin */
    public static void waits() {
        CURRENT.get().done.countDown();
    }

    /** This run changed something in the game, or time has passed: what scripts know about it may be old now */
    public static void acted() {
        CURRENT.get().script.actedAt = System.nanoTime();
    }

    /** Whether something that was read then may be different by now */
    public static boolean isOld(long readAt) {
        return readAt - CURRENT.get().script.actedAt < 0 || System.nanoTime() - readAt > FRESH_NANOS;
    }

    /** After each round of a loop, so one that never ends leaves room for other scripts */
    public static void round() {
        if (Thread.currentThread().isVirtual()) Thread.yield();
    }
}
