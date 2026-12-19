package com.sharky.longershottrace.mixin;

import com.sharky.longershottrace.TrailClientConfig;
import com.sharky.longershottrace.compat.DistantHorizonsCompat;
import com.sharky.longershottrace.compat.SSRDCompat;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "getDepthFar", at = @At("RETURN"), cancellable = true)
    private void cbc_longershottrace$extendFarClipForTrails(CallbackInfoReturnable<Float> cir) {
        int requested = TrailClientConfig.DISTANT_HORIZONS_FAR_CLIP_BLOCKS.get();
        if (requested <= 0 || !DistantHorizonsCompat.isLoaded() || SSRDCompat.isLoaded()) {
            return;
        }
        if (cir.getReturnValueF() < requested) {
            cir.setReturnValue((float) requested);
        }
    }
}
