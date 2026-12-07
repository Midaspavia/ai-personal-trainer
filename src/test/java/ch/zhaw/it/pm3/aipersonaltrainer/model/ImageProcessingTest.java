package ch.zhaw.it.pm3.aipersonaltrainer.model;

import ch.zhaw.it.pm3.aipersonaltrainer.strategy.Strategy;
import ch.zhaw.it.pm3.aipersonaltrainer.testutils.PoseFrameBuilder;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for {@link ImageProcessing}.
 *
 * Verifies:
 * - Constructor validation
 * - Getter methods
 * - Handling of empty frames
 * - Evaluation with valid frames
 * - Aggregation across multiple strategies
 * - Perfect score detection
 * - Missing landmarks handling
 * - Failure feedback generation
 * - Tip extraction from messages
 */
class ImageProcessingTest {

    private static final double DELTA = 1e-6;

    /**
     * Helper: builds an {@link ImageProcessing} instance with a
     * defined order of strategies.
     *
     * ImageProcessing has a constructor ImageProcessing(ImageDetection, List<Strategy>)
     */
    private ImageProcessing createImageProcessing(List<Strategy> strategies) {
        // Pass null for ImageDetection to avoid starting a real server in tests
        return new ImageProcessing(null, strategies);
    }

    // ========== Constructor Validation Tests ==========

    /**
     * Tests that constructor throws IllegalArgumentException when strategies list is null.
     */
    @Test
    void testConstructorWithNullStrategies() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new ImageProcessing(null, null),
                "Constructor should throw IllegalArgumentException for null strategies"
        );
        assertTrue(exception.getMessage().contains("cannot be null") ||
                        exception.getMessage().contains("Strategies"),
                "Exception message should mention strategies, was: " + exception.getMessage());
    }

    /**
     * Tests that constructor throws IllegalArgumentException when strategies list is empty.
     */
    @Test
    void testConstructorWithEmptyStrategies() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> new ImageProcessing(null, new ArrayList<>()),
                "Constructor should throw IllegalArgumentException for empty strategies"
        );
        assertTrue(exception.getMessage().contains("cannot be null") ||
                        exception.getMessage().contains("empty") ||
                        exception.getMessage().contains("Strategies"),
                "Exception message should mention empty strategies, was: " + exception.getMessage());
    }

    // ========== Getter Methods Tests ==========

    /**
     * Tests getImageDetection() returns the injected ImageDetection instance.
     */
    @Test
    void testGetImageDetection() {
        Strategy dummy = f -> new StrategyResult(true, 1.0, "Test");
        ImageProcessing processing = createImageProcessing(List.of(dummy));

        ImageDetection result = processing.getImageDetection();
        // In our tests, we pass null, so should be null
        assertNull(result, "ImageDetection should be null as we passed null in constructor");
    }

    /**
     * Tests getStrategies() returns an immutable copy of strategies.
     */
    @Test
    void testGetStrategies() {
        Strategy s1 = f -> new StrategyResult(true, 0.8, "S1");
        Strategy s2 = f -> new StrategyResult(true, 0.9, "S2");

        ImageProcessing processing = createImageProcessing(List.of(s1, s2));

        List<Strategy> strategies = processing.getStrategies();

        assertNotNull(strategies, "Strategies list should not be null");
        assertEquals(2, strategies.size(), "Should return both strategies");
        assertTrue(strategies.contains(s1), "Should contain first strategy");
        assertTrue(strategies.contains(s2), "Should contain second strategy");

        // Test immutability - should throw exception when trying to modify
        assertThrows(UnsupportedOperationException.class,
                () -> strategies.add(f -> new StrategyResult(true, 1.0, "S3")),
                "Returned list should be immutable");
    }

    // ========== Empty Frame Tests ==========

    /**
     * Test: empty frame -> "No person detected", score 0, no exception.
     */
    @Test
    void testEvaluateWithEmptyFrame() {
        PoseFrame emptyFrame = PoseFrameBuilder.createEmptyFrame();

        // Dummy strategy -- should not be called for empty frames
        Strategy dummy = f -> new StrategyResult(true, 1.0, "Should not be used");
        ImageProcessing processing = createImageProcessing(List.of(dummy));

        Feedback feedback = processing.evaluate(emptyFrame);

        assertNotNull(feedback);
        assertEquals(0.0, feedback.getScore(), DELTA);
        assertNotNull(feedback.getSummaryMessage());
        String summary = feedback.getSummaryMessage().toLowerCase();
        assertTrue(summary.contains("no person detected") || summary.contains("position yourself"),
                "Expected a 'no person detected' style summary, was: " + feedback.getSummaryMessage());
        assertNotNull(feedback.getStrategyResult(), "Expected strategy result map");
        assertTrue(feedback.getStrategyResult().isEmpty(), "No per-strategy details expected for empty frame");
    }

    /**
     * Test: null frame should be treated like empty frame.
     */
    @Test
    void testEvaluateWithNullFrame() {
        Strategy dummy = f -> new StrategyResult(true, 1.0, "Should not be used");
        ImageProcessing processing = createImageProcessing(List.of(dummy));

        Feedback feedback = processing.evaluate(null);

        assertNotNull(feedback, "Feedback should not be null even for null frame");
        assertEquals(0.0, feedback.getScore(), DELTA, "Score should be 0 for null frame");
        assertTrue(feedback.getSummaryMessage().toLowerCase().contains("no person") ||
                        feedback.getSummaryMessage().toLowerCase().contains("position"),
                "Should indicate no person detected");
    }

    // ========== Valid Frame Tests ==========

    /**
     * Test: valid frame with one strategy.
     * StrategyResult is forwarded and the summary is sensibly set.
     */
    @Test
    void testEvaluateWithValidFrame() {
        PoseFrame frame = PoseFrameBuilder.createSquatFrame(100, 100);

        Strategy strategy = f -> new StrategyResult(true, 0.75, "Good form");

        ImageProcessing processing = createImageProcessing(List.of(strategy));

        Feedback feedback = processing.evaluate(frame);

        assertNotNull(feedback);
        assertEquals(0.75, feedback.getScore(), DELTA);
        assertNotNull(feedback.getStrategyResult(), "Expected strategy result map");
        assertFalse(feedback.getStrategyResult().isEmpty(), "There should be at least one detailed result");

        String summary = feedback.getSummaryMessage();
        assertNotNull(summary);
        String lower = summary.toLowerCase();
        assertTrue(lower.contains("score") || lower.contains("overall") || lower.contains("passed"),
                "Summary should mention the overall result, was: " + summary);
        // Score may be formatted as percentage (e.g. 75% or 75.00%). Accept several formats
        assertTrue(summary.contains("0.75") || summary.contains("75") || summary.contains("75%"),
                "Summary should reference the score, was: " + summary);
    }

    /**
     * Test: aggregation of multiple strategies.
     * Three strategies with 0.8, 0.6 and 1.0 -> avg = 0.8.
     */
    @Test
    void testMultipleStrategiesAggregation() {
        PoseFrame frame = PoseFrameBuilder.createSquatFrame(100, 100);

        Strategy s1 = f -> new StrategyResult(true, 0.8, "OK 1");
        Strategy s2 = f -> new StrategyResult(true, 0.6, "OK 2");
        Strategy s3 = f -> new StrategyResult(true, 1.0, "OK 3");

        ImageProcessing processing = createImageProcessing(List.of(s1, s2, s3));

        Feedback feedback = processing.evaluate(frame);

        assertEquals(0.8, feedback.getScore(), DELTA,
                "Overall score should be the average of 0.8, 0.6 and 1.0 (0.8)");

        String summary = feedback.getSummaryMessage();
        assertNotNull(summary);
        assertTrue(summary.contains("0.80") || summary.contains("0.8") || summary.contains("80"),
                "Summary should contain formatted score around 0.8, was: " + summary);

        // All strategies should appear in the details
        assertNotNull(feedback.getStrategyResult(), "Expected strategy result map");
        assertEquals(3, feedback.getStrategyResult().size(),
                "Details should contain one entry per strategy");
    }

    // ========== Perfect Score Tests ==========

    /**
     * Test: perfect score (all passed, score >= 0.60) generates "Perfect! Excellent form" message.
     */
    @Test
    void testPerfectScoreFeedback() {
        PoseFrame frame = PoseFrameBuilder.createSquatFrame(90, 90);

        // All strategies pass with high score
        Strategy s1 = f -> new StrategyResult(true, 0.95, "Excellent");
        Strategy s2 = f -> new StrategyResult(true, 0.85, "Great");

        ImageProcessing processing = createImageProcessing(List.of(s1, s2));

        Feedback feedback = processing.evaluate(frame);

        double expectedScore = (0.95 + 0.85) / 2.0; // = 0.90
        assertEquals(expectedScore, feedback.getScore(), DELTA);

        String summary = feedback.getSummaryMessage().toLowerCase();
        assertTrue(summary.contains("perfect") || summary.contains("excellent"),
                "Perfect score should generate 'Perfect! Excellent form' message, was: " +
                        feedback.getSummaryMessage());
    }

    /**
     * Test: passed but not perfect (all passed, score < 0.60) generates "Passed" message.
     */
    @Test
    void testPassedButNotPerfectFeedback() {
        PoseFrame frame = PoseFrameBuilder.createSquatFrame(120, 120);

        // All strategies pass but with lower scores
        Strategy s1 = f -> new StrategyResult(true, 0.50, "OK");
        Strategy s2 = f -> new StrategyResult(true, 0.40, "Acceptable");

        ImageProcessing processing = createImageProcessing(List.of(s1, s2));

        Feedback feedback = processing.evaluate(frame);

        double expectedScore = (0.50 + 0.40) / 2.0; // = 0.45 (< 0.60)
        assertEquals(expectedScore, feedback.getScore(), DELTA);

        String summary = feedback.getSummaryMessage().toLowerCase();
        assertTrue(summary.contains("passed") && !summary.contains("perfect"),
                "Should generate 'Passed' message without 'Perfect', was: " +
                        feedback.getSummaryMessage());
    }

    // ========== Missing Landmarks Tests ==========

    /**
     * Test: all strategies fail due to missing landmarks -> "Full body must be visible" message.
     */
    @Test
    void testAllStrategiesFailDueToMissingLandmarks() {
        PoseFrame frame = PoseFrameBuilder.createFrameWithMissingLandmarks();

        // All strategies fail with missing landmarks messages
        Strategy s1 = f -> new StrategyResult(false, 0.0, "Missing hip/knee/ankle landmarks");
        Strategy s2 = f -> new StrategyResult(false, 0.0, "Cannot evaluate - Missing landmarks");

        ImageProcessing processing = createImageProcessing(List.of(s1, s2));

        Feedback feedback = processing.evaluate(frame);

        assertEquals(0.0, feedback.getScore(), DELTA, "Score should be 0 when body not visible");

        String summary = feedback.getSummaryMessage().toLowerCase();
        assertTrue(summary.contains("full body") || summary.contains("step back"),
                "Should generate 'Full body must be visible' message, was: " +
                        feedback.getSummaryMessage());
    }

    /**
     * Test: some strategies fail due to missing landmarks, but not all.
     * Should NOT trigger "Full body" message, should generate normal failure feedback.
     */
    @Test
    void testPartialMissingLandmarks() {
        PoseFrame frame = PoseFrameBuilder.createSquatFrame(100, 100);

        // One fails due to missing landmarks, one passes
        Strategy s1 = f -> new StrategyResult(false, 0.0, "Missing hip/knee/ankle");
        Strategy s2 = f -> new StrategyResult(true, 0.8, "Good form");

        ImageProcessing processing = createImageProcessing(List.of(s1, s2));

        Feedback feedback = processing.evaluate(frame);

        double expectedScore = (0.0 + 0.8) / 2.0; // = 0.40
        assertEquals(expectedScore, feedback.getScore(), DELTA);

        String summary = feedback.getSummaryMessage().toLowerCase();
        // Should NOT show "full body" message since not all failed due to missing landmarks
        assertFalse(summary.contains("full body") && summary.contains("step back"),
                "Should not show 'full body' message when only partial failures, was: " +
                        feedback.getSummaryMessage());
    }

    // ========== Failure Feedback Tests ==========

    /**
     * Test: failure with actionable tips from strategy messages.
     * Tips should be extracted and included in feedback.
     */
    @Test
    void testFailureFeedbackWithTips() {
        PoseFrame frame = PoseFrameBuilder.createSquatFrame(140, 140);

        // Strategies fail with actionable tips (after " - " separator)
        Strategy s1 = f -> new StrategyResult(false, 0.3, "Shallow squat - Go deeper!");
        Strategy s2 = f -> new StrategyResult(false, 0.2, "Poor form - Keep legs straight!");

        ImageProcessing processing = createImageProcessing(List.of(s1, s2));

        Feedback feedback = processing.evaluate(frame);

        double expectedScore = (0.3 + 0.2) / 2.0; // = 0.25
        assertEquals(expectedScore, feedback.getScore(), DELTA);

        String summary = feedback.getSummaryMessage();
        assertTrue(summary.contains("Go deeper") || summary.contains("Keep legs straight"),
                "Failure feedback should include actionable tips from strategies, was: " + summary);
    }

    /**
     * Test: failure without tips (fallback message).
     * When strategies don't provide tips, should use fallback "Correct your posture!"
     */
    @Test
    void testFailureFeedbackWithoutTips() {
        PoseFrame frame = PoseFrameBuilder.createSquatFrame(140, 140);

        // Strategies fail but don't provide tips (no " - " separator)
        Strategy s1 = f -> new StrategyResult(false, 0.3, "Failed");
        Strategy s2 = f -> new StrategyResult(false, 0.2, "Not good");

        ImageProcessing processing = createImageProcessing(List.of(s1, s2));

        Feedback feedback = processing.evaluate(frame);

        String summary = feedback.getSummaryMessage().toLowerCase();
        assertTrue(summary.contains("correct") || summary.contains("posture"),
                "Should use fallback message when no tips available, was: " +
                        feedback.getSummaryMessage());
    }

    /**
     * Test: failure feedback limits tips to maximum of 2.
     */
    @Test
    void testFailureFeedbackLimitsTips() {
        PoseFrame frame = PoseFrameBuilder.createSquatFrame(140, 140);

        // Three strategies fail with tips, but only first 2 should be included
        Strategy s1 = f -> new StrategyResult(false, 0.3, "Issue 1 - Fix tip 1");
        Strategy s2 = f -> new StrategyResult(false, 0.2, "Issue 2 - Fix tip 2");
        Strategy s3 = f -> new StrategyResult(false, 0.1, "Issue 3 - Fix tip 3");

        ImageProcessing processing = createImageProcessing(List.of(s1, s2, s3));

        Feedback feedback = processing.evaluate(frame);

        String summary = feedback.getSummaryMessage();

        // Should contain first two tips
        assertTrue(summary.contains("Fix tip 1") || summary.contains("Fix tip 2"),
                "Should include at least one of the first two tips");

        // Third tip might not be included (max 2 tips)
        // Count how many "Fix tip" occurrences
        int tipCount = 0;
        if (summary.contains("Fix tip 1")) tipCount++;
        if (summary.contains("Fix tip 2")) tipCount++;
        if (summary.contains("Fix tip 3")) tipCount++;

        assertTrue(tipCount <= 2,
                "Should limit to maximum 2 tips, found " + tipCount + " tips in: " + summary);
    }

    /**
     * Test: tip extraction removes debug information in brackets.
     */
    @Test
    void testTipExtractionRemovesDebugInfo() {
        PoseFrame frame = PoseFrameBuilder.createSquatFrame(140, 140);

        // Strategy message with debug info after tip
        Strategy s1 = f -> new StrategyResult(false, 0.3,
                "Shallow - Go deeper! [L=140° R=140° avg=140°]");

        ImageProcessing processing = createImageProcessing(List.of(s1));

        Feedback feedback = processing.evaluate(frame);

        String summary = feedback.getSummaryMessage();
        assertTrue(summary.contains("Go deeper!"),
                "Should extract tip");
        assertFalse(summary.contains("[") || summary.contains("140°"),
                "Should remove debug information in brackets, was: " + summary);
    }
}