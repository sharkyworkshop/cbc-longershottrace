package com.sharky.longershottrace.client;

/**
 * Marks the client-side entity tick whose local CBC smoke emission is replaced
 * by server broadcast. Calls arriving outside that window (for example a
 * client-only virtual projectile) are left alone.
 */
public final class TrailSourceContext {
    private static final ThreadLocal<Integer> DEPTH = ThreadLocal.withInitial(() -> 0);

    private TrailSourceContext() {
    }

    public static void enter() {
        DEPTH.set(DEPTH.get() + 1);
    }

    public static void exit() {
        int remaining = DEPTH.get() - 1;
        if (remaining <= 0) {
            DEPTH.remove();
        } else {
            DEPTH.set(remaining);
        }
    }

    public static boolean active() {
        return DEPTH.get() > 0;
    }
}

