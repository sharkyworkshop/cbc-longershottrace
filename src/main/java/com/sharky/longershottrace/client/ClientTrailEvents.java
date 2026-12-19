package com.sharky.longershottrace.client;

import com.sharky.longershottrace.LongerShotTrace;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

@EventBusSubscriber(modid = LongerShotTrace.MOD_ID, value = Dist.CLIENT)
public final class ClientTrailEvents {
    private ClientTrailEvents() {
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientTrailReceiver.reset();
    }
}
