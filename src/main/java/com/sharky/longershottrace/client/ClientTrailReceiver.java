package com.sharky.longershottrace.client;

import com.sharky.longershottrace.network.TrailBatchPayload;
import com.sharky.longershottrace.network.TrailPoint;
import com.sharky.longershottrace.trail.TrailBudget;
import net.minecraft.client.Minecraft;
import rbasamoyai.createbigcannons.effects.particles.smoke.TrailSmokeParticleData;

/** Injects server-broadcast puffs into the vanilla particle engine. */
public final class ClientTrailReceiver {
    private static TrailBudget budget;
    private static int budgetLimit = -1;

    private ClientTrailReceiver() {
    }

    public static void receive(TrailBatchPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        int limit = payload.maxLiveTrailParticles();
        if (minecraft.level == null || minecraft.particleEngine == null || limit <= 0) {
            return;
        }
        if (budget == null || budgetLimit != limit) {
            budget = new TrailBudget(TrailPoint.MAX_LIFETIME + 4, limit, Integer.MAX_VALUE);
            budgetLimit = limit;
        }
        budget.beginTick(minecraft.level.getGameTime());
        for (TrailPoint point : payload.points()) {
            int lifetime = Math.max(1, Math.min(point.lifetime(), TrailPoint.MAX_LIFETIME));
            if (budget.tryAccept(lifetime, () -> 0.0)) {
                minecraft.particleEngine.createParticle(
                    new TrailSmokeParticleData(lifetime),
                    point.x(), point.y(), point.z(),
                    point.vx(), point.vy(), point.vz()
                );
            }
        }
    }

    public static void receiveStatus(boolean broadcastingEnabled) {
        TrailSourceContext.setBroadcastingEnabled(broadcastingEnabled);
    }

    public static void reset() {
        budget = null;
        budgetLimit = -1;
        TrailSourceContext.setBroadcastingEnabled(false);
    }
}
