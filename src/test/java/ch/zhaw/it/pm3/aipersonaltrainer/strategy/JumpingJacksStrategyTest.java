package ch.zhaw.it.pm3.aipersonaltrainer.strategy;

import ch.zhaw.it.pm3.aipersonaltrainer.model.PoseFrame;
import ch.zhaw.it.pm3.aipersonaltrainer.model.StrategyResult;
import ch.zhaw.it.pm3.aipersonaltrainer.testutils.PoseFrameBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link JumpingJacksStrategy}.
 * <p>
 * Covers:
 * <ul>
 *     <li>Closed / open / transition positions (arms &amp; legs)</li>
 *     <li>Arm asymmetry detection</li>
 *     <li>Handling of missing landmarks</li>
 *     <li>Happy-path with good overall movement</li>
 * </ul>
 *
 * The thresholds and expected feedback are based on the implementation in
 * {@link JumpingJacksStrategy} (three-zone model + context-aware feedback).
 */
class JumpingJacksStrategyTest {

    private static final double DELTA = 0.001;

    private JumpingJacksStrategy strategy;

    @BeforeEach
    void setUp() {
        strategy = new JumpingJacksStrategy();
    }

    // =========================================================
    //  Position Tests: CLOSED / OPEN / TRANSITION
    // =========================================================

    /**
     * Tests evaluation of different jumping jack positions:
     * <ul>
     *     <li>Closed position: feet close together, arms down</li>
     *     <li>Open position: feet wide apart, arms up</li>
     *     <li>Transition: feet in between close &amp; wide</li>
     * </ul>
     *
     * Verifies that:
     * <ul>
     *     <li>Closed and open positions receive high scores and pass</li>
     *     <li>Transition position still passes but with lower score and
     *     feedback focusing on leg/arm improvement</li>
     * </ul>
     */
    @Test
    void testJumpingJackPositions() {
        // ----- CLOSED: feet together, arms down -----
        // feetDistance <= FEET_CLOSE_MAX (0.06), arm heights >= ARM_DOWN_MIN (0.08)
        PoseFrame closedFrame = PoseFrameBuilder.createJumpingJackFrame(
                0.04,   // feetDistance: clearly "close"
                0.12,   // leftArmHeight: clearly below head (arms down)
                0.12    // rightArmHeight
        );

        StrategyResult closedResult = strategy.evaluate(closedFrame);

        assertTrue(closedResult.isPassed(), "Closed position should pass");
        assertTrue(closedResult.getScore() >= 0.8,
                "Closed position should have high score, was: " + closedResult.getScore());
        assertEquals("Good movement - keep going!", closedResult.getMessage(),
                "Closed position should give general good-movement feedback");

        // ----- OPEN: feet wide, arms up -----
        // feetDistance >= FEET_WIDE_MIN (0.18), arm heights <= ARM_UP_MAX (-0.03)
        PoseFrame openFrame = PoseFrameBuilder.createJumpingJackFrame(
                0.25,    // feetDistance: clearly "wide"
                -0.15,   // leftArmHeight: clearly above head (arms up)
                -0.15    // rightArmHeight
        );

        StrategyResult openResult = strategy.evaluate(openFrame);

        assertTrue(openResult.isPassed(), "Open position should pass");
        assertTrue(openResult.getScore() >= 0.8,
                "Open position should have high score, was: " + openResult.getScore());
        assertEquals("Good movement - keep going!", openResult.getMessage(),
                "Open position should give general good-movement feedback");

        // ----- TRANSITION: legs in between close & wide, arms down -----
        // feetDistance between FEET_CLOSE_MAX and FEET_WIDE_MIN -> TRANSITION
        PoseFrame transitionFrame = PoseFrameBuilder.createJumpingJackFrame(
                0.12,   // between 0.06 and 0.18 -> transition for legs
                0.12,   // arms clearly down
                0.12
        );

        StrategyResult transitionResult = strategy.evaluate(transitionFrame);

        assertTrue(transitionResult.isPassed(), "Transition position with good arms should still pass");
        assertTrue(transitionResult.getScore() >= 0.65,
                "Transition with good arms should reach at least GOOD score, was: " + transitionResult.getScore());
        assertEquals("Good arm movement - jump wider!", transitionResult.getMessage(),
                "Transition position should suggest jumping wider");
    }

    // =========================================================
    //  Asymmetry Test
    // =========================================================

    /**
     * Tests detection of arm asymmetry in transition.
     * <p>
     * Scenario:
     * <ul>
     *     <li>Legs in transition zone (neither fully open nor closed)</li>
     *     <li>Arms in transition (not clearly up or down)</li>
     *     <li>Large difference between left and right arm heights</li>
     * </ul>
     *
     * Expected:
     * <ul>
     *     <li>Score below acceptable threshold (score &lt; 0.45) → detailed tips</li>
     *     <li>Feedback contains the arm symmetry hint:
     *     "Move both arms together symmetrically."</li>
     * </ul>
     */
    @Test
    void testJumpingJackArmAsymmetry() {
        // Choose a feet distance in the transition range but close to FEET_CLOSE_MAX
        // to keep the leg score low and overall score < ACCEPTABLE_SCORE.
        PoseFrame asymmetricFrame = PoseFrameBuilder.createJumpingJackFrame(
                0.065,  // slightly above FEET_CLOSE_MAX -> leg TRANSITION with low score
                0.15,   // left arm: clearly below head
                -0.05   // right arm: slightly above head -> strong asymmetry
        );

        StrategyResult result = strategy.evaluate(asymmetricFrame);

        assertFalse(result.isPassed(),
                "Strongly asymmetric arm movement in weak position should not pass");
        assertTrue(result.getScore() < 0.45,
                "Asymmetry scenario should produce score below acceptable threshold, was: " + result.getScore());
        assertTrue(result.getMessage().contains("Move both arms together symmetrically"),
                "Feedback should mention arm symmetry, was: " + result.getMessage());
        // Feet are also in transition -> combined tip
        assertTrue(result.getMessage().contains("Jump with feet all the way together or wide apart"),
                "Feedback should also mention feet position, was: " + result.getMessage());
    }

    // =========================================================
    //  Missing Landmarks / Empty Frame
    // =========================================================

    /**
     * Tests behavior when landmarks are missing or no body is detected.
     *
     * <p>Expected:</p>
     * <ul>
     *     <li>Empty frame → "No body detected for jumping jacks."</li>
     *     <li>Frame with missing critical landmarks → "Missing landmarks for jumping jacks."</li>
     *     <li>In both cases: passed = false, score = 0.0</li>
     * </ul>
     */
    @Test
    void testJumpingJackMissingLandmarks() {
        // ----- Empty frame -----
        PoseFrame emptyFrame = PoseFrameBuilder.createEmptyFrame();
        StrategyResult emptyResult = strategy.evaluate(emptyFrame);

        assertFalse(emptyResult.isPassed(), "Empty frame should not pass");
        assertEquals(0.0, emptyResult.getScore(), DELTA, "Empty frame should have score 0.0");
        assertEquals("No body detected for jumping jacks.", emptyResult.getMessage(),
                "Empty frame should return 'no body detected' message");

        // ----- Incomplete landmarks (using dedicated builder helper) -----
        PoseFrame incompleteFrame = PoseFrameBuilder.createFrameWithMissingLandmarks();
        StrategyResult incompleteResult = strategy.evaluate(incompleteFrame);

        assertFalse(incompleteResult.isPassed(), "Frame with missing landmarks should not pass");
        assertEquals(0.0, incompleteResult.getScore(), DELTA,
                "Missing landmarks should result in score 0.0");
        assertEquals("Missing landmarks for jumping jacks.", incompleteResult.getMessage(),
                "Incomplete frame should return 'missing landmarks' message");
    }

    // =========================================================
    //  Happy-path Test
    // =========================================================

    /**
     * Tests a typical happy-path jumping jack:
     * <ul>
     *     <li>Feet clearly wide apart</li>
     *     <li>Arms clearly overhead</li>
     * </ul>
     *
     * <p>Expected:</p>
     * <ul>
     *     <li>passed = true</li>
     *     <li>score close to 1.0</li>
     *     <li>positive feedback: "Good movement - keep going!"</li>
     * </ul>
     */
    @Test
    void testJumpingJackHappyPath() {
        PoseFrame frame = PoseFrameBuilder.createJumpingJackFrame(
                0.22,   // clearly wide
                -0.20,  // left arm clearly above head
                -0.20   // right arm clearly above head
        );

        StrategyResult result = strategy.evaluate(frame);

        assertTrue(result.isPassed(), "Perfect open jumping jack should pass");
        assertTrue(result.getScore() >= 0.9,
                "Happy-path jumping jack should have very high score, was: " + result.getScore());
        assertEquals("Good movement - keep going!", result.getMessage(),
                "Happy-path jumping jack should yield positive movement feedback");
    }
}