package com.sharky.longershottrace.client;

import com.sharky.longershottrace.network.TrailBatchPayload;
import com.sharky.longershottrace.network.TrailPoint;
import net.minecraft.client.Minecraft;
import rbasamoyai.createbigcannons.effects.particles.smoke.TrailSmokeParticleData;

/** Injects server-broadcast puffs into the vanilla particle engine. */
public final class ClientTrailReceiver {
    private ClientTrailReceiver() {
    }

    public static void receive(TrailBatchPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.particleEngine == null) {
            return;
        }
        for (TrailPoint point : payload.points()) {
            int lifetime = Math.max(1, Math.min(point.lifetime(), TrailPoint.MAX_LIFETIME));
            minecraft.particleEngine.createParticle(
                new TrailSmokeParticleData(lifetime),
                point.x(), point.y(), point.z(),
                point.vx(), point.vy(), point.vz()
            );
        }
    }
}
