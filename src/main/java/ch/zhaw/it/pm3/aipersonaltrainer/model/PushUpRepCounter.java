package ch.zhaw.it.pm3.aipersonaltrainer.model;

import ch.zhaw.it.pm3.aipersonaltrainer.utils.AngleFinder;
import ch.zhaw.it.pm3.aipersonaltrainer.utils.PoseLandmark;

import java.util.ArrayList;
import java.util.List;

/**
 * Counts push-up repetitions using elbow angle-based state transitions.
 * Uses hysteresis to prevent false repetition detection and tracks maximum depth.
 * <p>
 * A repetition is completed by transitioning through states:
 * UP (straight arms) → DOWN (bent arms) → UP (straight arms)
 * <p>
 * Implements the ExerciseRepCounter interface for integration with the Trainer.
 *
 * @see ExerciseRepCounter
 */
public class PushUpRepCounter implements ExerciseRepCounter {

    // === Visibility Threshold ===
    private static final float MIN_VISIBILITY = 0.20f;
    private static final int DEFAULT_Z_COORDINATE = 0;

    // === Elbow Angle Thresholds (inner angle) ===
    private static final double UP_THRESHOLD = 20.0;        // Arms straight (<15°)
    private static final double DOWN_THRESHOLD = 40.0;      // Real descent begins (>40°)
    private static final double MIN_VALID_DEPTH = 50.0;     // Minimum depth to count rep

    // === Fallback Values ===
    private static final double FALLBACK_ANGLE = 0.0;
    private static final double AVERAGE_DIVISOR = 2.0;
    private static final int LAST_INDEX_OFFSET = 1;

    // === Angle Conversion ===
    private static final double FULL_CIRCLE = 360.0;
    private static final double STRAIGHT_ANGLE = 180.0;

    // === State Descriptions ===
    private static final String STATE_DESC_UP = "Arms straight - ready";
    private static final String STATE_DESC_DOWN = "Going down...";
    private static final String STATE_DESC_READY = "Ready";

    // === Debug Messages ===
    private static final boolean DEBUG = false;
    private static final String DEBUG_PREFIX = "[PushUpRepCounter] ";
    private static final String DEBUG_STATE_TRANSITION_UP_TO_DOWN = "State: UP → DOWN (rep started)";
    private static final String DEBUG_STATE_TRANSITION_DOWN_TO_UP = "State: DOWN → UP (rep ended)";
    private static final String DEBUG_REP_COMPLETED = "Rep completed! Total reps: %d";
    private static final String DEBUG_DEEPEST_BEND = "Deepest elbow bend: %.1f°";
    private static final String DEBUG_REP_REJECTED = "Rep rejected (too shallow). Max angle was: %.1f°";

    /**
     * Internal states for tracking push-up progression.
     */
    private enum State {
        /** Arms are straight - top position */
        UP,
        /** Arms are bent - bottom position */
        DOWN
    }

    private State state = State.UP;
    private int repCount = 0;

    private double maxElbowAngleThisRep = FALLBACK_ANGLE;

    private final List<Feedback> repFeedbacks = new ArrayList<>();
    private Feedback currentRepFeedback = null;

    /**
     * Processes a single pose frame to detect state transitions and count repetitions.
     * A repetition is counted when transitioning from DOWN back to UP with sufficient depth.
     *
     * @param frame the pose frame containing landmark data
     * @param feedback the evaluation feedback for this frame
     * @return true if a repetition was completed, false otherwise
     */
    @Override
    public boolean processFrame(PoseFrame frame, Feedback feedback) {
        if (frame == null || frame.isEmpty()) {
            return false;
        }

        // Get landmarks
        Landmark lShoulder = lm(frame, PoseLandmark.LEFT_SHOULDER);
        Landmark lElbow    = lm(frame, PoseLandmark.LEFT_ELBOW);
        Landmark lWrist    = lm(frame, PoseLandmark.LEFT_WRIST);

        Landmark rShoulder = lm(frame, PoseLandmark.RIGHT_SHOULDER);
        Landmark rElbow    = lm(frame, PoseLandmark.RIGHT_ELBOW);
        Landmark rWrist    = lm(frame, PoseLandmark.RIGHT_WRIST);

        if (missing(lShoulder, lElbow, lWrist, rShoulder, rElbow, rWrist)) {
            return false;
        }

        // Compute inner elbow angles
        double leftElbow  = innerAngle(lShoulder, lElbow, lWrist);
        double rightElbow = innerAngle(rShoulder, rElbow, rWrist);
        double avgElbow = (leftElbow + rightElbow) / AVERAGE_DIVISOR;

        boolean repCompleted = false;

        // State machine with hysteresis
        switch (state) {
            case UP:
                // Enter DOWN state when bending significantly
                if (avgElbow > DOWN_THRESHOLD) {
                    state = State.DOWN;
                    maxElbowAngleThisRep = avgElbow;
                    debug(DEBUG_STATE_TRANSITION_UP_TO_DOWN);
                }
                break;

            case DOWN:
                // Track deepest bend (maximum inner angle)
                maxElbowAngleThisRep = Math.max(maxElbowAngleThisRep, avgElbow);

                // Check if arms are straight again
                if (avgElbow < UP_THRESHOLD) {
                    // Only count rep if depth was sufficient
                    if (maxElbowAngleThisRep >= MIN_VALID_DEPTH) {
                        repCompleted = true;
                        repCount++;

                        debug(String.format(DEBUG_REP_COMPLETED, repCount));
                        debug(String.format(DEBUG_DEEPEST_BEND, maxElbowAngleThisRep));

                        // Store feedback for this rep
                        currentRepFeedback = feedback;
                        if (currentRepFeedback != null) {
                            repFeedbacks.add(currentRepFeedback);
                        }

                    } else {
                        debug(String.format(DEBUG_REP_REJECTED, maxElbowAngleThisRep));
                    }

                    state = State.UP;
                    debug(DEBUG_STATE_TRANSITION_DOWN_TO_UP);

                    // Reset depth tracker for next rep
                    maxElbowAngleThisRep = FALLBACK_ANGLE;
                }
                break;
        }

        return repCompleted;
    }

    /**
     * Returns the current number of completed repetitions.
     *
     * @return the rep count
     */
    @Override
    public int getRepCount() {
        return repCount;
    }

    /**
     * Returns a human-readable description of the current state.
     *
     * @return state description string
     */
    @Override
    public String getStateDescription() {
        switch (state) {
            case UP:   return STATE_DESC_UP;
            case DOWN: return STATE_DESC_DOWN;
            default:   return STATE_DESC_READY;
        }
    }

    /**
     * Returns the feedback from the most recently completed repetition.
     *
     * @return the last rep's feedback or null if no reps completed
     */
    @Override
    public Feedback getLastRepFeedback() {
        if (repFeedbacks.isEmpty()) {
            return null;
        }
        return repFeedbacks.get(repFeedbacks.size() - LAST_INDEX_OFFSET);
    }

    /**
     * Returns a copy of all feedback collected from completed repetitions.
     *
     * @return list of feedback for each completed rep
     */
    @Override
    public List<Feedback> getAllRepFeedbacks() {
        return new ArrayList<>(repFeedbacks);
    }

    /**
     * Resets the counter to initial state.
     * Clears rep count, state, and all stored feedback.
     */
    @Override
    public void reset() {
        state = State.UP;
        repCount = 0;
        maxElbowAngleThisRep = FALLBACK_ANGLE;
        repFeedbacks.clear();
        currentRepFeedback = null;
    }

    // === Helper Methods ===

    /**
     * Retrieves a landmark from the pose frame with minimum visibility check.
     *
     * @param f the pose frame
     * @param p the pose landmark to retrieve
     * @return the landmark or null if not visible
     */
    private Landmark lm(PoseFrame f, PoseLandmark p) {
        return f.getReliableLandmark(p, MIN_VISIBILITY, DEFAULT_Z_COORDINATE);
    }

    /**
     * Checks if any of the given landmarks are missing (null).
     *
     * @param lms the landmarks to check
     * @return true if any landmark is null, false otherwise
     */
    private boolean missing(Landmark... lms) {
        for (Landmark lm : lms) {
            if (lm == null) {
                return true;
            }
        }
        return false;
    }

    /**
     * Debug output helper.
     *
     * @param msg debug message
     */
    private void debug(String msg) {
        if (DEBUG) {
            System.out.println(DEBUG_PREFIX + msg);
        }
    }

    /**
     * Calculates inner elbow angle from three landmarks.
     * Converts exterior angle to interior angle and prevents flipping.
     *
     * @param A shoulder landmark
     * @param B elbow landmark
     * @param C wrist landmark
     * @return inner elbow angle in degrees
     */
    private double innerAngle(Landmark A, Landmark B, Landmark C) {
        double ang = AngleFinder.findAngle2D(A, B, C);
        if (ang > STRAIGHT_ANGLE) {
            ang = FULL_CIRCLE - ang;
        }
        return STRAIGHT_ANGLE - ang;
    }
}