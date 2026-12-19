package com.sharky.longershottrace;

import com.sharky.longershottrace.network.TrailBatchPayload;
import com.sharky.longershottrace.network.TrailStatusPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(LongerShotTrace.MOD_ID)
public final class LongerShotTrace {
    public static final String MOD_ID = "cbc_longershottrace";

    public LongerShotTrace(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, TrailServerConfig.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, TrailClientConfig.SPEC);
        modBus.addListener(LongerShotTrace::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(
            TrailBatchPayload.TYPE,
            TrailBatchPayload.STREAM_CODEC,
            TrailBatchPayload::handle
        );
        event.registrar("1").playToClient(
            TrailStatusPayload.TYPE,
            TrailStatusPayload.STREAM_CODEC,
            TrailStatusPayload::handle
        );
    }
}
