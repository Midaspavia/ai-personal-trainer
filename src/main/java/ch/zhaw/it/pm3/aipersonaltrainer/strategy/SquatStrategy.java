package ch.zhaw.it.pm3.aipersonaltrainer.strategy;

import ch.zhaw.it.pm3.aipersonaltrainer.model.Landmark;
import ch.zhaw.it.pm3.aipersonaltrainer.model.PoseFrame;
import ch.zhaw.it.pm3.aipersonaltrainer.model.StrategyResult;
import ch.zhaw.it.pm3.aipersonaltrainer.utils.AngleFinder;
import ch.zhaw.it.pm3.aipersonaltrainer.utils.PoseLandmark;

/**
 * Evaluates knee flexion depth and leg symmetry for squatting movements.
 * Calculates knee angles and provides feedback on squat form quality.
 */
public class SquatStrategy implements Strategy {

    private static final boolean DEBUG = false;
    private static final boolean EXTRA_DEBUG = false;

    // === Visibility Thresholds ===
    private static final float MIN_VISIBILITY = 0.15f;  // Balances false positives vs detection
    private static final float MIN_PRESENCE = 0.0f;

    // === Angle Thresholds (in degrees) ===
    private static final double KNEE_FULL_BEND_ANGLE = 100.0;   // Perfect squat
    private static final double KNEE_HALF_SCORE_ANGLE = 125.0;  // Mid-point (also pass threshold)
    private static final double KNEE_ZERO_SCORE_ANGLE = 160.0;  // Standing position
    private static final double KNEE_PASS_MAX_ANGLE = 128.0;    // Pass threshold
    private static final double MAX_ASYMMETRY = 12.0;           // Max allowed leg angle difference

    // === Scoring Values ===
    private static final double PERFECT_SCORE = 1.0;
    private static final double HALF_SCORE = 0.5;
    private static final double ZERO_SCORE = 0.0;
    private static final double ASYMMETRY_PENALTY_FACTOR = 0.7;  // 30% penalty
    private static final double AVERAGE_DIVISOR = 2.0;

    // === Feedback Thresholds ===
    private static final double EXCELLENT_ANGLE_THRESHOLD = 110.0;

    // === Depth Categories (in degrees) ===
    private static final double DEEP_SQUAT_MAX = 95.0;
    private static final double MEDIUM_SQUAT_MAX = 120.0;
    private static final double SHALLOW_SQUAT_MAX = 150.0;

    // === Messages ===
    private static final String MSG_NO_LANDMARKS = "No landmarks detected for leg bending.";
    private static final String MSG_MISSING_LANDMARKS = "Missing hip/knee/ankle landmarks – cannot evaluate leg bending.";
    private static final String MSG_GO_DEEPER = " - Go deeper!";
    private static final String MSG_KEEP_STRAIGHT = " - Keep legs straight!";
    private static final String MSG_GO_DEEPER_AND_STRAIGHT = " - Go deeper! Keep legs straight!";
    private static final String MSG_EXCELLENT = " - Excellent!";

    // === Depth Category Labels ===
    private static final String DEPTH_DEEP = "Deep";
    private static final String DEPTH_MEDIUM = "Medium";
    private static final String DEPTH_SHALLOW = "Shallow";
    private static final String DEPTH_VERY_SHALLOW = "Very shallow";

    // === Debug Strings ===
    private static final String DEBUG_PREFIX = "[BendingLegs] ";
    private static final String DEBUG_FRAME_EMPTY = "Frame empty";
    private static final String DEBUG_MISSING_LANDMARKS = "Missing landmarks";
    private static final String DEBUG_ANGLES_FORMAT = "Angles L=%.2f R=%.2f avg=%.2f worst=%.2f asym=%.2f";
    private static final String DEBUG_MISSING_PREFIX = "⚠️ MISSING LANDMARKS: ";
    private static final String DEBUG_LANDMARK_L_HIP = "L_HIP ";
    private static final String DEBUG_LANDMARK_L_KNEE = "L_KNEE ";
    private static final String DEBUG_LANDMARK_L_ANKLE = "L_ANKLE ";
    private static final String DEBUG_LANDMARK_R_HIP = "R_HIP ";
    private static final String DEBUG_LANDMARK_R_KNEE = "R_KNEE ";
    private static final String DEBUG_LANDMARK_R_ANKLE = "R_ANKLE";
    private static final String DEBUG_FULL_HEADER = "=== FULL LANDMARK DEBUG ===";
    private static final String DEBUG_FULL_FOOTER = "===========================";
    private static final String DEBUG_LANDMARK_FORMAT = "ID %02d -> x=%.3f y=%.3f z=%.3f | vis=%.2f pres=%.2f%n";
    private static final String DEBUG_MEASUREMENT_FORMAT = "📐 Measured: L=%.0f° R=%.0f° AVG=%.0f° Asym=%.0f° (Pass: ≤%.0f° + asym≤%.0f°)";
    private static final String DEBUG_MESSAGE_FORMAT = " [L=%.0f° R=%.0f° avg=%.0f° asym=%.0f°]";

    // === Message Format ===
    private static final String MESSAGE_FORMAT = "%s squat – %.0f°";

    /**
     * Evaluates the squat form in the given pose frame.
     * Checks knee angles for depth and symmetry.
     *
     * @param frame the pose frame to evaluate
     * @return evaluation result with score and feedback
     */
    @Override
    public StrategyResult evaluate(PoseFrame frame) {
        if (EXTRA_DEBUG) {
            printLandmarkDebugInfo(frame);
        }

        if (frame == null || frame.isEmpty()) {
            debug(DEBUG_FRAME_EMPTY);
            return new StrategyResult(false, ZERO_SCORE, MSG_NO_LANDMARKS);
        }

        Landmark lHip = getLandmark(frame, PoseLandmark.LEFT_HIP);
        Landmark lKnee = getLandmark(frame, PoseLandmark.LEFT_KNEE);
        Landmark lAnk = getLandmark(frame, PoseLandmark.LEFT_ANKLE);
        Landmark rHip = getLandmark(frame, PoseLandmark.RIGHT_HIP);
        Landmark rKnee = getLandmark(frame, PoseLandmark.RIGHT_KNEE);
        Landmark rAnk = getLandmark(frame, PoseLandmark.RIGHT_ANKLE);

        if (hasAnyMissingLandmarks(lHip, lKnee, lAnk, rHip, rKnee, rAnk)) {
            printMissingLandmarks(lHip, lKnee, lAnk, rHip, rKnee, rAnk);
            debug(DEBUG_MISSING_LANDMARKS);
            return new StrategyResult(false, ZERO_SCORE, MSG_MISSING_LANDMARKS);
        }

        double leftAngle = AngleFinder.findAngle2D(lHip, lKnee, lAnk);
        double rightAngle = AngleFinder.findAngle2D(rHip, rKnee, rAnk);
        double avgAngle = (leftAngle + rightAngle) / AVERAGE_DIVISOR;
        double worstAngle = Math.max(leftAngle, rightAngle);
        double asymmetry = Math.abs(leftAngle - rightAngle);

        debug(DEBUG_ANGLES_FORMAT, leftAngle, rightAngle, avgAngle, worstAngle, asymmetry);

        printMeasurementInfo(leftAngle, rightAngle, avgAngle, asymmetry);

        double score = calculateScore(avgAngle);
        if (asymmetry > MAX_ASYMMETRY) {
            score = score * ASYMMETRY_PENALTY_FACTOR;
        }

        boolean depthOK = avgAngle <= KNEE_PASS_MAX_ANGLE;
        boolean symmetryOK = asymmetry <= MAX_ASYMMETRY;
        boolean passed = depthOK && symmetryOK;

        String message = generateUserMessage(avgAngle, leftAngle, rightAngle,
                asymmetry, depthOK, symmetryOK);

        return new StrategyResult(passed, score, message);
    }

    /**
     * Checks if any required landmarks are missing.
     *
     * @param lHip left hip landmark
     * @param lKnee left knee landmark
     * @param lAnk left ankle landmark
     * @param rHip right hip landmark
     * @param rKnee right knee landmark
     * @param rAnk right ankle landmark
     * @return true if any landmark is null
     */
    private boolean hasAnyMissingLandmarks(Landmark lHip, Landmark lKnee, Landmark lAnk,
                                           Landmark rHip, Landmark rKnee, Landmark rAnk) {
        return lHip == null || lKnee == null || lAnk == null ||
                rHip == null || rKnee == null || rAnk == null;
    }

    /**
     * Prints debug information about missing landmarks.
     *
     * @param lHip left hip landmark
     * @param lKnee left knee landmark
     * @param lAnk left ankle landmark
     * @param rHip right hip landmark
     * @param rKnee right knee landmark
     * @param rAnk right ankle landmark
     */
    private void printMissingLandmarks(Landmark lHip, Landmark lKnee, Landmark lAnk,
                                       Landmark rHip, Landmark rKnee, Landmark rAnk) {
        System.out.println(DEBUG_MISSING_PREFIX +
                (lHip == null ? DEBUG_LANDMARK_L_HIP : "") +
                (lKnee == null ? DEBUG_LANDMARK_L_KNEE : "") +
                (lAnk == null ? DEBUG_LANDMARK_L_ANKLE : "") +
                (rHip == null ? DEBUG_LANDMARK_R_HIP : "") +
                (rKnee == null ? DEBUG_LANDMARK_R_KNEE : "") +
                (rAnk == null ? DEBUG_LANDMARK_R_ANKLE : ""));
    }

    /**
     * Prints detailed landmark debug information for all landmarks in the frame.
     *
     * @param frame the pose frame to debug
     */
    private void printLandmarkDebugInfo(PoseFrame frame) {
        if (frame == null || frame.isEmpty()) {
            return;
        }

        System.out.println(DEBUG_FULL_HEADER);
        for (Landmark lm : frame.getLandmarks()) {
            System.out.printf(DEBUG_LANDMARK_FORMAT,
                    lm.getId(),
                    lm.getX(), lm.getY(), lm.getZ(),
                    lm.getVisibility(), lm.getPresence()
            );
        }
        System.out.println(DEBUG_FULL_FOOTER);
    }

    /**
     * Prints measurement information for debugging.
     *
     * @param leftAngle left leg angle
     * @param rightAngle right leg angle
     * @param avgAngle average angle
     * @param asymmetry angle difference between legs
     */
    private void printMeasurementInfo(double leftAngle, double rightAngle,
                                      double avgAngle, double asymmetry) {
        System.out.println(String.format(DEBUG_MEASUREMENT_FORMAT,
                leftAngle, rightAngle, avgAngle, asymmetry,
                KNEE_PASS_MAX_ANGLE, MAX_ASYMMETRY));
    }

    /**
     * Calculates depth score based on average knee angle.
     * Uses piecewise linear interpolation between thresholds.
     *
     * @param angle average knee angle in degrees
     * @return normalized score (0.0 to 1.0)
     */
    private double calculateScore(double angle) {
        if (angle <= KNEE_FULL_BEND_ANGLE) {
            return PERFECT_SCORE;
        }
        if (angle >= KNEE_ZERO_SCORE_ANGLE) {
            return ZERO_SCORE;
        }
        if (angle <= KNEE_HALF_SCORE_ANGLE) {
            return AngleFinder.clamp01(
                    AngleFinder.interp(angle,
                            KNEE_FULL_BEND_ANGLE, KNEE_HALF_SCORE_ANGLE,
                            PERFECT_SCORE, HALF_SCORE)
            );
        }
        return AngleFinder.clamp01(
                AngleFinder.interp(angle,
                        KNEE_HALF_SCORE_ANGLE, KNEE_ZERO_SCORE_ANGLE,
                        HALF_SCORE, ZERO_SCORE)
        );
    }

    /**
     * Generates user-friendly message with actionable feedback.
     *
     * @param avgAngle average knee angle
     * @param leftAngle left leg angle
     * @param rightAngle right leg angle
     * @param asymmetry angle difference
     * @param depthOK whether depth requirement is met
     * @param symmetryOK whether symmetry requirement is met
     * @return user feedback message
     */
    private String generateUserMessage(double avgAngle, double leftAngle,
                                       double rightAngle, double asymmetry,
                                       boolean depthOK, boolean symmetryOK) {
        String category = getDepthCategory(avgAngle);
        StringBuilder message = new StringBuilder();
        message.append(String.format(MESSAGE_FORMAT, category, avgAngle));

        if (!depthOK && !symmetryOK) {
            message.append(MSG_GO_DEEPER_AND_STRAIGHT);
        } else if (!depthOK) {
            message.append(MSG_GO_DEEPER);
        } else if (!symmetryOK) {
            message.append(MSG_KEEP_STRAIGHT);
        } else if (avgAngle <= EXCELLENT_ANGLE_THRESHOLD) {
            message.append(MSG_EXCELLENT);
        }

        if (DEBUG) {
            message.append(String.format(DEBUG_MESSAGE_FORMAT,
                    leftAngle, rightAngle, avgAngle, asymmetry
            ));
        }

        return message.toString();
    }

    /**
     * Categorizes squat depth for user feedback.
     *
     * @param angle average knee angle
     * @return depth category label
     */
    private String getDepthCategory(double angle) {
        if (angle <= DEEP_SQUAT_MAX) return DEPTH_DEEP;
        if (angle <= MEDIUM_SQUAT_MAX) return DEPTH_MEDIUM;
        if (angle <= SHALLOW_SQUAT_MAX) return DEPTH_SHALLOW;
        return DEPTH_VERY_SHALLOW;
    }

    /**
     * Gets landmark with visibility and presence threshold check.
     *
     * @param frame the pose frame
     * @param landmark the landmark to retrieve
     * @return the landmark or null if not reliable
     */
    private Landmark getLandmark(PoseFrame frame, PoseLandmark landmark) {
        return frame.getReliableLandmark(landmark, MIN_VISIBILITY, MIN_PRESENCE);
    }

    /**
     * Debug output helper.
     *
     * @param format format string
     * @param args format arguments
     */
    private void debug(String format, Object... args) {
        if (DEBUG) {
            System.out.println(DEBUG_PREFIX + String.format(format, args));
        }
    }
}