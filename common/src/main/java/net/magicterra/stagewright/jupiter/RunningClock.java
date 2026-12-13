package net.magicterra.stagewright.jupiter;

/**
 * Wall-clock time a server has spent running, advanced once a tick: each gap between two ticks counts in full up to
 * {@code longestGap} and as {@code longestGap} beyond it. A game held whole, at a breakpoint or by the system, makes
 * and saves no chunk meanwhile, so a wait judged in real time must not spend the pause.
 */
final class RunningClock {

    private final long longestGap;

    private boolean ticking;

    private long lastTick;

    private long elapsed;

    RunningClock(long longestGap) {
        this.longestGap = longestGap;
    }

    /** Server thread, once a tick: a tick ended at {@code now}, by {@link System#nanoTime()}. */
    void tick(long now) {
        if (ticking) {
            elapsed += Math.min(now - lastTick, longestGap);
        }
        ticking = true;
        lastTick = now;
    }

    /** The server stopped: the time until the next server's first tick counts nothing. */
    void stop() {
        ticking = false;
    }

    /** Nanoseconds run as of the last tick, from an arbitrary origin. */
    long nanos() {
        return elapsed;
    }
}
