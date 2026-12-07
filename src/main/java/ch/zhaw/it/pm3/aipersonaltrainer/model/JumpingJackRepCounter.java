package ch.zhaw.it.pm3.aipersonaltrainer.model;

import ch.zhaw.it.pm3.aipersonaltrainer.utils.PoseLandmark;

import java.util.ArrayList;
import java.util.List;

/**
 * Counts jumping jack repetitions based on arm and leg positions.
 * <p>
 * A repetition is completed by transitioning through states:
 * CLOSED (arms down + feet together) → OPEN (arms up + feet wide) → CLOSED
 * <p>
 * Implements the ExerciseRepCounter interface for integration with the Trainer.
 *
 * @see ExerciseRepCounter
 */
public class JumpingJackRepCounter implements ExerciseRepCounter {

    // === Visibility Threshold ===
    private static final float MIN_VISIBILITY = 0.20f;
    private static final int DEFAULT_Z_COORDINATE = 0;

    // === Position Thresholds ===
    private static final double FEET_CLOSE_THRESHOLD = 0.07;
    private static final double FEET_WIDE_THRESHOLD  = 0.12;
    private static final double ARM_UP_THRESHOLD     = -0.02;  // wrist above head
    private static final double ARM_DOWN_THRESHOLD   = 0.03;   // wrist below head slightly

    // === Index Constants ===
    private static final int LAST_INDEX_OFFSET = 1;

    // === State Descriptions ===
    private static final String STATE_DESC_CLOSED = "Arms down, feet together";
    private static final String STATE_DESC_OPEN = "Arms up, feet wide";
    private static final String STATE_DESC_READY = "Ready";

    /**
     * Internal states for tracking jumping jack progression.
     */
    private enum State {
        /** Arms down and feet together */
        CLOSED,
        /** Arms up and feet wide */
        OPEN
    }

    private State state = State.CLOSED;
    private int repCount = 0;

    private final List<Feedback> repFeedbacks = new ArrayList<>();
    private Feedback currentRepFeedback = null;

    /**
     * Processes a single pose frame to detect state transitions and count repetitions.
     * A repetition is counted when transitioning from OPEN back to CLOSED state.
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

        Landmark lAnk   = lm(frame, PoseLandmark.LEFT_ANKLE);
        Landmark rAnk   = lm(frame, PoseLandmark.RIGHT_ANKLE);
        Landmark lWrist = lm(frame, PoseLandmark.LEFT_WRIST);
        Landmark rWrist = lm(frame, PoseLandmark.RIGHT_WRIST);
        Landmark head   = lm(frame, PoseLandmark.NOSE);

        if (missing(lAnk, rAnk, lWrist, rWrist, head)) {
            // No valid information - do not change state or count rep
            return false;
        }

        double feetDistance = Math.abs(lAnk.getX() - rAnk.getX());
        double leftHandHeight  = lWrist.getY() - head.getY();
        double rightHandHeight = rWrist.getY() - head.getY();

        boolean feetClose = feetDistance < FEET_CLOSE_THRESHOLD;
        boolean feetWide  = feetDistance > FEET_WIDE_THRESHOLD;

        boolean armsDown = (leftHandHeight > ARM_DOWN_THRESHOLD) &&
                (rightHandHeight > ARM_DOWN_THRESHOLD);

        boolean armsUp   = (leftHandHeight < ARM_UP_THRESHOLD) ||
                (rightHandHeight < ARM_UP_THRESHOLD);

        boolean repCompleted = false;

        switch (state) {
            case CLOSED:
                if (armsUp && feetWide) {
                    state = State.OPEN;
                }
                break;

            case OPEN:
                if (armsDown && feetClose) {
                    repCount++;
                    repCompleted = true;

                    // Store feedback for the completed rep
                    currentRepFeedback = feedback;
                    if (currentRepFeedback != null) {
                        repFeedbacks.add(currentRepFeedback);
                    }

                    state = State.CLOSED;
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
            case CLOSED: return STATE_DESC_CLOSED;
            case OPEN:   return STATE_DESC_OPEN;
            default:     return STATE_DESC_READY;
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
        state = State.CLOSED;
        repCount = 0;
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
}