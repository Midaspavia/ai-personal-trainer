package ch.zhaw.it.pm3.aipersonaltrainer.strategy;

import ch.zhaw.it.pm3.aipersonaltrainer.model.Landmark;
import ch.zhaw.it.pm3.aipersonaltrainer.model.PoseFrame;
import ch.zhaw.it.pm3.aipersonaltrainer.model.StrategyResult;
import ch.zhaw.it.pm3.aipersonaltrainer.utils.PoseLandmark;

/**
 * Strategy implementation for evaluating jumping jacks exercise form.
 * <p>
 * This strategy evaluates ONLY the pose in a single frame:
 * <ul>
 *   <li>Are the legs sufficiently apart or together?</li>
 *   <li>Are the arms clearly up or down?</li>
 * </ul>
 * <p>
 * Repetition counting is handled by JumpingJackRepCounter, NOT in this strategy.
 *
 * @see Strategy
 */
public class JumpingJacksStrategy implements Strategy {

    private static final boolean DEBUG = true;
    private static final float MIN_VISIBILITY = 0.20f;

    // === Three-Zone Model Thresholds ===
    // Feet: TOGETHER - TRANSITION - WIDE
    private static final double FEET_CLOSE_MAX   = 0.06;   // clearly together (stricter!)
    private static final double FEET_WIDE_MIN    = 0.18;   // clearly wide (stricter!)

    // Arms: DOWN - TRANSITION - UP
    private static final double ARM_DOWN_MIN     = 0.08;   // clearly below head (stricter!)
    private static final double ARM_UP_MAX       = -0.03;  // clearly above head (stricter!)

    // === Score Thresholds ===
    private static final double EXCELLENT_SCORE  = 0.85;
    private static final double GOOD_SCORE       = 0.65;
    private static final double ACCEPTABLE_SCORE = 0.45;

    // === Scoring Weights ===
    private static final double ARM_WEIGHT = 0.5;
    private static final double LEG_WEIGHT = 0.5;

    // === Transition Zone Scoring ===
    private static final double TRANSITION_BASE_SCORE = 0.4;
    private static final double TRANSITION_RANGE_MULTIPLIER = 0.3;
    private static final double TRANSITION_SCORE_MEDIUM = 0.6;
    private static final double TRANSITION_SCORE_LOW = 0.4;

    // === Asymmetry Check ===
    private static final double ARM_ASYMMETRY_THRESHOLD = 0.10;

    // === Scoring Values ===
    private static final double PERFECT_SCORE = 1.0;
    private static final double ZERO_SCORE = 0.0;
    private static final double AVERAGE_DIVISOR = 2.0;
    private static final int DEFAULT_Z_COORDINATE = 0;
    private static final int EMPTY_TIPS_LENGTH = 0;
    private static final int DEFAULT_REP_COUNT = 0;

    // === Error Messages ===
    private static final String MSG_NO_BODY_DETECTED = "No body detected for jumping jacks.";
    private static final String MSG_MISSING_LANDMARKS = "Missing landmarks for jumping jacks.";

    // === Feedback Messages ===
    private static final String FEEDBACK_GOOD_LEGS = "Good leg work - focus on arm movement!";
    private static final String FEEDBACK_GOOD_ARMS = "Good arm movement - jump wider!";
    private static final String FEEDBACK_GOOD_MOVEMENT = "Good movement - keep going!";
    private static final String FEEDBACK_NOT_BAD = "Not bad - make the movements bigger!";
    private static final String FEEDBACK_FEET_POSITION = "Jump with feet all the way together or wide apart. ";
    private static final String FEEDBACK_ARM_SYMMETRY = "Move both arms together symmetrically. ";
    private static final String FEEDBACK_ARM_POSITION = "Raise arms fully overhead or bring them down to your sides. ";
    private static final String FEEDBACK_DEFAULT = "Make bigger, more controlled movements!";

    // === Debug Format ===
    private static final String DEBUG_FORMAT = "[JumpingJack] feet=%.3f(%s) leftArm=%.3f rightArm=%.3f(%s) score=%.2f passed=%s%n";

    /**
     * Position of legs during jumping jack movement.
     */
    private enum LegPosition {
        /** Legs are close together */
        CLOSE,
        /** Legs are in transition position */
        TRANSITION,
        /** Legs are wide apart */
        WIDE
    }

    /**
     * Position of arms during jumping jack movement.
     */
    private enum ArmPosition {
        /** Arms are down */
        DOWN,
        /** Arms are in transition position */
        TRANSITION,
        /** Arms are up */
        UP
    }

    /**
     * Evaluates the jumping jacks form in the given pose frame.
     *
     * @param frame the pose frame to evaluate
     * @return the evaluation result containing score and feedback
     */
    @Override
    public StrategyResult evaluate(PoseFrame frame) {

        if (frame == null || frame.isEmpty()) {
            return new StrategyResult(
                    false,
                    ZERO_SCORE,
                    MSG_NO_BODY_DETECTED,
                    DEFAULT_REP_COUNT
            );
        }

        Landmark lAnk   = lm(frame, PoseLandmark.LEFT_ANKLE);
        Landmark rAnk   = lm(frame, PoseLandmark.RIGHT_ANKLE);
        Landmark lWrist = lm(frame, PoseLandmark.LEFT_WRIST);
        Landmark rWrist = lm(frame, PoseLandmark.RIGHT_WRIST);
        Landmark head   = lm(frame, PoseLandmark.NOSE);

        if (missing(lAnk, rAnk, lWrist, rWrist, head)) {
            return new StrategyResult(
                    false,
                    ZERO_SCORE,
                    MSG_MISSING_LANDMARKS,
                    DEFAULT_REP_COUNT
            );
        }

        // === Measurements ===
        double feetDistance = Math.abs(lAnk.getX() - rAnk.getX());
        double leftArmHeight  = lWrist.getY() - head.getY();
        double rightArmHeight = rWrist.getY() - head.getY();

        // === Leg Evaluation (3 Zones) ===
        LegPosition legPos;
        double legScore;

        if (feetDistance <= FEET_CLOSE_MAX) {
            legPos = LegPosition.CLOSE;
            legScore = PERFECT_SCORE;
        } else if (feetDistance >= FEET_WIDE_MIN) {
            legPos = LegPosition.WIDE;
            legScore = PERFECT_SCORE;
        } else {
            // Transition zone - proportional scoring
            legPos = LegPosition.TRANSITION;
            double range = FEET_WIDE_MIN - FEET_CLOSE_MAX;
            double posInRange = feetDistance - FEET_CLOSE_MAX;
            legScore = TRANSITION_BASE_SCORE + TRANSITION_RANGE_MULTIPLIER * (posInRange / range);
        }

        // === Arm Evaluation (3 Zones) - BOTH arms must be in same position ===
        ArmPosition armPos;
        double armScore;

        boolean bothArmsDown = (leftArmHeight >= ARM_DOWN_MIN) &&
                (rightArmHeight >= ARM_DOWN_MIN);
        boolean bothArmsUp   = (leftArmHeight <= ARM_UP_MAX) &&
                (rightArmHeight <= ARM_UP_MAX);

        if (bothArmsDown) {
            armPos = ArmPosition.DOWN;
            armScore = PERFECT_SCORE;
        } else if (bothArmsUp) {
            armPos = ArmPosition.UP;
            armScore = PERFECT_SCORE;
        } else {
            // Transition zone or asymmetric
            armPos = ArmPosition.TRANSITION;
            // Evaluate how close arms are to a clear position
            double avgHeight = (leftArmHeight + rightArmHeight) / AVERAGE_DIVISOR;
            if (avgHeight > ARM_DOWN_MIN) {
                armScore = TRANSITION_SCORE_MEDIUM;  // rather down (stricter!)
            } else if (avgHeight < ARM_UP_MAX) {
                armScore = TRANSITION_SCORE_MEDIUM;  // rather up (stricter!)
            } else {
                armScore = TRANSITION_SCORE_LOW;  // in between (stricter!)
            }
        }

        // === Overall Score ===
        double score = ARM_WEIGHT * armScore + LEG_WEIGHT * legScore;

        // === Position Evaluation ===
        boolean perfectClosed = (armPos == ArmPosition.DOWN) && (legPos == LegPosition.CLOSE);
        boolean perfectOpen = (armPos == ArmPosition.UP) && (legPos == LegPosition.WIDE);

        boolean passed = score >= ACCEPTABLE_SCORE;

        // === Context-aware Feedback ===
        String message = generateFeedback(score, armPos, legPos, perfectClosed, perfectOpen,
                leftArmHeight, rightArmHeight, feetDistance);

        if (DEBUG) {
            System.out.printf(DEBUG_FORMAT,
                    feetDistance, legPos, leftArmHeight, rightArmHeight, armPos, score, passed
            );
        }

        return new StrategyResult(
                passed,
                score,
                message,
                DEFAULT_REP_COUNT
        );
    }

    /**
     * Generates context-aware feedback based on the current form evaluation.
     *
     * @param score the overall form score
     * @param armPos the current arm position
     * @param legPos the current leg position
     * @param perfectClosed whether the closed position is perfect
     * @param perfectOpen whether the open position is perfect
     * @param leftArm left arm height measurement
     * @param rightArm right arm height measurement
     * @param feetDist feet distance measurement
     * @return feedback message for the user
     */
    private String generateFeedback(double score, ArmPosition armPos, LegPosition legPos,
                                    boolean perfectClosed, boolean perfectOpen,
                                    double leftArm, double rightArm, double feetDist) {

        if (score >= GOOD_SCORE) {
            // Good intermediate position - encouraging
            if (armPos == ArmPosition.TRANSITION && legPos != LegPosition.TRANSITION) {
                return FEEDBACK_GOOD_LEGS;
            }
            if (legPos == LegPosition.TRANSITION && armPos != ArmPosition.TRANSITION) {
                return FEEDBACK_GOOD_ARMS;
            }
            return FEEDBACK_GOOD_MOVEMENT;
        }

        if (score >= ACCEPTABLE_SCORE) {
            // Acceptable but improvable
            return FEEDBACK_NOT_BAD;
        }

        // Score < 0.45 - specific tips
        StringBuilder tips = new StringBuilder();

        if (legPos == LegPosition.TRANSITION) {
            tips.append(FEEDBACK_FEET_POSITION);
        }

        if (armPos == ArmPosition.TRANSITION) {
            // Check for asymmetry
            if (Math.abs(leftArm - rightArm) > ARM_ASYMMETRY_THRESHOLD) {
                tips.append(FEEDBACK_ARM_SYMMETRY);
            } else {
                tips.append(FEEDBACK_ARM_POSITION);
            }
        }

        if (tips.length() == EMPTY_TIPS_LENGTH) {
            return FEEDBACK_DEFAULT;
        }

        return tips.toString().trim();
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