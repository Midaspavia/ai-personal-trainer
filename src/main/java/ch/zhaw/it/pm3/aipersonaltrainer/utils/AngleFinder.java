package ch.zhaw.it.pm3.aipersonaltrainer.utils;

import ch.zhaw.it.pm3.aipersonaltrainer.model.Landmark;

/**
 * Utility class for computing angles and simple math helpers used
 * by pose evaluation strategies.
 * This implementation is compatible with {@link Landmark}, which
 * stores coordinates as {@code float}. All math is done in
 * {@code double} for precision by casting the floats.
 */
public final class AngleFinder {

    private AngleFinder() {
        // Utility class – do not instantiate
    }

    /**
     * Calculates the 3D angle (in degrees) at landmark B formed by A-B-C.
     * Uses all three coordinates (x, y, z).
     * Example: angle between hip–knee–ankle.
     *
     * @param A first landmark (e.g. hip)
     * @param B middle landmark (vertex, e.g. knee)
     * @param C third landmark (e.g. ankle)
     * @return angle in degrees (0–180)
     * @throws IllegalArgumentException if any landmark is {@code null}
     */
    public static double findAngle(Landmark A, Landmark B, Landmark C) {
        if (A == null || B == null || C == null) {
            throw new IllegalArgumentException("Landmarks must not be null");
        }

        double bax = (double) A.getX() - B.getX();
        double bay = (double) A.getY() - B.getY();
        double baz = (double) A.getZ() - B.getZ();

        double bcx = (double) C.getX() - B.getX();
        double bcy = (double) C.getY() - B.getY();
        double bcz = (double) C.getZ() - B.getZ();

        double dot = bax * bcx + bay * bcy + baz * bcz;
        double magBA = Math.sqrt(bax * bax + bay * bay + baz * baz);
        double magBC = Math.sqrt(bcx * bcx + bcy * bcy + bcz * bcz);

        if (magBA == 0.0 || magBC == 0.0) {
            return 0.0;
        }

        double cosTheta = dot / (magBA * magBC);
        cosTheta = clamp(cosTheta, -1.0, 1.0);
        return Math.toDegrees(Math.acos(cosTheta));
    }

    /**
     * Calculates a 2D angle (in degrees) at landmark B formed by A-B-C,
     * using only x and y.
     *
     * @param A first landmark
     * @param B middle landmark (vertex)
     * @param C third landmark
     * @return angle in degrees (0–180)
     * @throws IllegalArgumentException if any landmark is {@code null}
     */
    public static double findAngle2D(Landmark A, Landmark B, Landmark C) {
        if (A == null || B == null || C == null) {
            throw new IllegalArgumentException("Landmarks must not be null");
        }

        double bax = (double) A.getX() - B.getX();
        double bay = (double) A.getY() - B.getY();

        double bcx = (double) C.getX() - B.getX();
        double bcy = (double) C.getY() - B.getY();

        double dot = bax * bcx + bay * bcy;
        double magBA = Math.sqrt(bax * bax + bay * bay);
        double magBC = Math.sqrt(bcx * bcx + bcy * bcy);

        if (magBA == 0.0 || magBC == 0.0) {
            return 0.0;
        }

        double cosTheta = dot / (magBA * magBC);
        cosTheta = clamp(cosTheta, -1.0, 1.0);
        return Math.toDegrees(Math.acos(cosTheta));
    }

    /**
     * Calculates the angle from vertical (0° = perfectly vertical,
     * 90° = horizontal) given a vector in 2D.
     *
     * @param dx delta x from bottom to top
     * @param dy delta y from bottom to top
     * @return angle in degrees from vertical
     */
    public static double angleFromVertical2D(double dx, double dy) {
        // Vertical means dy dominates; we take atan2(|dx|, |dy|)
        return Math.toDegrees(Math.atan2(Math.abs(dx), Math.abs(dy)));
    }

    /**
     * Linearly interpolates between y0 and y1 for an x in [x0, x1].
     * If x is outside the interval, returns the nearest boundary value.
     *
     * @param x  input value
     * @param x0 start of input range
     * @param x1 end of input range
     * @param y0 value at x0
     * @param y1 value at x1
     * @return interpolated value
     */
    public static double interp(double x, double x0, double x1, double y0, double y1) {
        if (x <= x0) {
            return y0;
        }
        if (x >= x1) {
            return y1;
        }
        double t = (x - x0) / (x1 - x0);
        return y0 + (y1 - y0) * t;
    }

    /**
     * Clamps the given value into [0, 1].
     *
     * @param v value to clamp
     * @return clamped value
     */
    public static double clamp01(double v) {
        if (v < 0.0) {
            return 0.0;
        }
        if (v > 1.0) {
            return 1.0;
        }
        return v;
    }

    /**
     * Clamps {@code value} into the range [min, max].
     *
     * @param value value to clamp
     * @param min   lower bound
     * @param max   upper bound
     * @return clamped value
     */
    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
