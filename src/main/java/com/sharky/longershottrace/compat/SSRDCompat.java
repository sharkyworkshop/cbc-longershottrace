package com.sharky.longershottrace.compat;

import net.neoforged.fml.ModList;

/**
 * Separate Sable Render Distance 2.x replaces the level projection with a
 * ~200k-block far plane and binds DH's depth handling itself. When it is
 * installed we deliberately leave far-plane handling to SSRD.
 */
public final class SSRDCompat {
    private static final String MOD_ID = "ssrd";

    private SSRDCompat() {
    }

    public static boolean isLoaded() {
        return ModList.get() != null && ModList.get().isLoaded(MOD_ID);
    }
}
