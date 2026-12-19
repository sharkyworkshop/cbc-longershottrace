package com.sharky.longershottrace.network;

import com.sharky.longershottrace.LongerShotTrace;
import com.sharky.longershottrace.client.ClientTrailReceiver;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Tells the client whether the server is actually broadcasting trails. Local
 * entity-tick smoke is only suppressed while this is true, so disabling the
 * mod on the server falls back to the stock client-side trail instead of
 * deleting it.
 */
public record TrailStatusPayload(boolean broadcastingEnabled) implements CustomPacketPayload {
    public static final Type<TrailStatusPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(LongerShotTrace.MOD_ID, "trail_status"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TrailStatusPayload> STREAM_CODEC =
        StreamCodec.of(
            (buf, payload) -> buf.writeBoolean(payload.broadcastingEnabled()),
            buf -> new TrailStatusPayload(buf.readBoolean())
        );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(TrailStatusPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientTrailReceiver.receiveStatus(payload.broadcastingEnabled()));
    }
}
