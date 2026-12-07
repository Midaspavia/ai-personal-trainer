package ch.zhaw.it.pm3.aipersonaltrainer.utils;

/**
 * Enumeration of all MediaPipe Pose landmarks used by the Python
 * {@code PoseDetectionServer} and the Java analysis pipeline.
 * <p>
 * Each constant corresponds exactly to the integer {@code id} sent in
 * the JSON frames from the pose detection server. The IDs range from
 * {@code 0} (nose) to {@code 32} (right foot index).
 * <p>
 * Use these enums in your strategies to avoid hard-coded numbers:
 *
 * <pre>{@code
 * Landmark leftShoulder =
 *     AngleFinder.getReliable(frame, PoseLandmark.LEFT_SHOULDER.getId(), 0.6, 0.6);
 * }</pre>
 */
public enum PoseLandmark {

    NOSE(0),
    LEFT_EYE_INNER(1),
    LEFT_EYE(2),
    LEFT_EYE_OUTER(3),
    RIGHT_EYE_INNER(4),
    RIGHT_EYE(5),
    RIGHT_EYE_OUTER(6),
    LEFT_EAR(7),
    RIGHT_EAR(8),
    MOUTH_LEFT(9),
    MOUTH_RIGHT(10),

    LEFT_SHOULDER(11),
    RIGHT_SHOULDER(12),
    LEFT_ELBOW(13),
    RIGHT_ELBOW(14),
    LEFT_WRIST(15),
    RIGHT_WRIST(16),
    LEFT_PINKY(17),
    RIGHT_PINKY(18),
    LEFT_INDEX(19),
    RIGHT_INDEX(20),
    LEFT_THUMB(21),
    RIGHT_THUMB(22),

    LEFT_HIP(23),
    RIGHT_HIP(24),
    LEFT_KNEE(25),
    RIGHT_KNEE(26),
    LEFT_ANKLE(27),
    RIGHT_ANKLE(28),
    LEFT_HEEL(29),
    RIGHT_HEEL(30),
    LEFT_FOOT_INDEX(31),
    RIGHT_FOOT_INDEX(32);

    /** Numeric landmark ID as emitted by MediaPipe Pose (0–32). */
    private final int id;

    /**
     * Creates a pose landmark enum constant with its associated numeric ID.
     *
     * @param id the numeric landmark ID
     */
    PoseLandmark(int id) {
        this.id = id;
    }

    /**
     * Returns the numeric landmark ID corresponding to this constant.
     *
     * @return integer ID in the range [0, 32]
     */
    public int getId() {
        return id;
    }

    /**
     * Returns the {@code PoseLandmark} constant for a given numeric ID.
     *
     * @param id integer landmark ID in the range [0, 32]
     * @return the matching {@code PoseLandmark}, or {@code null} if no match exists
     */
    public static PoseLandmark fromId(int id) {
        for (PoseLandmark landmark : values()) {
            if (landmark.id == id) {
                return landmark;
            }
        }
        return null;
    }
}
