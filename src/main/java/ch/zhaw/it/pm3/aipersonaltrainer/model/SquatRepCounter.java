package ch.zhaw.it.pm3.aipersonaltrainer.model;

import ch.zhaw.it.pm3.aipersonaltrainer.utils.AngleFinder;

import java.util.ArrayList;
import java.util.List;

/**
 * Detects and counts squat repetitions using angle-based state transitions.
 * Handles calibration, state tracking, and feedback collection internally.
 * Computes knee angles from pose frames and manages the exercise cycle.
 */
public class SquatRepCounter implements ExerciseRepCounter {

    // === Calibration Settings ===
    private static final int FRAMES_PER_SECOND = 30;
    private static final int CALIBRATION_DURATION_SECONDS = 3;
    private static final int CALIBRATION_FRAMES_REQUIRED =
            FRAMES_PER_SECOND * CALIBRATION_DURATION_SECONDS;
    private boolean calibrationEnabled = true;


    // === Squat Angle Thresholds (in degrees) ===
    private static final double SQUAT_TOP_ANGLE = 160.0;
    private static final double SQUAT_BOTTOM_ANGLE = 130.0;
    private static final double SQUAT_HALFWAY_ANGLE = 145.0;

    // === Fallback Values ===
    private static final double FALLBACK_ANGLE = 180.0;
    private static final double AVERAGE_DIVISOR = 2.0;
    private static final int LAST_INDEX_OFFSET = 1;

    // === MediaPipe Landmark IDs ===
    private static final int LANDMARK_LEFT_HIP = 23;
    private static final int LANDMARK_RIGHT_HIP = 24;
    private static final int LANDMARK_LEFT_KNEE = 25;
    private static final int LANDMARK_RIGHT_KNEE = 26;
    private static final int LANDMARK_LEFT_ANKLE = 27;
    private static final int LANDMARK_RIGHT_ANKLE = 28;

    // === State Messages ===
    private static final String STATE_CALIBRATING = "Stand upright...";

    /**
     * Represents the current state in the exercise repetition cycle.
     */
    public enum RepState {
        /** At the top position - ready to start */
        AT_TOP("Ready"),
        /** Descending into squat position */
        GOING_DOWN("Going down..."),
        /** At the bottom of the squat */
        AT_BOTTOM("Bottom position"),
        /** Ascending from squat position */
        GOING_UP("Going up...");

        private final String displayName;

        RepState(String displayName) {
            this.displayName = displayName;
        }

        /**
         * Returns the user-friendly display name for this state.
         *
         * @return display name
         */
        public String getDisplayName() {
            return displayName;
        }
    }

    private RepState currentState;
    private int repCount;
    private boolean isCalibrated;
    private int framesInTopPosition;
    private final List<Feedback> repFeedbacks;
    private Feedback currentRepFeedback;

    /**
     * Creates a new SquatRepCounter in initial state.
     */
    public SquatRepCounter() {
        this.currentState = RepState.AT_TOP;
        this.repCount = 0;
        this.isCalibrated = false;
        this.framesInTopPosition = 0;
        this.repFeedbacks = new ArrayList<>();
        this.currentRepFeedback = null;
    }

    /**
     * Processes a new frame and detects if a repetition was completed.
     * Computes knee angle internally and handles state transitions.
     *
     * @param frame    current pose frame
     * @param feedback evaluation feedback for this frame
     * @return true if a repetition was just completed
     */
    @Override
    public boolean processFrame(PoseFrame frame, Feedback feedback) {
        double kneeAngle = computeAverageKneeAngle(frame);
        return processSquatFrame(kneeAngle, feedback);
    }

    /**
     * Returns the current repetition count.
     *
     * @return number of completed repetitions
     */
    @Override
    public int getRepCount() {
        return repCount;
    }

    /**
     * Returns the current state in the exercise cycle.
     *
     * @return current state
     */
    public RepState getCurrentState() {
        return currentState;
    }

    /**
     * Returns feedback from the last completed repetition.
     *
     * @return feedback object or null if no reps completed yet
     */
    @Override
    public Feedback getLastRepFeedback() {
        if (repFeedbacks.isEmpty()) {
            return null;
        }
        return repFeedbacks.get(repFeedbacks.size() - LAST_INDEX_OFFSET);
    }

    /**
     * Returns all feedback from completed repetitions.
     *
     * @return list of feedback objects
     */
    @Override
    public List<Feedback> getAllRepFeedbacks() {
        return new ArrayList<>(repFeedbacks);
    }

    /**
     * Resets the rep counter to initial state.
     * Clears all counters, state, and collected feedback.
     */
    @Override
    public void reset() {
        repCount = 0;
        currentState = RepState.AT_TOP;
        repFeedbacks.clear();
        currentRepFeedback = null;
        isCalibrated = false;
        framesInTopPosition = 0;
    }

    /**
     * Returns a user-friendly description of the current state.
     * Shows calibration message if not yet calibrated.
     *
     * @return human-readable state description
     */
    @Override
    public String getStateDescription() {
        if (!isCalibrated) {
            return STATE_CALIBRATING;
        }
        return currentState.getDisplayName();
    }

    /**
     * Disables calibration for testing
     */
    public void disableCalibrationForTesting() {
        this.calibrationEnabled = false;
        this.isCalibrated = true;
    }


    // === Internal Logic ===

    /**
     * Computes average knee angle (left and right) from a pose frame.
     * Falls back to 180.0 degrees if landmarks are not available.
     *
     * @param frame the pose frame containing landmarks
     * @return average knee angle in degrees
     */
    private double computeAverageKneeAngle(PoseFrame frame) {
        if (frame == null || frame.getLandmarks().isEmpty()) {
            return FALLBACK_ANGLE;
        }

        Landmark leftHip = findLandmark(frame, LANDMARK_LEFT_HIP);
        Landmark rightHip = findLandmark(frame, LANDMARK_RIGHT_HIP);
        Landmark leftKnee = findLandmark(frame, LANDMARK_LEFT_KNEE);
        Landmark rightKnee = findLandmark(frame, LANDMARK_RIGHT_KNEE);
        Landmark leftAnkle = findLandmark(frame, LANDMARK_LEFT_ANKLE);
        Landmark rightAnkle = findLandmark(frame, LANDMARK_RIGHT_ANKLE);

        if (leftHip != null && leftKnee != null && leftAnkle != null) {
            double leftAngle = AngleFinder.findAngle2D(leftHip, leftKnee, leftAnkle);
            if (rightHip != null && rightKnee != null && rightAnkle != null) {
                double rightAngle = AngleFinder.findAngle2D(rightHip, rightKnee, rightAnkle);
                return (leftAngle + rightAngle) / AVERAGE_DIVISOR;
            }
            return leftAngle;
        }

        return FALLBACK_ANGLE;
    }

    /**
     * Finds a landmark by ID in the pose frame.
     *
     * @param frame the pose frame
     * @param id the landmark ID to find
     * @return the landmark or null if not found
     */
    private Landmark findLandmark(PoseFrame frame, int id) {
        for (Landmark lm : frame.getLandmarks()) {
            if (lm.getId() == id) {
                return lm;
            }
        }
        return null;
    }

    /**
     * Processes squat frame using knee angle thresholds.
     * Routes to calibration or state machine based on calibration status.
     *
     * @param kneeAngle current knee angle
     * @param feedback current frame feedback
     * @return true if a repetition was completed
     */
    private boolean processSquatFrame(double kneeAngle, Feedback feedback) {
        if (calibrationEnabled && !isCalibrated) {
            return handleCalibration(kneeAngle, SQUAT_TOP_ANGLE);
        }
        return handleSquatStateMachine(kneeAngle, feedback);
    }

    /**
     * Handles calibration phase for exercise start.
     * Requires user to maintain top position for specified duration.
     *
     * @param angle current angle measurement
     * @param topAngleThreshold threshold for top position
     * @return always false (no reps during calibration)
     */
    private boolean handleCalibration(double angle, double topAngleThreshold) {
        if (angle > topAngleThreshold) {
            framesInTopPosition++;
            if (framesInTopPosition >= CALIBRATION_FRAMES_REQUIRED) {
                isCalibrated = true;
            }
        } else {
            framesInTopPosition = 0;
        }
        return false;
    }

    /**
     * Handles squat state machine transitions based on knee angle.
     * Manages transitions between AT_TOP, GOING_DOWN, AT_BOTTOM, and GOING_UP states.
     * A repetition is completed when returning to AT_TOP from GOING_UP state.
     *
     * @param kneeAngle current knee angle
     * @param feedback current frame feedback
     * @return true if a repetition was completed in this frame
     */
    private boolean handleSquatStateMachine(double kneeAngle, Feedback feedback) {
        boolean repCompleted = false;

        switch (currentState) {
            case AT_TOP:
                if (kneeAngle < SQUAT_HALFWAY_ANGLE) {
                    currentState = RepState.GOING_DOWN;
                    currentRepFeedback = null;
                }
                break;

            case GOING_DOWN:
                if (kneeAngle < SQUAT_BOTTOM_ANGLE) {
                    currentState = RepState.AT_BOTTOM;
                    currentRepFeedback = feedback;
                } else if (kneeAngle > SQUAT_HALFWAY_ANGLE) {
                    currentState = RepState.AT_TOP;
                    currentRepFeedback = null;
                }
                break;

            case AT_BOTTOM:
                if (kneeAngle > SQUAT_BOTTOM_ANGLE) {
                    currentState = RepState.GOING_UP;
                }
                break;

            case GOING_UP:
                if (kneeAngle > SQUAT_TOP_ANGLE) {
                    currentState = RepState.AT_TOP;
                    repCount++;

                    if (currentRepFeedback != null) {
                        repFeedbacks.add(currentRepFeedback);
                    }

                    repCompleted = true;
                    currentRepFeedback = null;
                } else if (kneeAngle < SQUAT_BOTTOM_ANGLE) {
                    currentState = RepState.AT_BOTTOM;
                }
                break;
        }

        return repCompleted;
    }
}