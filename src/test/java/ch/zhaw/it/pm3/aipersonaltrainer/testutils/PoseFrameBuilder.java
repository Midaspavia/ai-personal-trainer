package ch.zhaw.it.pm3.aipersonaltrainer.testutils;

import ch.zhaw.it.pm3.aipersonaltrainer.model.Landmark;
import ch.zhaw.it.pm3.aipersonaltrainer.model.PoseFrame;
import ch.zhaw.it.pm3.aipersonaltrainer.utils.AngleFinder;

import java.util.ArrayList;
import java.util.List;

/**
 * Test utility class for creating PoseFrame objects with specific configurations.
 * Simplifies test data creation by providing factory methods for common exercise poses.
 */
public class PoseFrameBuilder {

    // MediaPipe Landmark IDs
    private static final int NOSE = 0;
    private static final int LEFT_SHOULDER = 11;
    private static final int RIGHT_SHOULDER = 12;
    private static final int LEFT_ELBOW = 13;
    private static final int RIGHT_ELBOW = 14;
    private static final int LEFT_WRIST = 15;
    private static final int RIGHT_WRIST = 16;
    private static final int LEFT_HIP = 23;
    private static final int RIGHT_HIP = 24;
    private static final int LEFT_KNEE = 25;
    private static final int RIGHT_KNEE = 26;
    private static final int LEFT_ANKLE = 27;
    private static final int RIGHT_ANKLE = 28;

    // Default visibility and presence values for reliable landmarks
    private static final float DEFAULT_VISIBILITY = 0.95f;
    private static final float DEFAULT_PRESENCE = 0.98f;

    /**
     * Creates a PoseFrame for squat testing with specified knee angles.
     *
     * @param leftKneeAngle desired angle for left knee in degrees
     * @param rightKneeAngle desired angle for right knee in degrees
     * @return PoseFrame with landmarks positioned to achieve the specified knee angles
     */
    public static PoseFrame createSquatFrame(double leftKneeAngle, double rightKneeAngle) {
        List<Landmark> landmarks = new ArrayList<>();

        // Fixed hip/ankle positions (same as before)
        float hipY = 0.3f;
        float ankleY = 0.8f;

        float leftHipX = 0.45f;
        float leftAnkleX = 0.45f;

        float rightHipX = 0.55f;
        float rightAnkleX = 0.55f;

        // We keep the knee at a fixed height between hip and ankle.
        // All "bending" happens by moving the knee left/right.
        float kneeY = 0.55f;

        // Find knee X positions that produce the desired angles
        float leftKneeX = findKneeXForAngle(leftKneeAngle, leftHipX, hipY, leftAnkleX, ankleY, kneeY, true);
        float rightKneeX = findKneeXForAngle(rightKneeAngle, rightHipX, hipY, rightAnkleX, ankleY, kneeY, false);

        Landmark leftHip   = new Landmark(LEFT_HIP,   leftHipX, hipY,   0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE);
        Landmark leftKnee  = new Landmark(LEFT_KNEE,  leftKneeX, kneeY, 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE);
        Landmark leftAnkle = new Landmark(LEFT_ANKLE, leftAnkleX, ankleY, 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE);

        Landmark rightHip   = new Landmark(RIGHT_HIP,   rightHipX, hipY,   0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE);
        Landmark rightKnee  = new Landmark(RIGHT_KNEE,  rightKneeX, kneeY, 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE);
        Landmark rightAnkle = new Landmark(RIGHT_ANKLE, rightAnkleX, ankleY, 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE);

        // Add landmarks to list (only legs needed for squats)
        landmarks.add(leftHip);
        landmarks.add(leftKnee);
        landmarks.add(leftAnkle);
        landmarks.add(rightHip);
        landmarks.add(rightKnee);
        landmarks.add(rightAnkle);

        return new PoseFrame(landmarks, System.currentTimeMillis());
    }


    /**
     * Calculates elbow position to achieve a specific elbow angle.
     * @param shoulderX known shoulder X position
     * @param shoulderY known shoulder Y position
     * @param wristX known wrist X position
     * @param wristY known wrist Y position
     * @param angleDegrees desired inner elbow angle in degrees
     * @param isLeft whether this is the left arm
     * @return float array with [elbowX, elbowY]
     */
    private static float[] calculateElbowPosition(
            float shoulderX, float shoulderY,
            float wristX, float wristY,
            double angleDegrees, boolean isLeft
    ) {
        double upperArmLength = 0.18;
        double lowerArmLength = 0.18;
        double angleRad = Math.toRadians(angleDegrees);

        double dx = wristX - shoulderX;
        double dy = wristY - shoulderY;
        double dist = Math.sqrt(dx * dx + dy * dy);

        double baseAngle = Math.atan2(dy, dx);
        double elbowAngle = isLeft ? baseAngle + angleRad : baseAngle - angleRad;

        float elbowX = (float) (shoulderX + upperArmLength * Math.cos(elbowAngle));
        float elbowY = (float) (shoulderY + upperArmLength * Math.sin(elbowAngle));
        return new float[]{elbowX, elbowY};
    }

    /**
     * Creates a PoseFrame for push-up testing with specified elbow angles and back angle.
     *
     * @param leftElbowAngle desired inner angle for left elbow in degrees
     * @param rightElbowAngle desired inner angle for right elbow in degrees
     * @param backAngle desired back angle in degrees (180 = straight)
     * @return PoseFrame with landmarks positioned for push-up pose
     */
    public static PoseFrame createPushUpFrame(double leftElbowAngle, double rightElbowAngle, double backAngle) {
        List<Landmark> landmarks = new ArrayList<>();

        float leftShoulderX = 0.4f, leftShoulderY = 0.3f;
        float rightShoulderX = 0.6f, rightShoulderY = 0.3f;
        float leftWristX = 0.3f, leftWristY = 0.7f;
        float rightWristX = 0.7f, rightWristY = 0.7f;

        float bodyTilt = (float) ((180.0 - backAngle) / 180.0 * 0.1);

        landmarks.add(new Landmark(NOSE, 0.5f, 0.2f + bodyTilt, 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE));
        landmarks.add(new Landmark(LEFT_SHOULDER, leftShoulderX, leftShoulderY + bodyTilt, 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE));
        landmarks.add(new Landmark(RIGHT_SHOULDER, rightShoulderX, rightShoulderY + bodyTilt, 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE));

        float[] leftElbow = calculateElbowPosition(leftShoulderX, leftShoulderY, leftWristX, leftWristY, leftElbowAngle, true);
        float[] rightElbow = calculateElbowPosition(rightShoulderX, rightShoulderY, rightWristX, rightWristY, rightElbowAngle, false);

        landmarks.add(new Landmark(LEFT_ELBOW, leftElbow[0], leftElbow[1], 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE));
        landmarks.add(new Landmark(RIGHT_ELBOW, rightElbow[0], rightElbow[1], 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE));
        landmarks.add(new Landmark(LEFT_WRIST, leftWristX, leftWristY, 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE));
        landmarks.add(new Landmark(RIGHT_WRIST, rightWristX, rightWristY, 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE));

        float hipX = 0.5f;
        float hipY = 0.5f + bodyTilt * 2;
        float ankleX = (float) (hipX + 0.1 * Math.sin(Math.toRadians(180.0 - backAngle)));
        float ankleY = (float) (hipY + 0.3 * Math.cos(Math.toRadians(180.0 - backAngle)));

        landmarks.add(new Landmark(LEFT_HIP, hipX, hipY, 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE));
        landmarks.add(new Landmark(LEFT_ANKLE, ankleX, ankleY, 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE));

        return new PoseFrame(landmarks, System.currentTimeMillis());
    }

    /**
     * Creates a PoseFrame for jumping jack testing with specified feet distance and arm heights.
     *
     * @param feetDistance horizontal distance between ankles (0.0-0.3)
     * @param leftArmHeight vertical position of left wrist relative to head (negative = above)
     * @param rightArmHeight vertical position of right wrist relative to head (negative = above)
     * @return PoseFrame with landmarks positioned for jumping jack pose
     */
    public static PoseFrame createJumpingJackFrame(double feetDistance, double leftArmHeight, double rightArmHeight) {
        List<Landmark> landmarks = new ArrayList<>();

        float centerX = 0.5f;
        float headY = 0.2f;

        // Head
        landmarks.add(new Landmark(NOSE, centerX, headY, 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE));

        // Arms - height relative to head
        landmarks.add(new Landmark(LEFT_WRIST, centerX - 0.2f, headY + (float) leftArmHeight, 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE));
        landmarks.add(new Landmark(RIGHT_WRIST, centerX + 0.2f, headY + (float) rightArmHeight, 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE));

        // Legs - ankles positioned based on feet distance
        float leftAnkleX = (float) (centerX - (feetDistance / 2));
        float rightAnkleX = (float) (centerX + (feetDistance / 2));
        landmarks.add(new Landmark(LEFT_ANKLE, leftAnkleX, 0.8f, 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE));
        landmarks.add(new Landmark(RIGHT_ANKLE, rightAnkleX, 0.8f, 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE));

        return new PoseFrame(landmarks, System.currentTimeMillis());
    }

    /**
     * Creates an empty PoseFrame with no landmarks.
     * Useful for testing error handling.
     *
     * @return empty PoseFrame
     */
    public static PoseFrame createEmptyFrame() {
        return new PoseFrame(new ArrayList<>(), System.currentTimeMillis());
    }

    /**
     * Creates a PoseFrame with some landmarks missing.
     * Useful for testing error handling when body parts are not visible.
     *
     * @return PoseFrame with incomplete landmark data
     */
    public static PoseFrame createFrameWithMissingLandmarks() {
        List<Landmark> landmarks = new ArrayList<>();

        // Only add some landmarks, leave critical ones missing
        landmarks.add(new Landmark(NOSE, 0.5f, 0.2f, 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE));
        landmarks.add(new Landmark(LEFT_SHOULDER, 0.4f, 0.3f, 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE));
        // Missing: LEFT_HIP, LEFT_KNEE, LEFT_ANKLE (critical for squats)

        return new PoseFrame(landmarks, System.currentTimeMillis());
    }

    /**
     * Creates a PoseFrame with landmarks that have low visibility.
     * Useful for testing visibility threshold filtering.
     *
     * @return PoseFrame with low-visibility landmarks
     */
    public static PoseFrame createLowVisibilityFrame() {
        List<Landmark> landmarks = new ArrayList<>();

        // Add landmarks with low visibility (below threshold)
        float lowVisibility = 0.1f;
        landmarks.add(new Landmark(LEFT_HIP, 0.45f, 0.3f, 0.0f, lowVisibility, DEFAULT_PRESENCE));
        landmarks.add(new Landmark(LEFT_KNEE, 0.45f, 0.5f, 0.0f, lowVisibility, DEFAULT_PRESENCE));
        landmarks.add(new Landmark(LEFT_ANKLE, 0.45f, 0.8f, 0.0f, lowVisibility, DEFAULT_PRESENCE));

        return new PoseFrame(landmarks, System.currentTimeMillis());
    }

    // === Helper Methods ===

    /**
     * finds knee x position for angle
     * @param desiredAngleDeg
     * @param hipX
     * @param hipY
     * @param ankleX
     * @param ankleY
     * @param kneeY
     * @param isLeft
     * @return
     */
    private static float findKneeXForAngle(double desiredAngleDeg,
                                           float hipX, float hipY,
                                           float ankleX, float ankleY,
                                           float kneeY,
                                           boolean isLeft) {

        // Clamp desired angle to a safe range
        desiredAngleDeg = Math.max(90.0, Math.min(179.0, desiredAngleDeg));

        // We move the knee horizontally away from the hip:
        // offset = 0   → straight leg (≈180°)
        // offset > 0   → bent leg (angle decreases)
        double minOffset = 0.0;
        double maxOffset = 0.35; // reasonable maximum spread

        float bestX = hipX;

        for (int i = 0; i < 30; i++) { // 30 iterations is plenty for tests
            double midOffset = (minOffset + maxOffset) / 2.0;

            float kneeX = isLeft
                    ? (float) (hipX - midOffset)
                    : (float) (hipX + midOffset);

            Landmark hip   = new Landmark(0, hipX,  hipY,   0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE);
            Landmark knee  = new Landmark(0, kneeX, kneeY,  0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE);
            Landmark ankle = new Landmark(0, ankleX, ankleY, 0.0f, DEFAULT_VISIBILITY, DEFAULT_PRESENCE);

            double angle = AngleFinder.findAngle2D(hip, knee, ankle);

            bestX = kneeX;

            // If it's still too straight (angle too big), we need to bend more -> increase offset
            if (angle > desiredAngleDeg) {
                minOffset = midOffset;
            } else {
                maxOffset = midOffset;
            }
        }

        return bestX;
    }

    /**
     * Calculates elbow X-position to achieve a specific elbow angle for push-ups.
     *
     * @param elbowAngle desired inner elbow angle in degrees
     * @param isLeft whether this is the left arm
     * @return X-coordinate for elbow landmark
     */
    private static double calculateElbowPositionX(double elbowAngle, boolean isLeft) {
        // Shoulder at 0.4 (left) or 0.6 (right), wrist at 0.3 (left) or 0.7 (right)
        // Elbow position depends on angle

        double shoulderX = isLeft ? 0.4 : 0.6;

        // Deeper bends (larger angles) -> elbow closer to shoulder
        double normalized = elbowAngle / 90.0; // 0.0 to 1.0+
        double bendFactor = Math.min(normalized * 0.5, 0.5); // Max 50% movement

        double elbowX = isLeft ?
                shoulderX - (0.1 * bendFactor) :
                shoulderX + (0.1 * bendFactor);

        return elbowX;
    }
}