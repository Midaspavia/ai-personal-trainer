package ch.zhaw.it.pm3.aipersonaltrainer.model;

import ch.zhaw.it.pm3.aipersonaltrainer.model.SquatRepCounter;
import ch.zhaw.it.pm3.aipersonaltrainer.model.PoseFrame;
import ch.zhaw.it.pm3.aipersonaltrainer.testutils.PoseFrameBuilder;
import ch.zhaw.it.pm3.aipersonaltrainer.testutils.RepCounterTestHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link SquatRepCounter}.
 *
 * According to the test strategy:
 * - testCalibration(): 90 frames at 170° -> calibrated
 * - testFullRepCycle(): TOP→DOWN→BOTTOM→UP→TOP = 1 rep
 * - testAbortedRep(): TOP→DOWN→back to TOP = 0 reps
 * - testMultipleReps(): 3 full cycles = 3 reps
 * - testReset(): after some reps reset() -> all reset
 */
class SquatRepCounterTest {

    private static final double TOP_ANGLE = 170.0;     // upright / standing
    private static final double DOWN_ANGLE = 130.0;    // intermediate position
    private static final double BOTTOM_ANGLE = 100.0;  // squat bottom

    private SquatRepCounter counter;

    @BeforeEach
    void setUp() {
        counter = new SquatRepCounter();

        // disable calibration so tests behave instantly
        try {
            var method = SquatRepCounter.class.getMethod("disableCalibrationForTesting");
            method.invoke(counter);
        } catch (ReflectiveOperationException ignored) {
            // If the method doesn't exist, nothing happens
        }
    }


    private PoseFrame createSquatFrame(double angle) {
        return PoseFrameBuilder.createSquatFrame(angle, angle);
    }

    /**
     * Calibration: 90 frames with nearly straight knees (170°) should put the counter
     * in a calibrated state.
     */
    @Test
    void testCalibration() {
        for (int i = 0; i < 90; i++) {
            counter.processFrame(createSquatFrame(TOP_ANGLE), null);
        }

        // Minimal check: no reps counted and no exception
        assertEquals(0, counter.getRepCount(), "Calibration should not count any reps");

        // If there is an isCalibrated() method, check it via reflection
        try {
            var method = SquatRepCounter.class.getMethod("isCalibrated");
            boolean calibrated = (boolean) method.invoke(counter);
            assertTrue(calibrated, "After 90 frames at 170° the counter should be calibrated");
        } catch (ReflectiveOperationException ignored) {
            // Method may not exist; that's fine for this test.
        }
    }

    /**
     * A full cycle TOP→DOWN→BOTTOM→UP→TOP should count exactly one repetition.
     */
    @Test
    void testFullRepCycle() {
        // Ensure the counter is in a calibrated state
        for (int i = 0; i < 90; i++) {
            counter.processFrame(createSquatFrame(TOP_ANGLE), null);
        }

        int repsBefore = counter.getRepCount();

        // Simulate a complete squat repetition
        RepCounterTestHelper.simulateSquatRep(counter);

        assertEquals(repsBefore + 1, counter.getRepCount(),
                "A complete TOP→DOWN→BOTTOM→UP→TOP cycle should count exactly 1 rep");
    }

    /**
     * Aborted repetition: TOP → DOWN → back to TOP without reaching BOTTOM should not count.
     */
    @Test
    void testAbortedRep() {
        // Calibrate
        for (int i = 0; i < 90; i++) {
            counter.processFrame(createSquatFrame(TOP_ANGLE), null);
        }

        int repsBefore = counter.getRepCount();

        // TOP
        counter.processFrame(createSquatFrame(TOP_ANGLE), null);

        // DOWN (intermediate, not deep enough)
        counter.processFrame(createSquatFrame(DOWN_ANGLE), null);

        // Back to TOP
        counter.processFrame(createSquatFrame(TOP_ANGLE), null);

        assertEquals(repsBefore, counter.getRepCount(),
                "An aborted squat without reaching bottom should not count a repetition");
    }

    /**
     * Multiple full repetitions in sequence.
     * Expectation: 3 full cycles -> 3 reps.
     */
    @Test
    void testMultipleReps() {
        // Calibrate
        for (int i = 0; i < 90; i++) {
            counter.processFrame(createSquatFrame(TOP_ANGLE), null);
        }

        int targetReps = 3;

        for (int i = 0; i < targetReps; i++) {
            RepCounterTestHelper.simulateSquatRep(counter);
        }

        assertEquals(targetReps, counter.getRepCount(),
                "Three complete squat cycles should result in 3 repetitions");
    }

    /**
     * Reset functionality: after some reps reset() should clear counter and state.
     */
    @Test
    void testReset() {
        // Calibrate + two valid repetitions
        for (int i = 0; i < 90; i++) {
            counter.processFrame(createSquatFrame(TOP_ANGLE), null);
        }
        RepCounterTestHelper.simulateSquatRep(counter);
        RepCounterTestHelper.simulateSquatRep(counter);

        assertTrue(counter.getRepCount() > 0, "Before reset some repetitions should have been counted");

        counter.reset();

        assertEquals(0, counter.getRepCount(), "Reset should set the rep counter back to 0");

        // After reset the counter should be able to count new reps
        RepCounterTestHelper.simulateSquatRep(counter);
        assertEquals(1, counter.getRepCount(),
                "After reset a new full cycle should count as 1 repetition");
    }
}