package com.sharky.longershottrace.network;

/**
 * One smoke puff's spawn state. Positions are absolute world coordinates so a
 * client with no loaded chunk or tracked entity at the impact area can still
 * render the trail. Velocities are tiny drift values and fit comfortably in float.
 */
public record TrailPoint(double x, double y, double z, float vx, float vy, float vz, int lifetime) {
    public static final int MAX_LIFETIME = 20_000;

    public TrailPoint {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) {
            throw new IllegalArgumentException("trail position must be finite");
        }
        if (!Float.isFinite(vx) || !Float.isFinite(vy) || !Float.isFinite(vz)) {
            throw new IllegalArgumentException("trail velocity must be finite");
        }
        lifetime = Math.max(1, Math.min(lifetime, MAX_LIFETIME));
    }

    /**
     * Server-side non-throwing factory. Game or addon state can contain NaN or
     * absurd velocities; those must never crash a server tick. It also checks
     * finiteness after narrowing velocities to float.
     */
    public static TrailPoint tryCreate(double x, double y, double z,
                                       double vx, double vy, double vz, int lifetime) {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
            || !Double.isFinite(vx) || !Double.isFinite(vy) || !Double.isFinite(vz)) {
            return null;
        }
        float fvx = (float) vx;
        float fvy = (float) vy;
        float fvz = (float) vz;
        if (!Float.isFinite(fvx) || !Float.isFinite(fvy) || !Float.isFinite(fvz)) {
            return null;
        }
        return new TrailPoint(x, y, z, fvx, fvy, fvz, lifetime);
    }
}
