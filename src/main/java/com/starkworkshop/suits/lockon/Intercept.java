package com.starkworkshop.suits.lockon;

import java.util.OptionalDouble;

/** Lead calculation for a straight, constant-speed bolt against a target moving at constant velocity. */
public final class Intercept {
    private Intercept() {
    }

    /**
     * Returns how many ticks a bolt fired now needs to meet the target, or empty if it can never catch it.
     * The position is relative to the muzzle, the velocity and bolt speed are in blocks per tick.
     */
    public static OptionalDouble time(double px, double py, double pz,
                                      double vx, double vy, double vz, double boltSpeed) {
        // Solve |p + v t| = boltSpeed * t for the smallest positive t.
        double a = vx * vx + vy * vy + vz * vz - boltSpeed * boltSpeed;
        double b = 2 * (px * vx + py * vy + pz * vz);
        double c = px * px + py * py + pz * pz;

        if (Math.abs(a) < 1.0e-9) {
            return b < 0 ? OptionalDouble.of(-c / b) : OptionalDouble.empty();
        }
        double discriminant = b * b - 4 * a * c;
        if (discriminant < 0) {
            return OptionalDouble.empty();
        }
        double root = Math.sqrt(discriminant);
        double first = (-b - root) / (2 * a);
        double second = (-b + root) / (2 * a);
        double best = Math.min(first, second) > 0 ? Math.min(first, second) : Math.max(first, second);
        return best > 0 ? OptionalDouble.of(best) : OptionalDouble.empty();
    }
}
