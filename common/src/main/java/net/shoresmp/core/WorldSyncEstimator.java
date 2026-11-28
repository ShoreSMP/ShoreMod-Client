package net.shoresmp.core;

/**
 * Estimate received world-clock cadence from vanilla server packets.
 * This does not measure server MSPT, diagnose lag, or represent all Folia regions.
 * Use endpoint deltas across several packets to avoid mistaking ordinary jitter for slow ticks.
 */
public final class WorldSyncEstimator {
    private static final int CAPACITY = 9;
    private static final long SECOND = 1_000_000_000L;
    private static final long STALE_AFTER = 6 * SECOND;
    private static final long MIN_SPAN = 3 * SECOND;
    private final long[] ticks = new long[CAPACITY];
    private final long[] arrivals = new long[CAPACITY];
    private int count, next;

    public void clear() {
        count = next = 0;
    }

    public void observe(long tick, long now) {
        if (tick < 0) {
            clear();
            return;
        }
        if (count > 0) {
            int prev = (next + CAPACITY - 1) % CAPACITY;
            long gap = now - arrivals[prev];
            if (tick < ticks[prev] || gap < 0 || gap >= STALE_AFTER) clear();
            else if (tick == ticks[prev]) return; // a duplicate is not a new timing sample
        }
        ticks[next] = tick;
        arrivals[next] = now;
        next = (next + 1) % CAPACITY;
        count = Math.min(CAPACITY, count + 1);
    }

    /** NaN means no fresh, usable estimate. */
    public double ticksPerSecond(long now) {
        if (count < 3) return Double.NaN;
        int first = (next + CAPACITY - count) % CAPACITY;
        int last = (next + CAPACITY - 1) % CAPACITY;
        long age = now - arrivals[last];
        long span = arrivals[last] - arrivals[first];
        if (age < 0 || age >= STALE_AFTER || span < MIN_SPAN) return Double.NaN;
        double speed = (ticks[last] - ticks[first]) * (double) SECOND / span;
        return speed > 0 && speed <= 250 ? speed : Double.NaN;
    }
}
