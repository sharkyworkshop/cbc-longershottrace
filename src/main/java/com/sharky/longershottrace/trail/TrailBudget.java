package com.sharky.longershottrace.trail;

import java.util.Arrays;
import java.util.function.DoubleSupplier;

/**
 * Bounds the number of live broadcast trail particles for one server level.
 *
 * <p>The budget is deliberately independent of Minecraft types so its timing and
 * throttling behaviour can be unit tested. Accepted particles are scheduled in a
 * circular expiry table. Once 90% of the budget is live, acceptance probability
 * decreases linearly until no new particles are accepted at the hard cap.</p>
 */
public final class TrailBudget {
    private static final double FULL_ACCEPTANCE_FRACTION = 0.9;

    private final int ringSize;
    private final int maxLive;
    private final int maxPerTick;
    private final int[] expiries;
    private int live;
    private int sentThisTick;
    private long currentTick = Long.MIN_VALUE;
    private long lastProcessedTick = Long.MIN_VALUE;

    public TrailBudget(int ringSize, int maxLive, int maxPerTick) {
        if (ringSize < 4) {
            throw new IllegalArgumentException("ringSize must be at least 4");
        }
        if (maxLive < 0 || maxPerTick < 0) {
            throw new IllegalArgumentException("limits must not be negative");
        }
        this.ringSize = ringSize;
        this.maxLive = maxLive;
        this.maxPerTick = maxPerTick;
        this.expiries = new int[ringSize];
    }

    /**
     * Advances the budget to the given server game time. Calling it repeatedly
     * with the same tick is harmless and does not reset the per-tick counter.
     */
    public void beginTick(long tick) {
        if (currentTick == tick) {
            return;
        }
        if (currentTick == Long.MIN_VALUE || tick <= currentTick) {
            // First call, or game time moved backwards: rebuild from a clean slate.
            Arrays.fill(expiries, 0);
            live = 0;
            sentThisTick = 0;
            currentTick = tick;
            lastProcessedTick = tick;
            return;
        }

        long delta = tick - lastProcessedTick;
        if (delta >= ringSize) {
            Arrays.fill(expiries, 0);
            live = 0;
        } else {
            for (long t = lastProcessedTick + 1; t <= tick; t++) {
                int index = (int) Math.floorMod(t, ringSize);
                live -= expiries[index];
                expiries[index] = 0;
            }
            if (live < 0) {
                live = 0;
            }
        }
        currentTick = tick;
        lastProcessedTick = tick;
        sentThisTick = 0;
    }

    /**
     * Tries to accept one particle. {@code roll} is sampled lazily and only when
     * the budget is inside its soft band, so below 90% utilisation no random
     * number is consumed at all. Callers must not pass the shared level RNG.
     */
    public boolean tryAccept(int lifetime, DoubleSupplier roll) {
        if (currentTick == Long.MIN_VALUE) {
            throw new IllegalStateException("beginTick must be called before tryAccept");
        }
        if (maxLive <= 0 || maxPerTick <= 0 || sentThisTick >= maxPerTick) {
            return false;
        }
        int remaining = maxLive - live;
        if (remaining <= 0) {
            return false;
        }

        double softBand = Math.max(1.0, maxLive * (1.0 - FULL_ACCEPTANCE_FRACTION));
        double probability = Math.min(1.0, remaining / softBand);
        if (probability < 1.0) {
            double value = roll.getAsDouble();
            if (!(value >= 0.0 && value < probability)) {
                return false;
            }
        }

        int ttl = Math.max(1, Math.min(lifetime, ringSize - 2));
        live++;
        sentThisTick++;
        int expiryIndex = (int) Math.floorMod(currentTick + ttl + 1L, ringSize);
        expiries[expiryIndex]++;
        return true;
    }

    public int liveCount() {
        return live;
    }

    public int sentThisTick() {
        return sentThisTick;
    }
}
