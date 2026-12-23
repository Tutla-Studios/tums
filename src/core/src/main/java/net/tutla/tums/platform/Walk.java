package net.tutla.tums.platform;

/** The move effect: a step every tick, from the script's own thread, until it is far or long enough. */
public final class Walk {
    private static final int STEP_MILLIS = 50; // a tick
    private static final int STUCK_STEPS = 20;
    private static final double CLOSE_ENOUGH = 0.05;

    private Walk() {}

    public enum Direction {
        FORWARD(0), RIGHT(90), BACKWARD(180), LEFT(270);

        /** What to add to the yaw to face this way */
        public final int turn;

        Direction(int turn) {
            this.turn = turn;
        }
    }

    /** Something that can walk one way. Called from a script's thread */
    public interface Walker {
        /**
         * Keeps it going for another tick.
         *
         * @param left how many blocks it still has to go
         * @return how many blocks it moved since the last step, 0 for the first
         */
        double step(double left);

        /** How many blocks it still slides on after {@link #stop} */
        default double slide() {
            return 0;
        }

        void stop();
    }

    /** Walks until it went this many blocks or seconds, whichever comes first, or until something is in the way */
    public static void run(Walker walker, double blocks, double seconds) {
        long start = System.nanoTime();
        double gone = 0;
        int stuck = 0;
        try {
            while (true) {
                double moved = walker.step(blocks - gone);
                gone += moved;
                if (blocks - gone - walker.slide() < CLOSE_ENOUGH) return;
                stuck = moved < 0.003 ? stuck + 1 : 0;
                if (blocks != Double.POSITIVE_INFINITY && stuck > STUCK_STEPS) return;
                double left = seconds * 1000 - (System.nanoTime() - start) / 1e6;
                if (left <= 0) return;
                Thread.sleep((long) Math.ceil(Math.min(STEP_MILLIS, left)));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted");
        } finally {
            walker.stop();
        }
    }
}
