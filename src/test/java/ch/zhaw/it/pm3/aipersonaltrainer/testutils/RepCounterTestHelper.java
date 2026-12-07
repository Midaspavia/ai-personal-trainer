package ch.zhaw.it.pm3.aipersonaltrainer.testutils;

import ch.zhaw.it.pm3.aipersonaltrainer.model.*;

/**
 * Test utility class for simulating exercise repetitions in RepCounter tests.
 * Provides methods to simulate complete rep cycles with realistic angle progressions.
 */
public class RepCounterTestHelper {

    /**
     * Simulates a complete squat repetition cycle.
     * Progression: TOP (170°) → DOWN (160°, 145°, 130°) → BOTTOM (120°)
     *              → UP (130°, 145°, 160°) → TOP (170°)
     *
     * @param counter the SquatRepCounter to process frames through
     */
    public static void simulateSquatRep(SquatRepCounter counter) {
        // Create simple feedback for testing
        Feedback feedback = new Feedback("Good form", 0.8);

        // Going down
        counter.processFrame(PoseFrameBuilder.createSquatFrame(170, 170), feedback);
        counter.processFrame(PoseFrameBuilder.createSquatFrame(160, 160), feedback);
        counter.processFrame(PoseFrameBuilder.createSquatFrame(145, 145), feedback);
        counter.processFrame(PoseFrameBuilder.createSquatFrame(130, 130), feedback);
        counter.processFrame(PoseFrameBuilder.createSquatFrame(120, 120), feedback);

        // Going up
        counter.processFrame(PoseFrameBuilder.createSquatFrame(130, 130), feedback);
        counter.processFrame(PoseFrameBuilder.createSquatFrame(145, 145), feedback);
        counter.processFrame(PoseFrameBuilder.createSquatFrame(160, 160), feedback);
        counter.processFrame(PoseFrameBuilder.createSquatFrame(170, 170), feedback);
    }

    /**
     * Simulates calibration phase for squat counter.
     * Requires 90 frames (3 seconds at 30 fps) with standing position.
     *
     * @param counter the SquatRepCounter to calibrate
     */
    public static void calibrateSquatCounter(SquatRepCounter counter) {
        Feedback feedback = new Feedback("Standing", 1.0);

        // 90 frames with standing position (170°)
        for (int i = 0; i < 90; i++) {
            counter.processFrame(PoseFrameBuilder.createSquatFrame(170, 170), feedback);
        }
    }

    /**
     * Simulates an aborted squat repetition (goes down but returns to top without reaching bottom).
     * Progression: TOP → DOWN (160°, 145°) → back to TOP (160°, 170°)
     *
     * @param counter the SquatRepCounter to process frames through
     */
    public static void simulateAbortedSquatRep(SquatRepCounter counter) {
        Feedback feedback = new Feedback("Incomplete", 0.5);

        // Start going down
        counter.processFrame(PoseFrameBuilder.createSquatFrame(170, 170), feedback);
        counter.processFrame(PoseFrameBuilder.createSquatFrame(160, 160), feedback);
        counter.processFrame(PoseFrameBuilder.createSquatFrame(145, 145), feedback);

        // Abort and go back up without reaching bottom
        counter.processFrame(PoseFrameBuilder.createSquatFrame(160, 160), feedback);
        counter.processFrame(PoseFrameBuilder.createSquatFrame(170, 170), feedback);
    }

    /**
     * Simulates a complete push-up repetition cycle.
     * Progression: UP (10°) → DOWN (20°, 40°, 60°) → UP (40°, 20°, 10°)
     *
     * @param counter the PushUpRepCounter to process frames through
     */
    public static void simulatePushUpRep(PushUpRepCounter counter) {
        Feedback feedback = new Feedback("Good form", 0.8);
        double straightBack = 180.0;

        // Going down
        counter.processFrame(PoseFrameBuilder.createPushUpFrame(10, 10, straightBack), feedback);
        counter.processFrame(PoseFrameBuilder.createPushUpFrame(20, 20, straightBack), feedback);
        counter.processFrame(PoseFrameBuilder.createPushUpFrame(40, 40, straightBack), feedback);
        counter.processFrame(PoseFrameBuilder.createPushUpFrame(60, 60, straightBack), feedback);

        // Going up
        counter.processFrame(PoseFrameBuilder.createPushUpFrame(40, 40, straightBack), feedback);
        counter.processFrame(PoseFrameBuilder.createPushUpFrame(20, 20, straightBack), feedback);
        counter.processFrame(PoseFrameBuilder.createPushUpFrame(10, 10, straightBack), feedback);
    }

    /**
     * Simulates a shallow push-up that should be rejected (doesn't reach minimum depth).
     * Progression: UP (10°) → DOWN (35°) → UP (10°)
     *
     * @param counter the PushUpRepCounter to process frames through
     */
    public static void simulateRejectedPushUpRep(PushUpRepCounter counter) {
        Feedback feedback = new Feedback("Too shallow", 0.3);
        double straightBack = 180.0;

        // Going down but not deep enough (< 50° required)
        counter.processFrame(PoseFrameBuilder.createPushUpFrame(10, 10, straightBack), feedback);
        counter.processFrame(PoseFrameBuilder.createPushUpFrame(20, 20, straightBack), feedback);
        counter.processFrame(PoseFrameBuilder.createPushUpFrame(35, 35, straightBack), feedback);

        // Going back up
        counter.processFrame(PoseFrameBuilder.createPushUpFrame(20, 20, straightBack), feedback);
        counter.processFrame(PoseFrameBuilder.createPushUpFrame(10, 10, straightBack), feedback);
    }

    /**
     * Simulates a complete jumping jack repetition cycle.
     * Progression: CLOSED (feet together, arms down) → OPEN (feet wide, arms up) → CLOSED
     *
     * @param counter the JumpingJackRepCounter to process frames through
     */
    public static void simulateJumpingJackRep(JumpingJackRepCounter counter) {
        Feedback feedback = new Feedback("Good form", 0.9);

        // Closed position: feet together (0.05), arms down (0.1)
        counter.processFrame(
                PoseFrameBuilder.createJumpingJackFrame(0.05, 0.1, 0.1),
                feedback
        );

        // Transition to open
        counter.processFrame(
                PoseFrameBuilder.createJumpingJackFrame(0.12, 0.0, 0.0),
                feedback
        );

        // Open position: feet wide (0.20), arms up (-0.05)
        counter.processFrame(
                PoseFrameBuilder.createJumpingJackFrame(0.20, -0.05, -0.05),
                feedback
        );

        // Transition back to closed
        counter.processFrame(
                PoseFrameBuilder.createJumpingJackFrame(0.12, 0.0, 0.0),
                feedback
        );

        // Back to closed position
        counter.processFrame(
                PoseFrameBuilder.createJumpingJackFrame(0.05, 0.1, 0.1),
                feedback
        );
    }

    /**
     * Simulates an incomplete jumping jack transition (only arms OR only legs move).
     * Should not count as a complete rep.
     *
     * @param counter the JumpingJackRepCounter to process frames through
     */
    public static void simulateIncompleteJumpingJack(JumpingJackRepCounter counter) {
        Feedback feedback = new Feedback("Incomplete", 0.5);

        // Start closed
        counter.processFrame(
                PoseFrameBuilder.createJumpingJackFrame(0.05, 0.1, 0.1),
                feedback
        );

        // Only arms up, feet stay together (incomplete)
        counter.processFrame(
                PoseFrameBuilder.createJumpingJackFrame(0.05, -0.05, -0.05),
                feedback
        );

        // Back to closed
        counter.processFrame(
                PoseFrameBuilder.createJumpingJackFrame(0.05, 0.1, 0.1),
                feedback
        );
    }

    /**
     * Simulates multiple repetitions of a given exercise.
     *
     * @param counter the ExerciseRepCounter to use
     * @param numReps number of repetitions to simulate
     * @param exerciseType type of exercise ("squat", "pushup", or "jumpingjack")
     */
    public static void simulateMultipleReps(ExerciseRepCounter counter, int numReps, String exerciseType) {
        for (int i = 0; i < numReps; i++) {
            switch (exerciseType.toLowerCase()) {
                case "squat":
                    if (counter instanceof SquatRepCounter) {
                        simulateSquatRep((SquatRepCounter) counter);
                    }
                    break;
                case "pushup":
                    if (counter instanceof PushUpRepCounter) {
                        simulatePushUpRep((PushUpRepCounter) counter);
                    }
                    break;
                case "jumpingjack":
                    if (counter instanceof JumpingJackRepCounter) {
                        simulateJumpingJackRep((JumpingJackRepCounter) counter);
                    }
                    break;
                default:
                    throw new IllegalArgumentException("Unknown exercise type: " + exerciseType);
            }
        }
    }
}