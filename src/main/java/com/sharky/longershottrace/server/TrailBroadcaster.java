package com.sharky.longershottrace.server;

import com.sharky.longershottrace.TrailServerConfig;
import com.sharky.longershottrace.network.TrailBatchPayload;
import com.sharky.longershottrace.network.TrailPoint;
import com.sharky.longershottrace.trail.TrailBudget;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import rbasamoyai.createbigcannons.effects.particles.smoke.TrailSmokeParticleData;

/**
 * Server-side capture and fan-out of CBC trail smoke.
 *
 * <p>Vanilla CBC creates smoke only on clients that track the projectile.
 * Here the server observes each trail emit, scales its lifetime once, and
 * queues it. At the end of the level tick the queue is split into batches and
 * sent to every player in range — no entity or chunk at the puff location is
 * needed on the receiving client.</p>
 */
public final class TrailBroadcaster {
    private static final int RING_SIZE = 65_536;
    private static final Map<ServerLevel, LevelState> STATES = new IdentityHashMap<>();

    private TrailBroadcaster() {
    }

    public static void enqueue(ServerLevel level, TrailSmokeParticleData data,
                               double x, double y, double z,
                               double vx, double vy, double vz) {
        int radius = TrailServerConfig.BROADCAST_RADIUS_BLOCKS.get();
        int multiplier = TrailServerConfig.TRAIL_LIFETIME_MULTIPLIER.get();
        int maxLive = TrailServerConfig.MAX_LIVE_TRAIL_PARTICLES.get();
        int maxPerTick = TrailServerConfig.MAX_TRAIL_PARTICLES_PER_TICK.get();
        if (radius <= 0 || maxLive <= 0 || maxPerTick <= 0) {
            return;
        }

        LevelState state = STATES.computeIfAbsent(level,
            ignored -> new LevelState(new TrailBudget(RING_SIZE, maxLive, maxPerTick)));
        state.budget.beginTick(level.getGameTime());

        long scaledLifetime = (long) data.lifetime() * multiplier;
        int lifetime = (int) Math.max(1L, Math.min(scaledLifetime, TrailPoint.MAX_LIFETIME));
        if (!state.budget.tryAccept(lifetime, level.random.nextDouble())) {
            return;
        }
        state.pending.add(new TrailPoint(
            x, y, z, (float) vx, (float) vy, (float) vz, lifetime
        ));
    }

    public static void flush(ServerLevel level) {
        LevelState state = STATES.get(level);
        if (state == null || state.pending.isEmpty()) {
            return;
        }
        List<TrailPoint> points = state.pending;
        state.pending = new ArrayList<>();

        int radius = TrailServerConfig.BROADCAST_RADIUS_BLOCKS.get();
        if (radius <= 0) {
            return;
        }
        double radiusSqr = (double) radius * radius;
        for (ServerPlayer player : new ArrayList<>(level.players())) {
            List<TrailPoint> inRange = null;
            for (TrailPoint point : points) {
                if (player.distanceToSqr(point.x(), point.y(), point.z()) <= radiusSqr) {
                    if (inRange == null) {
                        inRange = new ArrayList<>();
                    }
                    inRange.add(point);
                }
            }
            if (inRange == null) {
                continue;
            }
            for (TrailBatchPayload batch : TrailBatchPayload.chunked(inRange)) {
                PacketDistributor.sendToPlayer(player, batch);
            }
        }
    }

    public static void forget(ServerLevel level) {
        STATES.remove(level);
    }

    public static void clearAll() {
        STATES.clear();
    }

    private static final class LevelState {
        private final TrailBudget budget;
        private List<TrailPoint> pending = new ArrayList<>();

        private LevelState(TrailBudget budget) {
            this.budget = budget;
        }
    }
}

