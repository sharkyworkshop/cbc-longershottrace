package com.sharky.longershottrace.mixin;

import com.sharky.longershottrace.server.TrailBroadcaster;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rbasamoyai.createbigcannons.effects.particles.smoke.TrailSmokeParticleData;

/**
 * CBC and its addons call Level.addAlwaysVisibleParticle on both logical sides.
 * ServerLevel does not override the method (it is a no-op there), so the server
 * previously discarded its copy. Capture that copy before it disappears.
 */
@Mixin(Level.class)
public abstract class LevelMixin {
    @Inject(
        method = "addAlwaysVisibleParticle(Lnet/minecraft/core/particles/ParticleOptions;ZDDDDDD)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void cbc_longershottrace$captureTrail(ParticleOptions particle, boolean overrideLimiter,
                                                  double x, double y, double z,
                                                  double vx, double vy, double vz,
                                                  CallbackInfo ci) {
        if ((Object) this instanceof ServerLevel serverLevel
            && particle instanceof TrailSmokeParticleData trailData) {
            TrailBroadcaster.enqueue(serverLevel, trailData, x, y, z, vx, vy, vz);
            ci.cancel();
        }
    }
}

