package ch.zhaw.it.pm3.aipersonaltrainer.model;

import ch.zhaw.it.pm3.aipersonaltrainer.strategy.Strategy;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Evaluates pose frames using multiple strategies and aggregates results into feedback.
 * Orchestrates the evaluation pipeline by applying strategies to pose frames
 * and generating user-friendly feedback messages.
 */
public class ImageProcessing {

    // === Scoring Thresholds ===
    private static final double PERFECT_SCORE_THRESHOLD = 0.60;
    private static final int MAX_TIPS_IN_FEEDBACK = 2;

    // === Text Separators and Markers ===
    private static final String TIP_SEPARATOR = " - ";
    private static final int TIP_SEPARATOR_LENGTH = 3;
    private static final String DEBUG_MARKER = "[";

    // === Emoji Prefixes ===
    private static final String WARNING_EMOJI = "⚠️ ";
    private static final String CAMERA_EMOJI = "📹 ";
    private static final String SUCCESS_EMOJI = "✅ ";
    private static final String FAILURE_EMOJI = "❌ ";

    // === Feedback Messages ===
    private static final String NO_PERSON_DETECTED = "No person detected - Position yourself in front of the camera!";
    private static final String NO_STRATEGIES_CONFIGURED = "No evaluation possible - No strategies configured.";
    private static final String FULL_BODY_NOT_VISIBLE = "Full body must be visible - Step back a bit!";
    private static final String DEFAULT_FAILURE_TIP = "Correct your posture!";

    // === Score Format ===
    private static final String SCORE_FORMAT = "%.0f%%";
    private static final String PERFECT_FORM_MESSAGE = "Perfect! Excellent form. Score: " + SCORE_FORMAT;
    private static final String PASSED_MESSAGE = "Passed. Score: " + SCORE_FORMAT;
    private static final String NOT_PASSED_MESSAGE = "Not passed. Score: " + SCORE_FORMAT + " - ";

    // === Error Detection Keywords ===
    private static final String KEYWORD_MISSING = "Missing";
    private static final String KEYWORD_CANNOT_EVALUATE = "cannot evaluate";
    private static final String KEYWORD_HIP_KNEE_ANKLE = "hip/knee/ankle";

    // === Dependencies ===
    private final ImageDetection imageDetection;
    private final List<Strategy> strategies;

    /**
     * Creates a new ImageProcessing pipeline.
     *
     * @param imageDetection component that provides pose frames
     * @param strategies ordered list of strategies to apply to each frame
     * @throws IllegalArgumentException if strategies is null or empty
     */
    public ImageProcessing(ImageDetection imageDetection, List<Strategy> strategies) {
        if (strategies == null || strategies.isEmpty()) {
            throw new IllegalArgumentException("Strategies list cannot be null or empty");
        }
        this.imageDetection = imageDetection;
        this.strategies = strategies;
    }

    /**
     * Returns the image detection component.
     *
     * @return the image detection instance
     */
    public ImageDetection getImageDetection() {
        return imageDetection;
    }

    /**
     * Returns an immutable copy of the configured strategies.
     *
     * @return list of evaluation strategies
     */
    public List<Strategy> getStrategies() {
        return List.copyOf(strategies);
    }

    /**
     * Evaluates a pose frame with all configured strategies.
     * Aggregates strategy results into a single feedback with overall score.
     * Provides user-friendly error messages for common issues.
     *
     * @param frame pose frame to evaluate
     * @return feedback containing strategy results and overall score
     */
    public Feedback evaluate(PoseFrame frame) {
        // Guard: empty or null frame
        if (frame == null || frame.isEmpty()) {
            return new Feedback(
                    new LinkedHashMap<>(),
                    WARNING_EMOJI + NO_PERSON_DETECTED,
                    0.0
            );
        }

        // Guard: no strategies configured
        if (strategies == null || strategies.isEmpty()) {
            return new Feedback(
                    new LinkedHashMap<>(),
                    WARNING_EMOJI + NO_STRATEGIES_CONFIGURED,
                    0.0
            );
        }

        // Run all strategies
        Map<Strategy, StrategyResult> results = new LinkedHashMap<>();
        double totalScore = 0.0;
        int passCount = 0;
        int failedDueToMissingLandmarks = 0;

        for (Strategy s : strategies) {
            StrategyResult r = s.evaluate(frame);
            results.put(s, r);
            totalScore += r.getScore();

            if (r.isPassed()) {
                passCount++;
            }

            if (!r.isPassed() && isMissingLandmarksError(r.getMessage())) {
                failedDueToMissingLandmarks++;
            }
        }

        // All failures due to missing body parts
        if (failedDueToMissingLandmarks == strategies.size()) {
            return new Feedback(
                    results,
                    CAMERA_EMOJI + FULL_BODY_NOT_VISIBLE,
                    0.0
            );
        }

        // Normal feedback
        double overall = totalScore / strategies.size();
        String summary = generateUserFriendlySummary(passCount, strategies.size(), overall, results);

        return new Feedback(results, summary, overall);
    }

    /**
     * Checks if an error message indicates missing landmarks.
     *
     * @param message the error message to check
     * @return true if the message indicates missing landmarks
     */
    private boolean isMissingLandmarksError(String message) {
        if (message == null) {
            return false;
        }
        return message.contains(KEYWORD_MISSING)
                || message.contains(KEYWORD_CANNOT_EVALUATE)
                || message.contains(KEYWORD_HIP_KNEE_ANKLE);
    }

    /**
     * Generates user-friendly summary message based on evaluation results.
     * Provides different messages for perfect form, passed, or failed evaluations.
     *
     * @param passCount number of passed strategy checks
     * @param totalChecks total number of strategy checks
     * @param overallScore aggregated score from all strategies
     * @param results map of strategy results
     * @return user-friendly summary message
     */
    private String generateUserFriendlySummary(
            int passCount,
            int totalChecks,
            double overallScore,
            Map<Strategy, StrategyResult> results) {

        // Perfect score
        if (passCount == totalChecks && overallScore >= PERFECT_SCORE_THRESHOLD) {
            return SUCCESS_EMOJI + String.format(PERFECT_FORM_MESSAGE, overallScore * 100);
        }

        // Passed all checks but not perfect score
        if (passCount == totalChecks) {
            return SUCCESS_EMOJI + String.format(PASSED_MESSAGE, overallScore * 100);
        }

        // Failed - provide specific feedback
        return generateFailureFeedback(overallScore, results);
    }

    /**
     * Generates specific failure feedback with actionable tips.
     * Extracts up to two tips from failed strategy results.
     *
     * @param overallScore the aggregated score
     * @param results map of strategy results
     * @return failure message with specific tips
     */
    private String generateFailureFeedback(
            double overallScore,
            Map<Strategy, StrategyResult> results) {

        StringBuilder feedback = new StringBuilder();
        feedback.append(FAILURE_EMOJI);
        feedback.append(String.format(NOT_PASSED_MESSAGE, overallScore * 100));

        // Extract specific tips from failed strategies
        int tipsAdded = 0;
        for (Map.Entry<Strategy, StrategyResult> entry : results.entrySet()) {
            StrategyResult r = entry.getValue();

            if (!r.isPassed()) {
                String tip = extractTipFromMessage(r.getMessage());

                if (tip != null && !tip.isEmpty() && tipsAdded < MAX_TIPS_IN_FEEDBACK) {
                    if (tipsAdded > 0) {
                        feedback.append(" ");
                    }
                    feedback.append(tip);
                    tipsAdded++;
                }
            }
        }

        // Fallback if no tips found
        if (tipsAdded == 0) {
            feedback.append(DEFAULT_FAILURE_TIP);
        }

        return feedback.toString();
    }

    /**
     * Extracts actionable tip from strategy error message.
     * Looks for text after the tip separator and removes debug information.
     *
     * @param message the strategy error message
     * @return extracted tip or null if not found
     */
    private String extractTipFromMessage(String message) {
        if (message == null || message.isEmpty()) {
            return null;
        }

        // Extract tip (text after separator)
        int tipStart = message.indexOf(TIP_SEPARATOR);
        if (tipStart < 0 || tipStart >= message.length() - TIP_SEPARATOR_LENGTH) {
            return null;
        }

        String tip = message.substring(tipStart + TIP_SEPARATOR_LENGTH).trim();

        // Remove debug part if present
        int debugStart = tip.indexOf(DEBUG_MARKER);
        if (debugStart >= 0) {
            tip = tip.substring(0, debugStart).trim();
        }

        return tip;
    }
}