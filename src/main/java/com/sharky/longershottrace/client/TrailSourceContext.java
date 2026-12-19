package com.sharky.longershottrace.client;

import net.minecraft.world.entity.Entity;
import rbasamoyai.createbigcannons.munitions.AbstractCannonProjectile;

/**
 * Marks the client-side entity tick whose local CBC smoke emission is replaced
 * by server broadcast. Calls arriving outside that window (for example a
 * client-only virtual projectile) are left alone.
 */
public final class TrailSourceContext {
    private static final ThreadLocal<Entity> CURRENT_ENTITY = new ThreadLocal<>();
    private static volatile boolean broadcastingEnabled;

    private TrailSourceContext() {
    }

    public static void enter(Entity entity) {
        CURRENT_ENTITY.set(entity);
    }

    public static void exit() {
        CURRENT_ENTITY.remove();
    }

    public static void setBroadcastingEnabled(boolean enabled) {
        broadcastingEnabled = enabled;
    }

    /**
     * Suppress local smoke only for CBC-family projectiles while the server has
     * confirmed that it is broadcasting replacements. Other entity types and
     * disabled servers keep their original client-side emission.
     */
    public static boolean shouldSuppress() {
        return broadcastingEnabled && CURRENT_ENTITY.get() instanceof AbstractCannonProjectile;
    }
}
