package ch.zhaw.it.pm3.aipersonaltrainer.model;

import ch.zhaw.it.pm3.aipersonaltrainer.testutils.PoseFrameBuilder;
import ch.zhaw.it.pm3.aipersonaltrainer.testutils.RepCounterTestHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link PushUpRepCounter}.
 *
 * Categories according to the test concept:
 * - Valid Rep: UP (≈10°) → DOWN (≈60°) → UP (≈10°) = 1 Rep
 * - Rejected Rep: insufficient depth → 0 Reps
 * - Multiple Reps: multiple valid repetitions
 * - Reset: counter and internal state are reset correctly
 */
class PushUpRepCounterTest {

    private static final double STRAIGHT_BACK = 180.0;

    private PushUpRepCounter counter;

    @BeforeEach
    void setUp() {
        counter = new PushUpRepCounter();
    }

    // =========================================================
    //  Valid Rep
    // =========================================================

    /**
     * Tests a valid push-up:
     * - Start in UP position (~10° arms straight)
     * - Go DOWN to sufficiently deep position (~60° > MIN_VALID_DEPTH)
     * - Return to UP (~10°)
     *
     * Expected:
     * - exactly 1 counted repetition
     */
    @Test
    void testValidRep() {
        boolean repCompleted;

        // UP: gerade Arme
        repCompleted = counter.processFrame(
                PoseFrameBuilder.createPushUpFrame(10, 10, STRAIGHT_BACK),
                null
        );
        assertFalse(repCompleted, "First UP frame should not count a repetition yet");
        assertEquals(0, counter.getRepCount(), "After first frame, rep count should be 0");

        // DOWN: tief genug gebeugt (> MIN_VALID_DEPTH)
        repCompleted = counter.processFrame(
                PoseFrameBuilder.createPushUpFrame(60, 60, STRAIGHT_BACK),
                null
        );
        assertFalse(repCompleted, "Going down should not complete the repetition");
        assertEquals(0, counter.getRepCount(), "Rep count should remain 0 during downward motion");

        // Wieder UP: Abschluss der Wiederholung
        repCompleted = counter.processFrame(
                PoseFrameBuilder.createPushUpFrame(10, 10, STRAIGHT_BACK),
                null
        );

        assertTrue(repCompleted, "Returning to UP position from sufficient depth should complete the rep");
        assertEquals(1, counter.getRepCount(), "A valid cycle should count as exactly 1 repetition");
    }

    // =========================================================
    //  Rejected Rep (too shallow)
    // =========================================================

    /**
     * Tests a rejected repetition that does not go deep enough.
     * Scenario: UP (~10°) → DOWN (~45° < MIN_VALID_DEPTH=50°) → UP
     * Expected: no counted repetition
     */
    @Test
    void testRejectedRep() {
        boolean repCompleted;

        // UP: Start
        repCompleted = counter.processFrame(
                PoseFrameBuilder.createPushUpFrame(10, 10, STRAIGHT_BACK),
                null
        );
        assertFalse(repCompleted);

        // "DOWN": Winkel über DOWN_THRESHOLD, aber unter MIN_VALID_DEPTH
        repCompleted = counter.processFrame(
                PoseFrameBuilder.createPushUpFrame(30, 30, STRAIGHT_BACK),
                null
        );
        assertFalse(repCompleted, "Not a valid rep, depth is insufficient");

        // Zurück zu UP
        repCompleted = counter.processFrame(
                PoseFrameBuilder.createPushUpFrame(10, 10, STRAIGHT_BACK),
                null
        );

        assertFalse(repCompleted, "A push-up that is too shallow should not be counted as a rep");
        assertEquals(0, counter.getRepCount(), "A rejected rep must not change the rep count");
    }

    // =========================================================
    //  Multiple Reps
    // =========================================================

    /**
     * Tests multiple valid repetitions in sequence.
     * Expects: 3 full cycles -> 3 reps
     */
    @Test
    void testMultipleReps() {
        int targetReps = 3;

        RepCounterTestHelper.simulateMultipleReps(counter, targetReps, "pushup");

        assertEquals(targetReps, counter.getRepCount(),
                "Multiple valid push-ups should be counted correctly");
    }

    // =========================================================
    //  Reset
    // =========================================================

    /**
     * Tests reset functionality:
     * - After some valid reps call reset()
     * - Rep counter should be set to 0
     * - After reset, new reps should again be counted
     */
    @Test
    void testReset() {
        // Erstmal ein paar gültige Wiederholungen simulieren
        RepCounterTestHelper.simulateMultipleReps(counter, 2, "pushup");
        assertTrue(counter.getRepCount() > 0, "Before reset there should be counted reps");

        // Reset auf Anfangszustand
        counter.reset();
        assertEquals(0, counter.getRepCount(), "Reset must set the rep counter to 0");

        // Danach muss wieder eine neue Wiederholung gezählt werden können
        RepCounterTestHelper.simulatePushUpRep(counter);
        assertEquals(1, counter.getRepCount(),
                "After reset a new full cycle should count as 1 repetition");
    }
}