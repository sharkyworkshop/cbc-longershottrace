package com.sharky.longershottrace;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class TrailServerConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue TRAIL_LIFETIME_MULTIPLIER;
    public static final ModConfigSpec.IntValue BROADCAST_RADIUS_BLOCKS;
    public static final ModConfigSpec.IntValue MAX_LIVE_TRAIL_PARTICLES;
    public static final ModConfigSpec.IntValue MAX_TRAIL_PARTICLES_PER_TICK;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment(
            "CBC Longer Shot Trace server settings.",
            "Controls which CBC smoke trails are broadcast, optional lifetime scaling, and the particle budget."
        ).push("trails");
        TRAIL_LIFETIME_MULTIPLIER = builder
            .comment("Optional multiplier applied to the original TrailSmokeParticleData lifetime before broadcast. 1 (default) keeps the vanilla duration; raise only if you explicitly want puffs to linger longer.")
            .defineInRange("trailLifetimeMultiplier", 1, 1, 32);
        BROADCAST_RADIUS_BLOCKS = builder
            .comment("Players within this distance (blocks) of a puff receive it, even if the projectile entity is not tracked. 0 disables the mod.")
            .defineInRange("broadcastRadiusBlocks", 512, 0, 4096);
        MAX_LIVE_TRAIL_PARTICLES = builder
            .comment("Soft/hard cap on simultaneously live broadcast trail particles per dimension. Acceptance probability falls in the last 10%. 0 disables trails.")
            .defineInRange("maxLiveTrailParticles", 12000, 0, 65535);
        MAX_TRAIL_PARTICLES_PER_TICK = builder
            .comment("Maximum trail particles broadcast per dimension per tick. 0 disables trails.")
            .defineInRange("maxTrailParticlesPerTick", 2000, 0, 65535);
        builder.pop();
        SPEC = builder.build();
    }

    private TrailServerConfig() {
    }
}
