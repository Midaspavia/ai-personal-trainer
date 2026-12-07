package ch.zhaw.it.pm3.aipersonaltrainer.controller;

import ch.zhaw.it.pm3.aipersonaltrainer.model.*;
import ch.zhaw.it.pm3.aipersonaltrainer.utils.SceneManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;

/**
 * Controller for the exercise live view.
 * Handles user interactions during exercise execution and displays real-time feedback.
 * Implements Observer pattern to receive updates from the Trainer.
 */
public class ExerciseLiveController implements TrainerListener {

    // === UI Text Constants ===
    private static final String FEEDBACK_PREFIX = "📊 ";
    private static final String ERROR_PREFIX = "⚠️ ";
    private static final String STATUS_READY = "Ready";
    private static final String NO_EXERCISE_AVAILABLE = "No exercise available";
    private static final String DEFAULT_REP_COUNT = "0/10";
    private static final String ERROR_CSS_CLASS = "error";

    // === FXML UI Components ===

    @FXML
    private Label exerciseName;

    @FXML
    private Label feedbackLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private Label repCountLabel;

    @FXML
    private Button startButton;

    @FXML
    private Button nextButton;

    @FXML
    private Button backButton;

    // === Dependencies ===

    private Trainer trainer;
    private Workout workout;

    // === Initialization ===

    /**
     * Initializes the controller with the Trainer facade.
     * Registers as listener and sets up the view.
     *
     * @param trainer the trainer facade for business logic
     * @throws IllegalArgumentException if trainer is null
     */
    @FXML
    public void initialize(Trainer trainer) {
        validateTrainer(trainer);

        this.trainer = trainer;
        this.workout = trainer.getCurrentWorkout();

        trainer.addListener(this);

        initializeView();
        setupEventHandlers();
    }

    /**
     * Validates that the trainer dependency is not null.
     *
     * @param trainer the trainer to validate
     * @throws IllegalArgumentException if trainer is null
     */
    private void validateTrainer(Trainer trainer) {
        if (trainer == null) {
            throw new IllegalArgumentException("Trainer cannot be null");
        }
    }

    /**
     * Initializes the view with current exercise data.
     */
    private void initializeView() {
        Exercise currentExercise = getCurrentExercise();

        if (currentExercise != null) {
            exerciseName.setText(currentExercise.getName());
        } else {
            exerciseName.setText(NO_EXERCISE_AVAILABLE);
        }

        resetFeedbackDisplay();
        resetStatusDisplay();
    }

    /**
     * Sets up event handlers for button interactions.
     */
    private void setupEventHandlers() {
        startButton.setOnAction(event -> handleStartExercise());
        nextButton.setOnAction(event -> handleNextExercise());
        backButton.setOnAction(event -> handleBackToMenu());
    }

    // === Event Handlers ===

    /**
     * Handles the start button click to begin exercise monitoring.
     */
    private void handleStartExercise() {
        Exercise exercise = getCurrentExercise();

        if (exercise == null) {
            showErrorMessage(NO_EXERCISE_AVAILABLE);
            return;
        }

        trainer.startExercise(exercise.geteID());
        trainer.beginMonitoring();

        disableStartButton();
    }

    /**
     * Handles the next button click to proceed to the summary view.
     */
    private void handleNextExercise() {
        trainer.endExercise();
        navigateToSummary();
    }

    /**
     * Handles the back button click to return to the workout selection.
     */
    private void handleBackToMenu() {
        trainer.endWorkout();
        navigateToWorkoutSelection();
    }

    // === TrainerListener Interface ===

    /**
     * Called when new feedback is available from the trainer.
     *
     * @param feedback the feedback containing evaluation results
     */
    @Override
    public void onFeedbackUpdate(Feedback feedback) {
        Platform.runLater(() -> {
            if (feedback != null) {
                feedbackLabel.setText(FEEDBACK_PREFIX + feedback.getSummaryMessage());
            }
        });
    }

    /**
     * Called when the exercise status changes.
     *
     * @param status the new status message
     */
    @Override
    public void onStatusUpdate(String status) {
        Platform.runLater(() -> {
            if (status != null) {
                statusLabel.setText(status);
            }
        });
    }

    /**
     * Called when the rep count is updated.
     *
     * @param current the current repetition count
     * @param target the target repetition count
     */
    @Override
    public void onRepCountUpdate(int current, int target) {
        Platform.runLater(() -> {
            String repText = current + "/" + target;
            repCountLabel.setText(repText);
        });
    }

    // === Helper Methods ===

    /**
     * Returns the current exercise from the workout.
     *
     * @return current exercise or null if not available
     */
    private Exercise getCurrentExercise() {
        if (workout == null) {
            return null;
        }
        return workout.getCurrentExercise();
    }

    /**
     * Resets the feedback display to its initial state.
     */
    private void resetFeedbackDisplay() {
        if (feedbackLabel != null) {
            feedbackLabel.setText("");
            feedbackLabel.getStyleClass().remove(ERROR_CSS_CLASS);
        }
    }

    /**
     * Resets the status and rep count display to initial state.
     */
    private void resetStatusDisplay() {
        if (statusLabel != null) {
            statusLabel.setText(STATUS_READY);
        }
        if (repCountLabel != null) {
            repCountLabel.setText(DEFAULT_REP_COUNT);
        }
    }

    /**
     * Displays an error message to the user.
     *
     * @param message the error message to display
     */
    private void showErrorMessage(String message) {
        if (feedbackLabel != null) {
            feedbackLabel.setText(ERROR_PREFIX + message);
            feedbackLabel.getStyleClass().add(ERROR_CSS_CLASS);
        }
    }

    /**
     * Disables the start button after exercise has started.
     */
    private void disableStartButton() {
        if (startButton != null) {
            startButton.setDisable(true);
        }
    }

    /**
     * Cleanup method to remove this controller as a listener when the scene is changed.
     * Should be called before navigating away from this view.
     */
    private void cleanup() {
        if (trainer != null) {
            trainer.removeListener(this);
        }
    }

    /**
     * Navigates to the exercise summary view.
     */
    private void navigateToSummary() {
        cleanup();
        Stage currentStage = getStageFromButton(nextButton);
        if (currentStage != null) {
            SceneManager.getInstance().loadExerciseSummary(currentStage, trainer);
        }
    }

    /**
     * Navigates to the workout selection view.
     */
    private void navigateToWorkoutSelection() {
        cleanup();
        Stage currentStage = getStageFromButton(backButton);
        if (currentStage != null) {
            SceneManager.getInstance().loadWorkoutSelection(currentStage, trainer);
        }
    }

    /**
     * Gets the stage from a button's scene.
     *
     * @param button the button to get the stage from
     * @return the stage or null if not available
     */
    private Stage getStageFromButton(Button button) {
        if (button == null || button.getScene() == null) {
            return null;
        }
        return (Stage) button.getScene().getWindow();
    }
}