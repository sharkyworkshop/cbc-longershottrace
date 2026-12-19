package com.sharky.longershottrace;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class TrailClientConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue DISTANT_HORIZONS_FAR_CLIP_BLOCKS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment(
            "CBC Longer Shot Trace client settings.",
            "These settings only affect this client's camera rendering, not gameplay."
        ).push("client");
        DISTANT_HORIZONS_FAR_CLIP_BLOCKS = builder
            .comment(
                "When Distant Horizons is loaded, raise the camera far clip to at least this many blocks so distant trail particles are not clipped.",
                "Set this to at least the server broadcastRadiusBlocks + 32. Set 0 to leave the far clip untouched.",
                "Has no effect when Distant Horizons is not installed."
            )
            .defineInRange("distantHorizonsFarClipBlocks", 544, 0, 8192);
        builder.pop();
        SPEC = builder.build();
    }

    private TrailClientConfig() {
    }
}

