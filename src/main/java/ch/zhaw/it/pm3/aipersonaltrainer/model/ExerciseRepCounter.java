package ch.zhaw.it.pm3.aipersonaltrainer.model;

import java.util.List;

/**
 * Common interface for all repetition counters (squats, push-ups, jumping jacks, ...).
 */
public interface ExerciseRepCounter {

    /**
     * Process a new pose frame and decide if a rep was completed.
     *
     * @param frame    current pose frame
     * @param feedback aggregated feedback for this frame (from ImageProcessing)
     * @return true if a repetition was just completed
     */
    boolean processFrame(PoseFrame frame, Feedback feedback);

    /**
     * @return number of completed repetitions
     */
    int getRepCount();

    /**
     * @return human-readable description of the current state
     *         (e.g. "Ready", "Going down...", "Up", "Arms up")
     */
    String getStateDescription();

    /**
     * @return feedback for the last completed rep, or null
     */
    Feedback getLastRepFeedback();

    /**
     * @return all per-rep feedbacks
     */
    List<Feedback> getAllRepFeedbacks();

    /**
     * Reset internal state and rep count.
     */
    void reset();
}
