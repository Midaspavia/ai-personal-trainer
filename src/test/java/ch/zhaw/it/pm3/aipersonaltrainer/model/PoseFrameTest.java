package ch.zhaw.it.pm3.aipersonaltrainer.model;

import ch.zhaw.it.pm3.aipersonaltrainer.utils.PoseLandmark;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the PoseFrame class.
 * Tests landmark storage, retrieval, filtering, and frame validation.
 *
 * <p>PoseFrame is a data object that provides O(1) landmark lookup via internal HashMap.
 * Test coverage follows the test concept specification with 8 essential tests.</p>
 *
 * @see PoseFrame
 */
class PoseFrameTest {

    private PoseFrame poseFrame;

    /**
     * Sets up test fixtures before each test.
     * Creates a PoseFrame with sample landmarks representing a typical pose detection result.
     */
    @BeforeEach
    void setUp() {
        List<Landmark> landmarks = new ArrayList<>();
        landmarks.add(new Landmark(0, 0.5f, 0.5f, 0.0f, 0.9f, 1.0f));    // Nose
        landmarks.add(new Landmark(11, 0.3f, 0.4f, 0.0f, 0.8f, 1.0f));   // Left shoulder
        landmarks.add(new Landmark(12, 0.7f, 0.4f, 0.0f, 0.85f, 1.0f));  // Right shoulder
        landmarks.add(new Landmark(23, 0.3f, 0.8f, 0.0f, 0.75f, 0.9f));  // Left hip
        landmarks.add(new Landmark(24, 0.7f, 0.8f, 0.0f, 0.8f, 0.95f));  // Right hip

        poseFrame = new PoseFrame(landmarks, 123456789L);
    }

    // ========== Constructor Test ==========

    /**
     * Tests that PoseFrame constructor correctly initializes timestamp and landmarks.
     * Verifies that data is stored and retrievable, including edge case of empty landmarks.
     *
     * <p>Expected: PoseFrame stores timestamp correctly, handles both populated and empty landmark lists</p>
     */
    @Test
    void testPoseFrameCreation() {
        // Test with populated landmarks
        long timestamp = 987654321L;
        List<Landmark> testLandmarks = new ArrayList<>();
        testLandmarks.add(new Landmark(0, 0.1f, 0.2f, 0.3f, 1.0f, 1.0f));

        PoseFrame frame = new PoseFrame(testLandmarks, timestamp);

        assertNotNull(frame, "PoseFrame should not be null");
        assertEquals(timestamp, frame.getTimestamp(), "Timestamp should match constructor input");
        assertEquals(1, frame.getLandmarks().size(), "Should contain 1 landmark");
        assertFalse(frame.isEmpty(), "Frame with landmarks should not be empty");

        // Test with empty landmarks
        PoseFrame emptyFrame = new PoseFrame(new ArrayList<>(), 123L);
        assertNotNull(emptyFrame, "Empty PoseFrame should not be null");
        assertTrue(emptyFrame.isEmpty(), "PoseFrame with empty landmarks should be empty");
        assertEquals(0, emptyFrame.getLandmarks().size(), "Should contain 0 landmarks");
    }

    // ========== GetLandmark by ID Test ==========

    /**
     * Tests getLandmarkById method with O(1) HashMap lookup.
     * Verifies that landmarks can be retrieved by numeric ID, and null is returned for missing IDs.
     *
     * <p>Expected: Valid IDs return landmarks, invalid IDs return null</p>
     */
    @Test
    void testGetLandmarkById() {
        // Test valid ID retrieval
        Landmark nose = poseFrame.getLandmarkById(0);
        assertNotNull(nose, "Landmark with ID 0 (nose) should exist");
        assertEquals(0, nose.getId(), "Landmark ID should be 0");
        assertEquals(0.5f, nose.getX(), 0.0001f, "X coordinate should match");

        Landmark leftShoulder = poseFrame.getLandmarkById(11);
        assertNotNull(leftShoulder, "Landmark with ID 11 (left shoulder) should exist");
        assertEquals(11, leftShoulder.getId(), "Landmark ID should be 11");

        // Test invalid ID retrieval
        Landmark missing = poseFrame.getLandmarkById(99);
        assertNull(missing, "Non-existent landmark should return null");

        Landmark anotherMissing = poseFrame.getLandmarkById(-1);
        assertNull(anotherMissing, "Negative ID should return null");
    }

    // ========== GetLandmark by Enum Test ==========

    /**
     * Tests getLandmark method with PoseLandmark enum.
     * Verifies that enum-based lookup works correctly and returns null for missing landmarks.
     *
     * <p>Expected: Valid enums return landmarks, missing landmarks return null</p>
     */
    @Test
    void testGetLandmarkByEnum() {
        // Test valid enum retrieval
        Landmark nose = poseFrame.getLandmark(PoseLandmark.NOSE);
        assertNotNull(nose, "Should find nose via enum");
        assertEquals(0, nose.getId(), "Nose should have ID 0");

        Landmark leftShoulder = poseFrame.getLandmark(PoseLandmark.LEFT_SHOULDER);
        assertNotNull(leftShoulder, "Should find left shoulder via enum");
        assertEquals(11, leftShoulder.getId(), "Left shoulder should have ID 11");

        // Test missing landmark
        Landmark leftAnkle = poseFrame.getLandmark(PoseLandmark.LEFT_ANKLE);
        assertNull(leftAnkle, "Missing landmark (not in frame) should return null");
    }

    // ========== GetReliableLandmark Test ==========

    /**
     * Tests getReliableLandmark method with visibility and presence thresholds.
     * Verifies that landmarks meeting quality thresholds are returned.
     *
     * <p>Expected: Landmarks with visibility >= minVis AND presence >= minPres are returned</p>
     */
    @Test
    void testGetReliableLandmark() {
        // Test with high-quality landmark (visibility=0.9, presence=1.0)
        Landmark nose = poseFrame.getReliableLandmark(PoseLandmark.NOSE, 0.5f, 0.5f);
        assertNotNull(nose, "High-quality landmark (vis=0.9, pres=1.0) should be returned");
        assertTrue(nose.getVisibility() >= 0.5f, "Visibility should be >= 0.5");
        assertTrue(nose.getPresence() >= 0.5f, "Presence should be >= 0.5");

        // Test with stricter thresholds
        Landmark leftHip = poseFrame.getReliableLandmark(PoseLandmark.LEFT_HIP, 0.7f, 0.85f);
        assertNotNull(leftHip, "Left hip (vis=0.75, pres=0.9) should pass thresholds 0.7/0.85");

        // Test with very strict thresholds that should fail
        Landmark strictNose = poseFrame.getReliableLandmark(PoseLandmark.NOSE, 0.95f, 0.5f);
        assertNull(strictNose, "Nose (vis=0.9) should fail strict threshold of 0.95");
    }

    // ========== GetReliableLandmark with Low Visibility Test ==========

    /**
     * Tests getReliableLandmark method with landmarks below quality thresholds.
     * Verifies that low-quality landmarks are filtered out (return null).
     *
     * <p>Expected: Landmarks with visibility < minVis OR presence < minPres return null</p>
     */
    @Test
    void testGetReliableLandmarkWithLowVisibility() {
        // Create frame with low-quality landmarks
        List<Landmark> lowQualityLandmarks = new ArrayList<>();
        lowQualityLandmarks.add(new Landmark(0, 0.5f, 0.5f, 0.0f, 0.3f, 1.0f));  // Low visibility
        lowQualityLandmarks.add(new Landmark(11, 0.3f, 0.4f, 0.0f, 1.0f, 0.3f)); // Low presence
        lowQualityLandmarks.add(new Landmark(12, 0.7f, 0.4f, 0.0f, 0.2f, 0.2f)); // Both low

        PoseFrame frame = new PoseFrame(lowQualityLandmarks, 123L);

        // Test low visibility landmark
        Landmark nose = frame.getReliableLandmark(PoseLandmark.NOSE, 0.5f, 0.5f);
        assertNull(nose, "Landmark with low visibility (0.3 < 0.5) should return null");

        // Test low presence landmark
        Landmark leftShoulder = frame.getReliableLandmark(PoseLandmark.LEFT_SHOULDER, 0.5f, 0.5f);
        assertNull(leftShoulder, "Landmark with low presence (0.3 < 0.5) should return null");

        // Test landmark with both low
        Landmark rightShoulder = frame.getReliableLandmark(PoseLandmark.RIGHT_SHOULDER, 0.5f, 0.5f);
        assertNull(rightShoulder, "Landmark with both low (vis=0.2, pres=0.2) should return null");
    }

    // ========== isEmpty Test ==========

    /**
     * Tests isEmpty method for detecting empty frames.
     * Verifies that frames with/without landmarks are correctly identified.
     *
     * <p>Expected: isEmpty returns true for null/empty landmark lists, false otherwise</p>
     */
    @Test
    void testIsEmpty() {
        // Test frame with landmarks
        assertFalse(poseFrame.isEmpty(), "Frame with landmarks should not be empty");

        // Test empty frame
        PoseFrame emptyFrame = new PoseFrame(new ArrayList<>(), 123L);
        assertTrue(emptyFrame.isEmpty(), "Frame without landmarks should be empty");

        // Test frame after clearing landmarks
        poseFrame.setLandmarks(new ArrayList<>());
        assertTrue(poseFrame.isEmpty(), "Frame should be empty after clearing landmarks");

        // Test frame with null landmarks
        poseFrame.setLandmarks(null);
        assertTrue(poseFrame.isEmpty(), "Frame with null landmarks should be empty");
    }

    // ========== setLandmarks Test ==========

    /**
     * Tests setLandmarks method and internal map updates.
     * Verifies that updating landmarks correctly rebuilds the internal HashMap for O(1) lookup.
     *
     * <p>Expected: New landmarks replace old ones, map is updated, old landmarks are no longer accessible</p>
     */
    @Test
    void testSetLandmarks() {
        // Verify initial state
        assertNotNull(poseFrame.getLandmarkById(0), "Initial nose landmark should exist");
        assertEquals(5, poseFrame.getLandmarks().size(), "Should have 5 initial landmarks");

        // Update landmarks with new list
        List<Landmark> newLandmarks = new ArrayList<>();
        newLandmarks.add(new Landmark(5, 0.1f, 0.2f, 0.3f, 1.0f, 1.0f));
        newLandmarks.add(new Landmark(10, 0.4f, 0.5f, 0.6f, 1.0f, 1.0f));

        poseFrame.setLandmarks(newLandmarks);

        // Verify new landmarks are accessible
        assertEquals(2, poseFrame.getLandmarks().size(), "Should have 2 landmarks after update");
        assertNotNull(poseFrame.getLandmarkById(5), "New landmark (ID 5) should be retrievable");
        assertNotNull(poseFrame.getLandmarkById(10), "New landmark (ID 10) should be retrievable");

        // Verify old landmarks are gone
        assertNull(poseFrame.getLandmarkById(0), "Old landmark (ID 0) should be removed");
        assertNull(poseFrame.getLandmarkById(11), "Old landmark (ID 11) should be removed");

        // Test setting empty list
        poseFrame.setLandmarks(new ArrayList<>());
        assertTrue(poseFrame.isEmpty(), "Frame should be empty after setting empty list");
        assertEquals(0, poseFrame.getLandmarks().size(), "Should have 0 landmarks");
    }

    // ========== Null Handling Test ==========

    /**
     * Tests that getLandmark throws IllegalArgumentException for null enum.
     * Verifies proper null-safety validation.
     *
     * <p>Expected: IllegalArgumentException when landmark enum is null</p>
     */
    @Test
    void testGetLandmarkWithNull() {
        // Test getLandmark with null enum
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> poseFrame.getLandmark(null),
                "getLandmark should throw IllegalArgumentException for null enum"
        );
        assertTrue(exception.getMessage().contains("must not be null"),
                "Exception message should indicate null is not allowed");

        // Test getReliableLandmark with null enum
        IllegalArgumentException reliableException = assertThrows(
                IllegalArgumentException.class,
                () -> poseFrame.getReliableLandmark(null, 0.5f, 0.5f),
                "getReliableLandmark should throw IllegalArgumentException for null enum"
        );
        assertTrue(reliableException.getMessage().contains("must not be null"),
                "Exception message should indicate null is not allowed");
    }
}