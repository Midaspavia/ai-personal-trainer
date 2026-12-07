package ch.zhaw.it.pm3.aipersonaltrainer.model;

/**
 * Listener interface for receiving updates from Trainer.
 * Implementations receive notifications about feedback, status changes, and rep counts.
 *
 * @see Trainer
 */
public interface TrainerListener {

    /**
     * Called when new feedback is available from exercise evaluation.
     *
     * @param feedback the feedback containing evaluation results
     */
    void onFeedbackUpdate(Feedback feedback);

    /**
     * Called when exercise status changes.
     *
     * @param status the new status message
     */
    void onStatusUpdate(String status);

    /**
     * Called when repetition count changes.
     *
     * @param current current number of completed repetitions
     * @param target target number of repetitions
     */
    void onRepCountUpdate(int current, int target);

    /**
     * Called when a new camera frame (PoseFrame) is available.
     * Default implementation does nothing.
     *
     * @param frame the new PoseFrame from the camera
     */
    default void onCameraFrame(PoseFrame frame) {}
}