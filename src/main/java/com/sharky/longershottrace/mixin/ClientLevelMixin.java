package com.sharky.longershottrace.mixin;

import com.sharky.longershottrace.client.TrailSourceContext;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rbasamoyai.createbigcannons.effects.particles.smoke.TrailSmokeParticleData;

@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    /**
     * Drop the near-player local emit inside an entity tick; the server-sourced
     * batch creates the same puff directly in ParticleEngine instead.
     */
    @Inject(
        method = "addAlwaysVisibleParticle(Lnet/minecraft/core/particles/ParticleOptions;ZDDDDDD)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void cbc_longershottrace$dropLocalTrail(ParticleOptions particle, boolean overrideLimiter,
                                                    double x, double y, double z,
                                                    double vx, double vy, double vz,
                                                    CallbackInfo ci) {
        if (TrailSourceContext.shouldSuppress() && particle instanceof TrailSmokeParticleData) {
            ci.cancel();
        }
    }

    @Redirect(
        method = "tickNonPassenger",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;tick()V")
    )
    private void cbc_longershottrace$markEntityTick(Entity entity) {
        TrailSourceContext.enter(entity);
        try {
            entity.tick();
        } finally {
            TrailSourceContext.exit();
        }
    }
}
