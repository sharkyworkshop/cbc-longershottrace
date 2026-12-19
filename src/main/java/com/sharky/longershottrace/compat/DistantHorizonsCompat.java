package com.sharky.longershottrace.compat;

import net.neoforged.fml.ModList;

public final class DistantHorizonsCompat {
    private static final String MOD_ID = "distanthorizons";

    private DistantHorizonsCompat() {
    }

    public static boolean isLoaded() {
        return ModList.get() != null && ModList.get().isLoaded(MOD_ID);
    }
}

