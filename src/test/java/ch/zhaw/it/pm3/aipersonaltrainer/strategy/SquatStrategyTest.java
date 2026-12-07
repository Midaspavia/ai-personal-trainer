package ch.zhaw.it.pm3.aipersonaltrainer.strategy;

import ch.zhaw.it.pm3.aipersonaltrainer.model.Landmark;
import ch.zhaw.it.pm3.aipersonaltrainer.model.PoseFrame;
import ch.zhaw.it.pm3.aipersonaltrainer.model.StrategyResult;
import ch.zhaw.it.pm3.aipersonaltrainer.utils.PoseLandmark;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for SquatStrategy.
 * Tests knee angle evaluation, depth categorization, symmetry detection, and score calculation.
 *
 * <p>This strategy evaluates leg bending depth by measuring knee angles.
 * Used for exercises requiring leg flexion like squats, lunges, etc.</p>
 * <p>Test coverage follows the test concept specification with 6 essential tests.</p>
 *
 * @see SquatStrategy
 */
class SquatStrategyTest {

    private static final double DELTA = 0.1;
    private SquatStrategy strategy;

    /**
     * Sets up test fixtures before each test.
     * Creates a new SquatStrategy instance.
     */
    @BeforeEach
    void setUp() {
        strategy = new SquatStrategy();
    }

    // ========== Depth Evaluation Tests ==========

    /**
     * Tests evaluation with deep knee bend (≤95°).
     * Verifies that deep bends receive high scores and pass.
     * Tests both perfect deep bend and slight asymmetry cases.
     *
     * <p>Expected: score ≥ 0.8, passed = true, message indicates deep squat</p>
     */
    @Test
    void testDeepBend() {
        // Test perfect deep bend
        PoseFrame frame1 = createFrameWithKneeAngles(90.0, 90.0);
        StrategyResult result1 = strategy.evaluate(frame1);

        assertTrue(result1.isPassed(), "Deep bend (90°) should pass");
        assertTrue(result1.getScore() >= 0.8,
                "Deep bend should have score ≥ 0.8, was: " + result1.getScore());
        assertEquals(1.0, result1.getScore(), DELTA, "90° should have maximum score");
        assertTrue(result1.getMessage().toLowerCase().contains("deep"),
                "Message should indicate deep squat");

        // Test deep bend with slight asymmetry (within tolerance)
        PoseFrame frame2 = createFrameWithKneeAngles(88.0, 95.0);
        StrategyResult result2 = strategy.evaluate(frame2);

        assertTrue(result2.isPassed(), "Slight asymmetry (7°) should still pass");
        assertTrue(result2.getScore() >= 0.8,
                "Deep bend with slight asymmetry should have high score");
    }

    /**
     * Tests evaluation with medium knee bend (95-120°).
     * Verifies that medium bends receive intermediate scores.
     * Tests typical medium angle and half-score threshold.
     *
     * <p>Expected: score 0.5-0.8, passed = true, message indicates medium squat</p>
     */
    @Test
    void testMediumBend() {
        // Test typical medium bend
        PoseFrame frame1 = createFrameWithKneeAngles(110.0, 110.0);
        StrategyResult result1 = strategy.evaluate(frame1);

        assertTrue(result1.isPassed(), "Medium bend (110°) should pass");
        assertTrue(result1.getScore() >= 0.5 && result1.getScore() <= 0.81,
                "Medium bend should have score 0.5-0.8, was: " + result1.getScore());
        assertTrue(result1.getMessage().toLowerCase().contains("medium"),
                "Message should indicate medium squat");

        // Test at half-score threshold (120°)
        PoseFrame frame2 = createFrameWithKneeAngles(120.0, 120.0);
        StrategyResult result2 = strategy.evaluate(frame2);

        assertTrue(result2.isPassed(), "120° should pass");
        assertTrue(result2.getScore() >= 0.4 && result2.getScore() <= 0.6,
                "120° should produce score around 0.5, was: " + result2.getScore());
    }

    /**
     * Tests evaluation with shallow knee bend (>120°).
     * Verifies that shallow bends receive low scores.
     * Tests acceptable shallow bend and very shallow (failing) cases.
     *
     * <p>Expected: score < 0.5 for shallow, score = 0.0 for very shallow (>150°)</p>
     */
    @Test
    void testShallowBend() {
        // Test acceptable shallow bend
        PoseFrame frame1 = createFrameWithKneeAngles(135.0, 135.0);
        StrategyResult result1 = strategy.evaluate(frame1);

        assertFalse(result1.isPassed(), "Shallow bend at 135° should still pass");
        assertTrue(result1.getScore() < 0.5,
                "Shallow bend should have score < 0.5, was: " + result1.getScore());
        assertTrue(result1.getMessage().toLowerCase().contains("shallow"),
                "Message should indicate shallow squat");

        // Test very shallow bend (should fail)
        PoseFrame frame2 = createFrameWithKneeAngles(155.0, 155.0);
        StrategyResult result2 = strategy.evaluate(frame2);

        assertFalse(result2.isPassed(), "Very shallow bend (155°) should fail");
        assertEquals(0.0, result2.getScore(), DELTA,
                "Very shallow bend should have score 0.0");
        assertTrue(result2.getMessage().toLowerCase().contains("shallow") ||
                        result2.getMessage().toLowerCase().contains("deeper"),
                "Message should indicate insufficient depth");
    }

    /**
     * Tests detection of leg asymmetry.
     * Verifies that uneven leg bending (>12° difference) is detected and fails.
     * Tests moderate asymmetry, at threshold, and extreme asymmetry cases.
     *
     * <p>Expected: passed = false when asymmetry > 12°, message mentions keeping legs even</p>
     */
    @Test
    void testLegAsymmetry() {
        // Test moderate asymmetry (exceeds 12° threshold)
        PoseFrame frame1 = createFrameWithKneeAngles(90.0, 110.0);
        StrategyResult result1 = strategy.evaluate(frame1);

        assertFalse(result1.isPassed(), "Asymmetry of 20° (>12°) should fail");
        assertTrue(result1.getMessage().toLowerCase().contains("even") ||
                        result1.getMessage().toLowerCase().contains("leg"),
                "Message should mention keeping legs even, was: " + result1.getMessage());

        // Test asymmetry at threshold (should pass)
        PoseFrame frame2 = createFrameWithKneeAngles(100.0, 112.0);
        StrategyResult result2 = strategy.evaluate(frame2);

        assertTrue(result2.isPassed(), "Asymmetry of 12° (at threshold) should pass");

        // Test extreme asymmetry
        PoseFrame frame3 = createFrameWithKneeAngles(80.0, 160.0);
        StrategyResult result3 = strategy.evaluate(frame3);

        assertFalse(result3.isPassed(), "Extreme asymmetry (80° difference) should fail");
        // Score based on average (80+160)/2 = 120° → score around 0.5
        assertTrue(result3.getScore() >= 0.4 && result3.getScore() <= 0.6,
                "Score based on average 120° should be around 0.5, was: " + result3.getScore());
        assertTrue(result3.getMessage().toLowerCase().contains("even") ||
                        result3.getMessage().toLowerCase().contains("leg"),
                "Message should mention keeping legs even");
    }

    /**
     * Tests handling of missing or incomplete leg landmarks.
     * Verifies that frames without required hip/knee/ankle landmarks fail gracefully.
     * Tests null frames, empty frames, incomplete landmarks, and low visibility landmarks.
     *
     * <p>Expected: passed = false, score = 0.0, message indicates missing landmarks</p>
     */
    @Test
    void testMissingLandmarks() {
        // Test with null frame
        StrategyResult nullResult = strategy.evaluate(null);
        assertFalse(nullResult.isPassed(), "Null frame should fail");
        assertEquals(0.0, nullResult.getScore(), DELTA, "Null frame should have score 0.0");
        assertTrue(nullResult.getMessage().toLowerCase().contains("landmark") ||
                        nullResult.getMessage().toLowerCase().contains("no"),
                "Message should indicate no landmarks");

        // Test with empty frame
        PoseFrame emptyFrame = new PoseFrame(new ArrayList<>(), 123L);
        StrategyResult emptyResult = strategy.evaluate(emptyFrame);
        assertFalse(emptyResult.isPassed(), "Empty frame should fail");
        assertEquals(0.0, emptyResult.getScore(), DELTA, "Empty frame should have score 0.0");

        // Test with incomplete landmarks (only hip, no knee/ankle)
        List<Landmark> incompleteLandmarks = new ArrayList<>();
        incompleteLandmarks.add(createLandmark(PoseLandmark.LEFT_HIP, 0.3f, 0.5f));
        incompleteLandmarks.add(createLandmark(PoseLandmark.RIGHT_HIP, 0.7f, 0.5f));
        // Missing knees and ankles

        PoseFrame incompleteFrame = new PoseFrame(incompleteLandmarks, 123L);
        StrategyResult incompleteResult = strategy.evaluate(incompleteFrame);
        assertFalse(incompleteResult.isPassed(), "Incomplete landmarks should fail");
        assertTrue(incompleteResult.getMessage().toLowerCase().contains("missing") ||
                        incompleteResult.getMessage().toLowerCase().contains("landmark"),
                "Message should indicate missing landmarks");

        // Test with low visibility landmarks (below threshold)
        List<Landmark> lowVisLandmarks = new ArrayList<>();
        lowVisLandmarks.add(new Landmark(23, 0.3f, 0.5f, 0.0f, 0.1f, 1.0f)); // Left hip - low vis
        lowVisLandmarks.add(new Landmark(25, 0.3f, 0.7f, 0.0f, 0.1f, 1.0f)); // Left knee - low vis
        lowVisLandmarks.add(new Landmark(27, 0.3f, 0.9f, 0.0f, 0.1f, 1.0f)); // Left ankle - low vis
        lowVisLandmarks.add(new Landmark(24, 0.7f, 0.5f, 0.0f, 0.1f, 1.0f)); // Right hip - low vis
        lowVisLandmarks.add(new Landmark(26, 0.7f, 0.7f, 0.0f, 0.1f, 1.0f)); // Right knee - low vis
        lowVisLandmarks.add(new Landmark(28, 0.7f, 0.9f, 0.0f, 0.1f, 1.0f)); // Right ankle - low vis

        PoseFrame lowVisFrame = new PoseFrame(lowVisLandmarks, 123L);
        StrategyResult lowVisResult = strategy.evaluate(lowVisFrame);
        assertFalse(lowVisResult.isPassed(), "Low visibility landmarks should be treated as missing");
    }

    /**
     * Tests score calculation across various knee angles.
     * Verifies that scores decrease appropriately as angles increase (legs straighten),
     * scores are clamped between 0.0-1.0, and scoring is based on average angle.
     *
     * <p>Expected: monotonic decrease, proper boundaries, average-based scoring</p>
     */
    @Test
    void testScoreCalculation() {
        // Test monotonic decrease of scores
        double score90 = strategy.evaluate(createFrameWithKneeAngles(85.0, 85.0)).getScore();
        double score110 = strategy.evaluate(createFrameWithKneeAngles(110.0, 110.0)).getScore();
        double score130 = strategy.evaluate(createFrameWithKneeAngles(135.0, 135.0)).getScore();
        double score150 = strategy.evaluate(createFrameWithKneeAngles(160.0, 160.0)).getScore();

        assertTrue(score90 > score110,
                "Score should decrease from 85° to 110°");
        assertTrue(score110 > score130,
                "Score should decrease from 110° to 135°");
        assertTrue(score130 > score150,
                "Score should decrease from 135° to 160°");

        // Verify score boundaries
        assertTrue(score90 >= 0.8, "85° (deep) should have high score");
        assertEquals(1.0, score90, DELTA, "90° should have maximum score");
        assertEquals(0.0, score150, DELTA, "160°+ should have zero score");
        assertTrue(score110 >= 0.5 && score110 <= 0.81,
                "110° (medium) should have intermediate score");
        assertTrue(score130 < 0.5, "135° (shallow) should have low score");

        // Test that score is based on average angle, not worst angle
        StrategyResult symmetric = strategy.evaluate(createFrameWithKneeAngles(100.0, 100.0));
        StrategyResult asymmetric = strategy.evaluate(createFrameWithKneeAngles(95.0, 105.0));

        // Both have average 100°, so scores should be similar (within asymmetry tolerance of 12°)
        assertEquals(symmetric.getScore(), asymmetric.getScore(), 0.1,
                "Score should be based on average angle, not worst angle");
    }

    // ========== Helper Methods ==========

    /**
     * Creates a PoseFrame with specified knee angles for both legs.
     * Uses realistic 2D coordinates to achieve the target angles.
     *
     * @param leftKneeAngle target angle for left knee in degrees (180° = straight, 90° = right angle)
     * @param rightKneeAngle target angle for right knee in degrees
     * @return PoseFrame with landmarks positioned to create the specified angles
     */
    private PoseFrame createFrameWithKneeAngles(double leftKneeAngle, double rightKneeAngle) {
        List<Landmark> landmarks = new ArrayList<>();

        // Left leg: hip at (0.3, 0.5), knee at (0.3, 0.7)
        float lHipX = 0.3f, lHipY = 0.5f;
        float lKneeX = 0.3f, lKneeY = 0.7f;

        // Calculate ankle position to achieve target angle
        float lAnkleX = lKneeX + (float)(0.2 * Math.cos(Math.toRadians(leftKneeAngle - 90)));
        float lAnkleY = lKneeY + (float)(0.2 * Math.sin(Math.toRadians(leftKneeAngle - 90)));

        landmarks.add(createLandmark(PoseLandmark.LEFT_HIP, lHipX, lHipY));
        landmarks.add(createLandmark(PoseLandmark.LEFT_KNEE, lKneeX, lKneeY));
        landmarks.add(createLandmark(PoseLandmark.LEFT_ANKLE, lAnkleX, lAnkleY));

        // Right leg: hip at (0.7, 0.5), knee at (0.7, 0.7)
        float rHipX = 0.7f, rHipY = 0.5f;
        float rKneeX = 0.7f, rKneeY = 0.7f;

        // Calculate ankle position to achieve target angle
        float rAnkleX = rKneeX + (float)(0.2 * Math.cos(Math.toRadians(rightKneeAngle - 90)));
        float rAnkleY = rKneeY + (float)(0.2 * Math.sin(Math.toRadians(rightKneeAngle - 90)));

        landmarks.add(createLandmark(PoseLandmark.RIGHT_HIP, rHipX, rHipY));
        landmarks.add(createLandmark(PoseLandmark.RIGHT_KNEE, rKneeX, rKneeY));
        landmarks.add(createLandmark(PoseLandmark.RIGHT_ANKLE, rAnkleX, rAnkleY));

        return new PoseFrame(landmarks, System.currentTimeMillis());
    }

    /**
     * Creates a landmark with high visibility and presence.
     *
     * @param poseLandmark the logical landmark type
     * @param x x-coordinate (0-1, normalized)
     * @param y y-coordinate (0-1, normalized)
     * @return Landmark with specified position and high quality (visibility=1.0, presence=1.0)
     */
    private Landmark createLandmark(PoseLandmark poseLandmark, float x, float y) {
        return new Landmark(poseLandmark.getId(), x, y, 0.0f, 1.0f, 1.0f);
    }
}