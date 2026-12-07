package ch.zhaw.it.pm3.aipersonaltrainer.utils;

import ch.zhaw.it.pm3.aipersonaltrainer.model.Landmark;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for AngleFinder utility class.
 * Tests all angle calculation and helper methods.
 *
 * <p>AngleFinder provides static utility methods for mathematical calculations
 * used in pose evaluation strategies. It includes angle calculations, interpolation, and clamping.</p>
 * <p>Test coverage follows the test concept specification with enhanced edge case coverage.</p>
 *
 * @see AngleFinder
 */
class AngleFinderTest {

    private static final double DELTA = 0.01; // Tolerance for floating point comparisons

    // ========== 3D Angle Calculation Test ==========

    /**
     * Tests 3D angle calculation with various angle configurations.
     * Verifies correct calculation for right angle (90°), straight line (180°), and acute angle (45°).
     *
     * <p>Expected: angle calculations accurate within DELTA tolerance</p>
     */
    @Test
    void testFindAngle3D() {
        // Test right angle (90 degrees)
        Landmark A1 = new Landmark(0, 0f, 1f, 0f, 1.0f, 1.0f);
        Landmark B1 = new Landmark(1, 0f, 0f, 0f, 1.0f, 1.0f);
        Landmark C1 = new Landmark(2, 1f, 0f, 0f, 1.0f, 1.0f);

        double angle90 = AngleFinder.findAngle(A1, B1, C1);
        assertEquals(90.0, angle90, DELTA, "Should calculate 90° angle");

        // Test straight line (180 degrees) - collinear points
        Landmark A2 = new Landmark(0, -1f, 0f, 0f, 1.0f, 1.0f);
        Landmark B2 = new Landmark(1, 0f, 0f, 0f, 1.0f, 1.0f);
        Landmark C2 = new Landmark(2, 1f, 0f, 0f, 1.0f, 1.0f);

        double angle180 = AngleFinder.findAngle(A2, B2, C2);
        assertEquals(180.0, angle180, DELTA, "Should calculate 180° angle for collinear points");

        // Test acute angle (45 degrees)
        Landmark A3 = new Landmark(0, 0f, 1f, 0f, 1.0f, 1.0f);
        Landmark B3 = new Landmark(1, 0f, 0f, 0f, 1.0f, 1.0f);
        Landmark C3 = new Landmark(2, 1f, 1f, 0f, 1.0f, 1.0f);

        double angle45 = AngleFinder.findAngle(A3, B3, C3);
        assertEquals(45.0, angle45, DELTA, "Should calculate 45° angle");
    }

    // ========== 2D Angle Calculation Test ==========

    /**
     * Tests 2D angle calculation ignoring Z-coordinates.
     * Verifies that Z-coordinates are properly ignored and only X,Y are used.
     *
     * <p>Expected: 90° for right angle, 180° for collinear points, Z-coords ignored</p>
     */
    @Test
    void testFindAngle2D() {
        // Test right angle in 2D (Z should be ignored)
        Landmark A1 = new Landmark(0, 0f, 1f, 5f, 1.0f, 1.0f);
        Landmark B1 = new Landmark(1, 0f, 0f, 5f, 1.0f, 1.0f);
        Landmark C1 = new Landmark(2, 1f, 0f, 5f, 1.0f, 1.0f);

        double angle90 = AngleFinder.findAngle2D(A1, B1, C1);
        assertEquals(90.0, angle90, DELTA, "Should calculate 90° angle in 2D");

        // Test straight line in 2D
        Landmark A2 = new Landmark(0, -1f, 0f, 0f, 1.0f, 1.0f);
        Landmark B2 = new Landmark(1, 0f, 0f, 0f, 1.0f, 1.0f);
        Landmark C2 = new Landmark(2, 1f, 0f, 0f, 1.0f, 1.0f);

        double angle180 = AngleFinder.findAngle2D(A2, B2, C2);
        assertEquals(180.0, angle180, DELTA, "Should calculate 180° angle for collinear points in 2D");
    }

    // ========== Collinear Points Test ==========

    /**
     * Tests angle calculation with collinear points (points on a straight line).
     * Verifies that both 3D and 2D methods correctly identify 180° angles.
     * This is a critical edge case for pose evaluation.
     *
     * <p>Expected: 180° for collinear points in both 3D and 2D</p>
     */
    @Test
    void testFindAngleWithCollinearPoints() {
        // Collinear points on X-axis
        Landmark A = new Landmark(0, -1f, 0f, 0f, 1.0f, 1.0f);
        Landmark B = new Landmark(1, 0f, 0f, 0f, 1.0f, 1.0f);
        Landmark C = new Landmark(2, 1f, 0f, 0f, 1.0f, 1.0f);

        double angle3D = AngleFinder.findAngle(A, B, C);
        double angle2D = AngleFinder.findAngle2D(A, B, C);

        assertEquals(180.0, angle3D, DELTA, "3D angle for collinear points should be 180°");
        assertEquals(180.0, angle2D, DELTA, "2D angle for collinear points should be 180°");

        // Collinear points on Y-axis
        Landmark A2 = new Landmark(0, 0f, -1f, 0f, 1.0f, 1.0f);
        Landmark B2 = new Landmark(1, 0f, 0f, 0f, 1.0f, 1.0f);
        Landmark C2 = new Landmark(2, 0f, 1f, 0f, 1.0f, 1.0f);

        double angleY = AngleFinder.findAngle(A2, B2, C2);
        assertEquals(180.0, angleY, DELTA, "Collinear points on Y-axis should be 180°");
    }

    // ========== NEW: Zero Magnitude Edge Cases ==========

    /**
     * Tests angle calculation when landmarks are at identical positions (zero magnitude).
     * This edge case occurs when two landmarks have the same coordinates,
     * causing magnitude to be zero and potentially causing division by zero.
     *
     * <p>Expected: returns 0.0 to prevent division by zero errors</p>
     */
    @Test
    void testFindAngleWithZeroMagnitude() {
        // Test 3D: when A and B are at the same position (zero magnitude for BA vector)
        Landmark A1 = new Landmark(0, 0.5f, 0.5f, 0.5f, 1.0f, 1.0f);
        Landmark B1 = new Landmark(1, 0.5f, 0.5f, 0.5f, 1.0f, 1.0f); // Same position as A
        Landmark C1 = new Landmark(2, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f);

        double angle3D_BA_zero = AngleFinder.findAngle(A1, B1, C1);
        assertEquals(0.0, angle3D_BA_zero, DELTA,
                "Should return 0.0 when BA magnitude is zero (A and B at same position)");

        // Test 3D: when B and C are at the same position (zero magnitude for BC vector)
        Landmark A2 = new Landmark(0, 0.0f, 0.0f, 0.0f, 1.0f, 1.0f);
        Landmark B2 = new Landmark(1, 0.5f, 0.5f, 0.5f, 1.0f, 1.0f);
        Landmark C2 = new Landmark(2, 0.5f, 0.5f, 0.5f, 1.0f, 1.0f); // Same position as B

        double angle3D_BC_zero = AngleFinder.findAngle(A2, B2, C2);
        assertEquals(0.0, angle3D_BC_zero, DELTA,
                "Should return 0.0 when BC magnitude is zero (B and C at same position)");

        // Test 3D: when all three landmarks are at the same position
        Landmark A3 = new Landmark(0, 0.5f, 0.5f, 0.5f, 1.0f, 1.0f);
        Landmark B3 = new Landmark(1, 0.5f, 0.5f, 0.5f, 1.0f, 1.0f);
        Landmark C3 = new Landmark(2, 0.5f, 0.5f, 0.5f, 1.0f, 1.0f);

        double angle3D_all_same = AngleFinder.findAngle(A3, B3, C3);
        assertEquals(0.0, angle3D_all_same, DELTA,
                "Should return 0.0 when all landmarks are at the same position");

        // Test 2D: when A and B are at the same 2D position (ignoring Z)
        Landmark A4 = new Landmark(0, 0.5f, 0.5f, 0.0f, 1.0f, 1.0f);
        Landmark B4 = new Landmark(1, 0.5f, 0.5f, 9.9f, 1.0f, 1.0f); // Same X,Y, different Z
        Landmark C4 = new Landmark(2, 1.0f, 1.0f, 0.0f, 1.0f, 1.0f);

        double angle2D_BA_zero = AngleFinder.findAngle2D(A4, B4, C4);
        assertEquals(0.0, angle2D_BA_zero, DELTA,
                "Should return 0.0 when BA 2D magnitude is zero (A and B at same X,Y)");

        // Test 2D: when B and C are at the same 2D position
        Landmark A5 = new Landmark(0, 0.0f, 0.0f, 0.0f, 1.0f, 1.0f);
        Landmark B5 = new Landmark(1, 0.5f, 0.5f, 0.0f, 1.0f, 1.0f);
        Landmark C5 = new Landmark(2, 0.5f, 0.5f, 9.9f, 1.0f, 1.0f); // Same X,Y as B

        double angle2D_BC_zero = AngleFinder.findAngle2D(A5, B5, C5);
        assertEquals(0.0, angle2D_BC_zero, DELTA,
                "Should return 0.0 when BC 2D magnitude is zero (B and C at same X,Y)");
    }

    // ========== Null Handling Test ==========

    /**
     * Tests that angle calculation methods throw IllegalArgumentException for null landmarks.
     * Verifies proper error handling for invalid inputs in both 3D and 2D methods.
     *
     * <p>Expected: IllegalArgumentException when any landmark is null</p>
     */
    @Test
    void testFindAngleWithNullLandmarks() {
        Landmark A = new Landmark(0, 0f, 1f, 0f, 1.0f, 1.0f);
        Landmark B = new Landmark(1, 0f, 0f, 0f, 1.0f, 1.0f);

        // Test 3D angle with null landmark
        assertThrows(IllegalArgumentException.class,
                () -> AngleFinder.findAngle(A, B, null),
                "findAngle should throw IllegalArgumentException when landmark is null");

        assertThrows(IllegalArgumentException.class,
                () -> AngleFinder.findAngle(null, B, A),
                "findAngle should throw IllegalArgumentException when first landmark is null");

        // Test 2D angle with null landmark
        assertThrows(IllegalArgumentException.class,
                () -> AngleFinder.findAngle2D(null, A, B),
                "findAngle2D should throw IllegalArgumentException when landmark is null");

        assertThrows(IllegalArgumentException.class,
                () -> AngleFinder.findAngle2D(A, null, B),
                "findAngle2D should throw IllegalArgumentException when middle landmark is null");
    }

    // ========== Angle From Vertical Test ==========

    /**
     * Tests angle calculation from vertical axis.
     * Verifies calculation for vertical (0°), 45° diagonal, and horizontal (90°) lines.
     * Used for torso inclination calculations.
     *
     * <p>Expected: 0° for vertical, 45° for diagonal, 90° for horizontal</p>
     */
    @Test
    void testAngleFromVertical2D() {
        // Test perfectly vertical line (dx=0, dy=1)
        double angleVertical = AngleFinder.angleFromVertical2D(0.0, 1.0);
        assertEquals(0.0, angleVertical, DELTA, "Should calculate 0° for perfectly vertical");

        // Test 45-degree line (dx=1, dy=1)
        double angle45 = AngleFinder.angleFromVertical2D(1.0, 1.0);
        assertEquals(45.0, angle45, DELTA, "Should calculate 45° from vertical");

        // Test horizontal line (dx=1, dy=0)
        double angleHorizontal = AngleFinder.angleFromVertical2D(1.0, 0.0);
        assertEquals(90.0, angleHorizontal, DELTA, "Should calculate 90° for horizontal");

        // Test with negative values (should use absolute values)
        double angleNegative = AngleFinder.angleFromVertical2D(-1.0, 1.0);
        assertEquals(45.0, angleNegative, DELTA, "Should handle negative dx correctly");
    }

    // ========== Interpolation Test ==========

    /**
     * Tests linear interpolation function.
     * Verifies interpolation at midpoint and within the range.
     *
     * <p>Expected: correct linear interpolation between y0 and y1</p>
     */
    @Test
    void testInterpolation() {
        // Test at midpoint (x=0.5)
        double midpoint = AngleFinder.interp(0.5, 0.0, 1.0, 0.0, 10.0);
        assertEquals(5.0, midpoint, DELTA, "Should interpolate to midpoint value");

        // Test at quarter point (x=0.25)
        double quarter = AngleFinder.interp(0.25, 0.0, 1.0, 0.0, 100.0);
        assertEquals(25.0, quarter, DELTA, "Should interpolate correctly at 1/4 point");

        // Test at three-quarter point (x=0.75)
        double threeQuarter = AngleFinder.interp(0.75, 0.0, 1.0, 0.0, 100.0);
        assertEquals(75.0, threeQuarter, DELTA, "Should interpolate correctly at 3/4 point");

        // Test with different ranges
        double customRange = AngleFinder.interp(5.0, 0.0, 10.0, 20.0, 30.0);
        assertEquals(25.0, customRange, DELTA, "Should interpolate in custom range");
    }

    // ========== Interpolation Edge Cases Test ==========

    /**
     * Tests interpolation edge cases: values outside the input range.
     * Verifies that values are clamped to y0 when x <= x0 and y1 when x >= x1.
     *
     * <p>Expected: clamping to boundary values when x is outside [x0, x1]</p>
     */
    @Test
    void testInterpolationEdgeCases() {
        // Test below range (x < x0)
        double belowRange = AngleFinder.interp(-1.0, 0.0, 1.0, 0.0, 10.0);
        assertEquals(0.0, belowRange, DELTA, "Should return y0 when x <= x0");

        double farBelow = AngleFinder.interp(-100.0, 0.0, 1.0, 5.0, 15.0);
        assertEquals(5.0, farBelow, DELTA, "Should clamp to y0 for very low x");

        // Test above range (x > x1)
        double aboveRange = AngleFinder.interp(2.0, 0.0, 1.0, 0.0, 10.0);
        assertEquals(10.0, aboveRange, DELTA, "Should return y1 when x >= x1");

        double farAbove = AngleFinder.interp(100.0, 0.0, 1.0, 5.0, 15.0);
        assertEquals(15.0, farAbove, DELTA, "Should clamp to y1 for very high x");

        // Test at exact boundaries
        double atX0 = AngleFinder.interp(0.0, 0.0, 1.0, 0.0, 10.0);
        assertEquals(0.0, atX0, DELTA, "Should return y0 at x0");

        double atX1 = AngleFinder.interp(1.0, 0.0, 1.0, 0.0, 10.0);
        assertEquals(10.0, atX1, DELTA, "Should return y1 at x1");
    }

    // ========== Clamp [0,1] Test ==========

    /**
     * Tests clamping to [0,1] range.
     * Verifies that values are clamped to 0 when negative, to 1 when > 1, and unchanged within range.
     *
     * <p>Expected: values clamped to [0, 1]</p>
     */
    @Test
    void testClamp01() {
        // Test within range
        assertEquals(0.5, AngleFinder.clamp01(0.5), DELTA, "Should keep value within [0,1]");
        assertEquals(0.25, AngleFinder.clamp01(0.25), DELTA, "Should keep 0.25 as is");
        assertEquals(0.75, AngleFinder.clamp01(0.75), DELTA, "Should keep 0.75 as is");

        // Test below zero
        assertEquals(0.0, AngleFinder.clamp01(-0.5), DELTA, "Should clamp negative values to 0");
        assertEquals(0.0, AngleFinder.clamp01(-100.0), DELTA, "Should clamp large negative to 0");

        // Test above one
        assertEquals(1.0, AngleFinder.clamp01(1.5), DELTA, "Should clamp values > 1 to 1");
        assertEquals(1.0, AngleFinder.clamp01(100.0), DELTA, "Should clamp large values to 1");

        // Test exact boundaries
        assertEquals(0.0, AngleFinder.clamp01(0.0), DELTA, "Should keep 0.0 as is");
        assertEquals(1.0, AngleFinder.clamp01(1.0), DELTA, "Should keep 1.0 as is");
    }

    // ========== Clamp [min,max] Test ==========

    /**
     * Tests clamping to custom [min, max] range.
     * Verifies clamping works with positive, negative, and mixed ranges.
     *
     * <p>Expected: values clamped to [min, max]</p>
     */
    @Test
    void testClamp() {
        // Test within range
        assertEquals(5.0, AngleFinder.clamp(5.0, 0.0, 10.0), DELTA,
                "Should keep value within range");
        assertEquals(7.5, AngleFinder.clamp(7.5, 0.0, 10.0), DELTA,
                "Should keep mid-range value as is");

        // Test below min
        assertEquals(0.0, AngleFinder.clamp(-5.0, 0.0, 10.0), DELTA,
                "Should clamp to minimum");
        assertEquals(0.0, AngleFinder.clamp(-100.0, 0.0, 10.0), DELTA,
                "Should clamp far below to minimum");

        // Test above max
        assertEquals(10.0, AngleFinder.clamp(15.0, 0.0, 10.0), DELTA,
                "Should clamp to maximum");
        assertEquals(10.0, AngleFinder.clamp(100.0, 0.0, 10.0), DELTA,
                "Should clamp far above to maximum");

        // Test exact boundaries
        assertEquals(0.0, AngleFinder.clamp(0.0, 0.0, 10.0), DELTA,
                "Should keep min boundary as is");
        assertEquals(10.0, AngleFinder.clamp(10.0, 0.0, 10.0), DELTA,
                "Should keep max boundary as is");

        // Test with negative range
        assertEquals(-5.0, AngleFinder.clamp(-5.0, -10.0, 0.0), DELTA,
                "Should work with negative ranges");
        assertEquals(-10.0, AngleFinder.clamp(-15.0, -10.0, 0.0), DELTA,
                "Should clamp to negative min");
        assertEquals(0.0, AngleFinder.clamp(5.0, -10.0, 0.0), DELTA,
                "Should clamp to zero in negative range");
    }
}