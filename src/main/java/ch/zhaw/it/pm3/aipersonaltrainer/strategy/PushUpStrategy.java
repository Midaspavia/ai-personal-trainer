package ch.zhaw.it.pm3.aipersonaltrainer.strategy;

import ch.zhaw.it.pm3.aipersonaltrainer.model.Landmark;
import ch.zhaw.it.pm3.aipersonaltrainer.model.PoseFrame;
import ch.zhaw.it.pm3.aipersonaltrainer.model.StrategyResult;
import ch.zhaw.it.pm3.aipersonaltrainer.utils.AngleFinder;
import ch.zhaw.it.pm3.aipersonaltrainer.utils.PoseLandmark;

/**
 * Strategy implementation for evaluating push-up exercise form.
 * <p>
 * This strategy evaluates ONLY the pose in a single frame:
 * <ul>
 *   <li>Are the elbows bent sufficiently deep?</li>
 *   <li>Are both arms bending evenly?</li>
 *   <li>Is the back straight?</li>
 * </ul>
 * <p>
 * Repetition counting is handled by PushUpRepCounter, NOT in this strategy.
 *
 * @see Strategy
 * @see ch.zhaw.it.pm3.aipersonaltrainer.model.PushUpRepCounter
 */
public class PushUpStrategy implements Strategy {

    private static final boolean DEBUG = false;
    private static final float MIN_VISIBILITY = 0.20f;

    // === Elbow Angle Thresholds (inner angle: 0° = straight, 90° = deep bend) ===
    private static final double ELBOW_STRAIGHT_MAX = 15.0;      // Fully straight arms
    private static final double ELBOW_SLIGHT_BEND = 40.0;       // Slight bend
    private static final double ELBOW_GOOD_DEPTH = 50.0;        // Good depth
    private static final double ELBOW_EXCELLENT_DEPTH = 75.0;   // Excellent depth

    // === Back Straightness ===
    private static final double BACK_ANGLE_IDEAL = 180.0;
    private static final double BACK_DEVIATION_ALLOWED = 12.0;

    // === Asymmetry Threshold ===
    private static final double MAX_ELBOW_ASYMMETRY = 12.0;

    // === Score Thresholds ===
    private static final double EXCELLENT_SCORE = 0.85;
    private static final double GOOD_SCORE = 0.65;
    private static final double ACCEPTABLE_SCORE = 0.45;

    // === Scoring Values ===
    private static final double PERFECT_SCORE = 1.0;
    private static final double ZERO_SCORE = 0.0;
    private static final double AVERAGE_DIVISOR = 2.0;
    private static final int DEFAULT_Z_COORDINATE = 0;
    private static final int DEFAULT_REP_COUNT = 0;

    // === Angle Conversion ===
    private static final double FULL_CIRCLE = 360.0;
    private static final double STRAIGHT_ANGLE = 180.0;

    // === Depth Score Calculation ===
    private static final double DEPTH_SCORE_MIN_ANGLE = 40.0;
    private static final double DEPTH_SCORE_RANGE = 50.0;

    // === Error Messages ===
    private static final String MSG_NO_BODY = "No body detected for push-ups.";
    private static final String MSG_MISSING_LANDMARKS = "Missing body landmarks for push-up evaluation.";

    // === Feedback Messages ===
    private static final String FEEDBACK_EXCELLENT_DEPTH = "Excellent depth!";
    private static final String FEEDBACK_GOOD_DEPTH = "Good depth.";
    private static final String FEEDBACK_SHALLOW = "Shallow - try to go lower.";
    private static final String FEEDBACK_VERY_SHALLOW = "Very shallow.";
    private static final String FEEDBACK_STRAIGHT_BACK = " Keep your back straight!";
    private static final String FEEDBACK_EVEN_ARMS = " Bend both arms evenly.";
    private static final String FEEDBACK_GO_LOWER = "Go lower for a valid push-up.";

    // === Debug Messages ===
    private static final String DEBUG_PREFIX = "[PushUp] ";
    private static final String DEBUG_FORMAT = "elbowL=%.1f° elbowR=%.1f° avg=%.1f° back=%.1f° score=%.2f";

    /**
     * Evaluates the push-up form in the given pose frame.
     *
     * @param frame the pose frame to evaluate
     * @return the evaluation result containing score and feedback
     */
    @Override
    public StrategyResult evaluate(PoseFrame frame) {

        if (frame == null || frame.isEmpty()) {
            return new StrategyResult(false, ZERO_SCORE, MSG_NO_BODY, DEFAULT_REP_COUNT);
        }

        // Get landmarks
        Landmark lShoulder = lm(frame, PoseLandmark.LEFT_SHOULDER);
        Landmark lElbow    = lm(frame, PoseLandmark.LEFT_ELBOW);
        Landmark lWrist    = lm(frame, PoseLandmark.LEFT_WRIST);

        Landmark rShoulder = lm(frame, PoseLandmark.RIGHT_SHOULDER);
        Landmark rElbow    = lm(frame, PoseLandmark.RIGHT_ELBOW);
        Landmark rWrist    = lm(frame, PoseLandmark.RIGHT_WRIST);

        Landmark hip   = lm(frame, PoseLandmark.LEFT_HIP);
        Landmark ankle = lm(frame, PoseLandmark.LEFT_ANKLE);
        Landmark neck  = lm(frame, PoseLandmark.NOSE);

        if (missing(lShoulder, lElbow, lWrist, rShoulder, rElbow, rWrist, hip, ankle, neck)) {
            return new StrategyResult(false, ZERO_SCORE, MSG_MISSING_LANDMARKS, DEFAULT_REP_COUNT);
        }

        // === Compute inner elbow angles ===
        double leftElbow  = innerAngle(lShoulder, lElbow, lWrist);
        double rightElbow = innerAngle(rShoulder, rElbow, rWrist);
        double avgElbow = (leftElbow + rightElbow) / AVERAGE_DIVISOR;
        double elbowAsym = Math.abs(leftElbow - rightElbow);

        // === Back straightness ===
        double backAngle = AngleFinder.findAngle2D(ankle, hip, neck);
        boolean backStraight = Math.abs(backAngle - BACK_ANGLE_IDEAL) <= BACK_DEVIATION_ALLOWED;

        // === Calculate score based on elbow depth ===
        double depthScore = calculateDepthScore(avgElbow);

        // === Determine if form passes ===
        boolean passed = (avgElbow >= ELBOW_GOOD_DEPTH) && backStraight && (elbowAsym <= MAX_ELBOW_ASYMMETRY);

        // === Generate feedback ===
        String message = generateFeedback(avgElbow, elbowAsym, backStraight);

        if (DEBUG) {
            debug(String.format(DEBUG_FORMAT, leftElbow, rightElbow, avgElbow, backAngle, depthScore));
        }

        return new StrategyResult(passed, depthScore, message, DEFAULT_REP_COUNT);
    }

    /**
     * Calculates depth score based on average elbow angle.
     * Normalizes score from 0 to 1 based on elbow bend depth.
     *
     * @param avgElbow average elbow angle in degrees
     * @return normalized score (0.0 to 1.0)
     */
    private double calculateDepthScore(double avgElbow) {
        return Math.min(
                Math.max((avgElbow - DEPTH_SCORE_MIN_ANGLE) / DEPTH_SCORE_RANGE, ZERO_SCORE),
                PERFECT_SCORE
        );
    }

    /**
     * Generates user feedback based on form evaluation.
     *
     * @param avgElbow average elbow bend angle
     * @param asymmetry elbow angle difference between arms
     * @param backStraight whether back is straight
     * @return feedback message for the user
     */
    private String generateFeedback(double avgElbow, double asymmetry, boolean backStraight) {
        StringBuilder feedback = new StringBuilder();

        // Depth feedback
        if (avgElbow >= ELBOW_EXCELLENT_DEPTH) {
            feedback.append(FEEDBACK_EXCELLENT_DEPTH);
        } else if (avgElbow >= ELBOW_GOOD_DEPTH) {
            feedback.append(FEEDBACK_GOOD_DEPTH);
        } else if (avgElbow >= ELBOW_SLIGHT_BEND) {
            feedback.append(FEEDBACK_SHALLOW);
        } else {
            feedback.append(FEEDBACK_GO_LOWER);
        }

        // Back straightness
        if (!backStraight) {
            feedback.append(FEEDBACK_STRAIGHT_BACK);
        }

        // Arm symmetry
        if (asymmetry > MAX_ELBOW_ASYMMETRY) {
            feedback.append(FEEDBACK_EVEN_ARMS);
        }

        return feedback.toString();
    }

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
     * @param list the landmarks to check
     * @return true if any landmark is null, false otherwise
     */
    private boolean missing(Landmark... list) {
        for (Landmark lm : list) {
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