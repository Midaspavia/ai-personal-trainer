package ch.zhaw.it.pm3.aipersonaltrainer.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the Landmark class.
 * Tests constructor, getters/setters, and toString method.
 *
 * <p>Landmark is a simple POJO (Plain Old Java Object) with no business logic.
 * It serves as a data container for pose detection coordinates and quality metrics.
 * Test coverage follows the test concept specification with 3 essential tests.</p>
 *
 * @see Landmark
 */
class LandmarkTest {

    // ========== Constructor and Getter Test ==========

    /**
     * Tests that the Landmark constructor correctly initializes all fields.
     * Verifies that all values are stored and retrievable via getters.
     * Tests various value ranges including negative, zero, and boundary values.
     *
     * <p>Expected: All fields accessible via getters match constructor inputs</p>
     */
    @Test
    void testLandmarkCreation() {
        // Test with typical positive values
        Landmark landmark1 = new Landmark(5, 0.5f, 0.7f, -0.3f, 0.95f, 1.0f);

        assertNotNull(landmark1, "Landmark should not be null");
        assertEquals(5, landmark1.getId(), "ID should match constructor input");
        assertEquals(0.5f, landmark1.getX(), 0.0001f, "X coordinate should match");
        assertEquals(0.7f, landmark1.getY(), 0.0001f, "Y coordinate should match");
        assertEquals(-0.3f, landmark1.getZ(), 0.0001f, "Z coordinate should match");
        assertEquals(0.95f, landmark1.getVisibility(), 0.0001f, "Visibility should match");
        assertEquals(1.0f, landmark1.getPresence(), 0.0001f, "Presence should match");

        // Test with negative coordinates (valid in 3D space)
        Landmark landmark2 = new Landmark(0, -1.0f, -2.0f, -3.0f, 0.5f, 0.8f);

        assertEquals(-1.0f, landmark2.getX(), 0.0001f, "Should handle negative X");
        assertEquals(-2.0f, landmark2.getY(), 0.0001f, "Should handle negative Y");
        assertEquals(-3.0f, landmark2.getZ(), 0.0001f, "Should handle negative Z");

        // Test with boundary values (0.0 and 1.0 for visibility/presence)
        Landmark landmarkMin = new Landmark(1, 0f, 0f, 0f, 0.0f, 0.0f);
        Landmark landmarkMax = new Landmark(2, 1f, 1f, 1f, 1.0f, 1.0f);

        assertEquals(0.0f, landmarkMin.getVisibility(), 0.0001f, "Should handle visibility = 0.0");
        assertEquals(0.0f, landmarkMin.getPresence(), 0.0001f, "Should handle presence = 0.0");
        assertEquals(1.0f, landmarkMax.getVisibility(), 0.0001f, "Should handle visibility = 1.0");
        assertEquals(1.0f, landmarkMax.getPresence(), 0.0001f, "Should handle presence = 1.0");
    }

    // ========== Getters and Setters Test ==========

    /**
     * Tests that all setters correctly update fields and getters return updated values.
     * Verifies bidirectional getter/setter functionality for all fields.
     *
     * <p>Expected: Each setter updates its corresponding field, retrievable via getter</p>
     */
    @Test
    void testGettersAndSetters() {
        // Create landmark with initial values
        Landmark landmark = new Landmark(0, 0f, 0f, 0f, 0f, 0f);

        // Test setId/getId
        landmark.setId(25);
        assertEquals(25, landmark.getId(), "setId should update ID");

        // Test setX/getX
        landmark.setX(0.123f);
        assertEquals(0.123f, landmark.getX(), 0.0001f, "setX should update X coordinate");

        // Test setY/getY
        landmark.setY(0.456f);
        assertEquals(0.456f, landmark.getY(), 0.0001f, "setY should update Y coordinate");

        // Test setZ/getZ
        landmark.setZ(0.789f);
        assertEquals(0.789f, landmark.getZ(), 0.0001f, "setZ should update Z coordinate");

        // Test setVisibility/getVisibility
        landmark.setVisibility(0.85f);
        assertEquals(0.85f, landmark.getVisibility(), 0.0001f, "setVisibility should update visibility");

        // Test setPresence/getPresence
        landmark.setPresence(0.92f);
        assertEquals(0.92f, landmark.getPresence(), 0.0001f, "setPresence should update presence");

        // Verify all fields are updated independently
        assertEquals(25, landmark.getId(), "ID should remain updated");
        assertEquals(0.123f, landmark.getX(), 0.0001f, "X should remain updated");
        assertEquals(0.456f, landmark.getY(), 0.0001f, "Y should remain updated");
        assertEquals(0.789f, landmark.getZ(), 0.0001f, "Z should remain updated");
        assertEquals(0.85f, landmark.getVisibility(), 0.0001f, "Visibility should remain updated");
        assertEquals(0.92f, landmark.getPresence(), 0.0001f, "Presence should remain updated");

        // Test setter with negative values
        landmark.setX(-0.5f);
        landmark.setY(-1.0f);
        landmark.setZ(-1.5f);
        assertEquals(-0.5f, landmark.getX(), 0.0001f, "Should handle negative X via setter");
        assertEquals(-1.0f, landmark.getY(), 0.0001f, "Should handle negative Y via setter");
        assertEquals(-1.5f, landmark.getZ(), 0.0001f, "Should handle negative Z via setter");
    }

    // ========== toString Test ==========

    /**
     * Tests the toString method format and content.
     * Verifies that toString returns a properly formatted string with all coordinates.
     * Tests various value ranges to ensure consistent formatting.
     *
     * <p>Expected: toString contains id, x, y, z with proper formatting (3 decimal places)</p>
     */
    @Test
    void testToString() {
        // Test with typical values
        Landmark landmark1 = new Landmark(5, 0.123f, 0.456f, 0.789f, 1.0f, 1.0f);
        String result1 = landmark1.toString();

        assertNotNull(result1, "toString should not return null");
        assertTrue(result1.contains("id=5"), "toString should contain ID");
        assertTrue(result1.contains("x=0.123"), "toString should contain X coordinate");
        assertTrue(result1.contains("y=0.456"), "toString should contain Y coordinate");
        assertTrue(result1.contains("z=0.789"), "toString should contain Z coordinate");

        // Test with negative coordinates
        Landmark landmark2 = new Landmark(0, -0.5f, -1.0f, -1.5f, 0.8f, 0.9f);
        String result2 = landmark2.toString();

        assertTrue(result2.contains("id=0"), "toString should contain ID");
        assertTrue(result2.contains("x=-0.500"), "toString should contain negative X");
        assertTrue(result2.contains("y=-1.000"), "toString should contain negative Y");
        assertTrue(result2.contains("z=-1.500"), "toString should contain negative Z");

        // Test with zero values
        Landmark landmark3 = new Landmark(0, 0f, 0f, 0f, 0f, 0f);
        String result3 = landmark3.toString();

        assertTrue(result3.contains("id=0"), "toString should contain ID");
        assertTrue(result3.contains("x=0.000"), "toString should contain zero X");
        assertTrue(result3.contains("y=0.000"), "toString should contain zero Y");
        assertTrue(result3.contains("z=0.000"), "toString should contain zero Z");

        // Test consistency - calling toString multiple times should return same result
        Landmark landmark4 = new Landmark(3, 0.5f, 0.6f, 0.7f, 1.0f, 1.0f);
        String firstCall = landmark4.toString();
        String secondCall = landmark4.toString();
        assertEquals(firstCall, secondCall, "toString should return consistent results");
    }
}