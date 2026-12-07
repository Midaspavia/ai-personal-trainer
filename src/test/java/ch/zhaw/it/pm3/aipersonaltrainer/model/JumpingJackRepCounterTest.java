package ch.zhaw.it.pm3.aipersonaltrainer.model;

import ch.zhaw.it.pm3.aipersonaltrainer.testutils.PoseFrameBuilder;
import ch.zhaw.it.pm3.aipersonaltrainer.testutils.RepCounterTestHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link JumpingJackRepCounter}.
 *
 * According to the test strategy:
 * - testValidRep(): CLOSED → OPEN → CLOSED = 1 Rep
 * - testIncompleteTransition(): only arms OR only feet move = 0 Reps
 * - testMultipleRepsAndReset(): 3 Reps + Reset combined
 * - Additional tests for getter methods and feedback storage
 */
class JumpingJackRepCounterTest {

    private JumpingJackRepCounter counter;

    @BeforeEach
    void setUp() {
        counter = new JumpingJackRepCounter();
    }

    // Helper values (aligned with strategy/builder typical values)
    private static final double FEET_CLOSED = 0.03;   // very close together
    private static final double FEET_OPEN   = 0.22;   // clearly apart

    private static final double ARMS_DOWN   = 0.12;   // well below head
    private static final double ARMS_UP     = -0.18;  // well above head

    private PoseFrame createClosedFrame() {
        return PoseFrameBuilder.createJumpingJackFrame(
                FEET_CLOSED,
                ARMS_DOWN,
                ARMS_DOWN
        );
    }

    private PoseFrame createOpenFrame() {
        return PoseFrameBuilder.createJumpingJackFrame(
                FEET_OPEN,
                ARMS_UP,
                ARMS_UP
        );
    }

    /**
     * Valid repetition:
     * CLOSED → OPEN → CLOSED = 1 Rep.
     */
    @Test
    void testValidRep() {
        int repsBefore = counter.getRepCount();

        // CLOSED
        counter.processFrame(createClosedFrame(), null);

        // OPEN
        counter.processFrame(createOpenFrame(), null);

        // back to CLOSED → should complete a repetition
        boolean repCompleted = counter.processFrame(createClosedFrame(), null);

        assertTrue(repCompleted, "CLOSED → OPEN → CLOSED should count a valid jumping jack");
        assertEquals(repsBefore + 1, counter.getRepCount(),
                "A complete CLOSED→OPEN→CLOSED cycle must count exactly 1 rep");
    }

    /**
     * Incomplete transition:
     * Only arms OR only feet move → no repetition.
     */
    @Test
    void testIncompleteTransition() {
        // Start with CLOSED
        counter.processFrame(createClosedFrame(), null);
        int repsBefore = counter.getRepCount();

        // Case 1: Only arms go up, feet remain CLOSED
        PoseFrame armsOnlyOpen = PoseFrameBuilder.createJumpingJackFrame(
                FEET_CLOSED, // feet stay closed
                ARMS_UP,     // arms up
                ARMS_UP
        );

        counter.processFrame(armsOnlyOpen, null);
        counter.processFrame(createClosedFrame(), null);

        assertEquals(repsBefore, counter.getRepCount(),
                "Arm-only movement without foot movement should not count a rep");

        // Case 2: Only feet go open, arms remain down
        counter.processFrame(createClosedFrame(), null);
        repsBefore = counter.getRepCount();

        PoseFrame feetOnlyOpen = PoseFrameBuilder.createJumpingJackFrame(
                FEET_OPEN,   // feet wide apart
                ARMS_DOWN,   // arms remain down
                ARMS_DOWN
        );

        counter.processFrame(feetOnlyOpen, null);
        counter.processFrame(createClosedFrame(), null);

        assertEquals(repsBefore, counter.getRepCount(),
                "Foot-only movement without arm movement should not count a rep");
    }

    /**
     * Multiple repetitions and reset:
     * - 3 valid reps → counter = 3
     * - reset() → counter = 0
     * - one more valid rep → counter = 1
     */
    @Test
    void testMultipleRepsAndReset() {
        int targetReps = 3;

        for (int i = 0; i < targetReps; i++) {
            RepCounterTestHelper.simulateJumpingJackRep(counter);
        }

        assertEquals(targetReps, counter.getRepCount(),
                "Three full jumping-jack reps should be counted as 3");

        counter.reset();
        assertEquals(0, counter.getRepCount(), "Reset must set the rep counter to 0");

        // After reset another valid rep
        RepCounterTestHelper.simulateJumpingJackRep(counter);
        assertEquals(1, counter.getRepCount(),
                "After reset a new full jumping jack should count as 1 rep");
    }

    // ========== NEW TESTS ==========

    /**
     * Tests getStateDescription() returns correct descriptions for different states.
     * Verifies that state descriptions change as the counter progresses through states.
     */
    @Test
    void testGetStateDescription() {
        // Initial state should be CLOSED
        String initialState = counter.getStateDescription();
        assertNotNull(initialState, "State description should not be null");
        assertTrue(initialState.toLowerCase().contains("arms down") ||
                        initialState.toLowerCase().contains("feet together") ||
                        initialState.toLowerCase().contains("closed"),
                "Initial state should indicate closed position, was: " + initialState);

        // After opening, state should be OPEN
        counter.processFrame(createClosedFrame(), null);
        counter.processFrame(createOpenFrame(), null);

        String openState = counter.getStateDescription();
        assertNotNull(openState, "State description should not be null in OPEN state");
        assertTrue(openState.toLowerCase().contains("arms up") ||
                        openState.toLowerCase().contains("feet wide") ||
                        openState.toLowerCase().contains("open"),
                "State should indicate open position, was: " + openState);

        // After closing, state should be CLOSED again
        counter.processFrame(createClosedFrame(), null);

        String closedAgainState = counter.getStateDescription();
        assertNotNull(closedAgainState, "State description should not be null after closing");
        assertTrue(closedAgainState.toLowerCase().contains("arms down") ||
                        closedAgainState.toLowerCase().contains("feet together") ||
                        closedAgainState.toLowerCase().contains("closed"),
                "State should indicate closed position again, was: " + closedAgainState);
    }

    /**
     * Tests getLastRepFeedback() before and after repetitions.
     * Verifies that feedback is properly stored and retrieved.
     */
    @Test
    void testGetLastRepFeedback() {
        // Before any reps, should return null
        assertNull(counter.getLastRepFeedback(),
                "Last rep feedback should be null when no reps completed");

        // Create a mock feedback
        Feedback feedback1 = new Feedback(new LinkedHashMap<>(), "Good form", 0.8);

        // Complete a rep with feedback
        counter.processFrame(createClosedFrame(), null);
        counter.processFrame(createOpenFrame(), null);
        counter.processFrame(createClosedFrame(), feedback1);

        // Should now return the feedback
        Feedback lastFeedback = counter.getLastRepFeedback();
        assertNotNull(lastFeedback, "Last rep feedback should not be null after completing a rep");
        assertEquals(feedback1, lastFeedback, "Should return the feedback from the last rep");

        // Complete another rep with different feedback
        Feedback feedback2 = new Feedback(new LinkedHashMap<>(), "Excellent", 0.95);
        counter.processFrame(createOpenFrame(), null);
        counter.processFrame(createClosedFrame(), feedback2);

        // Should return the most recent feedback
        Feedback lastFeedback2 = counter.getLastRepFeedback();
        assertNotNull(lastFeedback2, "Last rep feedback should be updated");
        assertEquals(feedback2, lastFeedback2, "Should return the most recent feedback");
    }

    /**
     * Tests getAllRepFeedbacks() returns all stored feedback.
     * Verifies that all feedback from completed reps is collected.
     */
    @Test
    void testGetAllRepFeedbacks() {
        // Initially should be empty
        List<Feedback> initialFeedbacks = counter.getAllRepFeedbacks();
        assertNotNull(initialFeedbacks, "Feedback list should not be null");
        assertTrue(initialFeedbacks.isEmpty(), "Feedback list should be empty initially");

        // Complete multiple reps with feedback
        Feedback feedback1 = new Feedback(new LinkedHashMap<>(), "Rep 1", 0.7);
        Feedback feedback2 = new Feedback(new LinkedHashMap<>(), "Rep 2", 0.8);
        Feedback feedback3 = new Feedback(new LinkedHashMap<>(), "Rep 3", 0.9);

        // Rep 1
        counter.processFrame(createClosedFrame(), null);
        counter.processFrame(createOpenFrame(), null);
        counter.processFrame(createClosedFrame(), feedback1);

        // Rep 2
        counter.processFrame(createOpenFrame(), null);
        counter.processFrame(createClosedFrame(), feedback2);

        // Rep 3
        counter.processFrame(createOpenFrame(), null);
        counter.processFrame(createClosedFrame(), feedback3);

        // Get all feedbacks
        List<Feedback> allFeedbacks = counter.getAllRepFeedbacks();
        assertNotNull(allFeedbacks, "Feedback list should not be null");
        assertEquals(3, allFeedbacks.size(), "Should have feedback for all 3 reps");

        // Verify order and content
        assertEquals(feedback1, allFeedbacks.get(0), "First feedback should match");
        assertEquals(feedback2, allFeedbacks.get(1), "Second feedback should match");
        assertEquals(feedback3, allFeedbacks.get(2), "Third feedback should match");

        // Verify list is a copy (modifications don't affect internal state)
        allFeedbacks.clear();
        assertEquals(3, counter.getAllRepFeedbacks().size(),
                "Internal feedback list should not be affected by external modifications");
    }

    /**
     * Tests that feedback is properly stored when null feedback is passed.
     * Verifies that passing null feedback doesn't cause errors.
     */
    @Test
    void testFeedbackStorageWithNullFeedback() {
        // Complete a rep with null feedback
        counter.processFrame(createClosedFrame(), null);
        counter.processFrame(createOpenFrame(), null);
        counter.processFrame(createClosedFrame(), null);

        // Rep should be counted
        assertEquals(1, counter.getRepCount(), "Rep should be counted even with null feedback");

        // But no feedback should be stored
        assertNull(counter.getLastRepFeedback(),
                "Last rep feedback should be null when null feedback was passed");
        assertTrue(counter.getAllRepFeedbacks().isEmpty(),
                "Feedback list should be empty when only null feedbacks were passed");
    }

    /**
     * Tests that reset() clears all feedback in addition to rep count.
     * Verifies complete state reset including stored feedback.
     */
    @Test
    void testResetClearsFeedback() {
        // Complete a rep with feedback
        Feedback feedback = new Feedback(new LinkedHashMap<>(), "Test", 0.8);
        counter.processFrame(createClosedFrame(), null);
        counter.processFrame(createOpenFrame(), null);
        counter.processFrame(createClosedFrame(), feedback);

        // Verify feedback is stored
        assertNotNull(counter.getLastRepFeedback(), "Feedback should be stored before reset");
        assertEquals(1, counter.getAllRepFeedbacks().size(),
                "Should have one feedback before reset");

        // Reset
        counter.reset();

        // Verify all feedback is cleared
        assertNull(counter.getLastRepFeedback(),
                "Last rep feedback should be null after reset");
        assertTrue(counter.getAllRepFeedbacks().isEmpty(),
                "All feedbacks should be cleared after reset");
        assertEquals(0, counter.getRepCount(), "Rep count should be 0 after reset");
    }
}