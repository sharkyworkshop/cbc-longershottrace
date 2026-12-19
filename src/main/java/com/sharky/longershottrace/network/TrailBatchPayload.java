package com.sharky.longershottrace.network;

import com.sharky.longershottrace.LongerShotTrace;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Batched server-to-client trail spawns. One packet carries up to 256 puffs,
 * instead of one packet per puff, which keeps barrages cheap on the network.
 */
public record TrailBatchPayload(List<TrailPoint> points, int maxLiveTrailParticles)
    implements CustomPacketPayload {
    public static final int MAX_BATCH_POINTS = 256;
    public static final Type<TrailBatchPayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(LongerShotTrace.MOD_ID, "trail_batch"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TrailBatchPayload> STREAM_CODEC =
        StreamCodec.of(TrailBatchPayload::encode, TrailBatchPayload::decode);

    public TrailBatchPayload {
        points = List.copyOf(points);
        if (points.size() > MAX_BATCH_POINTS) {
            throw new IllegalArgumentException("trail batch exceeds " + MAX_BATCH_POINTS + " points");
        }
        if (maxLiveTrailParticles < 0 || maxLiveTrailParticles > 65535) {
            throw new IllegalArgumentException("max live trail particles out of range");
        }
    }

    public static List<TrailBatchPayload> chunked(List<TrailPoint> points, int maxLiveTrailParticles) {
        if (points.isEmpty()) {
            return List.of();
        }
        List<TrailBatchPayload> batches = new ArrayList<>((points.size() + MAX_BATCH_POINTS - 1) / MAX_BATCH_POINTS);
        for (int start = 0; start < points.size(); start += MAX_BATCH_POINTS) {
            int end = Math.min(points.size(), start + MAX_BATCH_POINTS);
            batches.add(new TrailBatchPayload(points.subList(start, end), maxLiveTrailParticles));
        }
        return List.copyOf(batches);
    }

    private static void encode(RegistryFriendlyByteBuf buf, TrailBatchPayload payload) {
        buf.writeVarInt(payload.maxLiveTrailParticles());
        buf.writeVarInt(payload.points().size());
        for (TrailPoint point : payload.points()) {
            buf.writeDouble(point.x());
            buf.writeDouble(point.y());
            buf.writeDouble(point.z());
            buf.writeFloat(point.vx());
            buf.writeFloat(point.vy());
            buf.writeFloat(point.vz());
            buf.writeVarInt(point.lifetime());
        }
    }

    private static TrailBatchPayload decode(RegistryFriendlyByteBuf buf) {
        int maxLive = buf.readVarInt();
        if (maxLive < 0 || maxLive > 65535) {
            throw new DecoderException("Invalid max live trail particles: " + maxLive);
        }
        int count = buf.readVarInt();
        if (count < 0 || count > MAX_BATCH_POINTS) {
            throw new DecoderException("Invalid trail batch size: " + count);
        }
        List<TrailPoint> points = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double x = buf.readDouble();
            double y = buf.readDouble();
            double z = buf.readDouble();
            float vx = buf.readFloat();
            float vy = buf.readFloat();
            float vz = buf.readFloat();
            int lifetime = buf.readVarInt();
            if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)
                && Float.isFinite(vx) && Float.isFinite(vy) && Float.isFinite(vz)) {
                points.add(new TrailPoint(x, y, z, vx, vy, vz, lifetime));
            }
        }
        return new TrailBatchPayload(points, maxLive);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Called on the network thread; work is moved to the client thread. */
    public static void handle(TrailBatchPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> com.sharky.longershottrace.client.ClientTrailReceiver.receive(payload));
    }
}
