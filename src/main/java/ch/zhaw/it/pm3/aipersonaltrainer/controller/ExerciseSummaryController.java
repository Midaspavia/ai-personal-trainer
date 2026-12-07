package ch.zhaw.it.pm3.aipersonaltrainer.controller;

import ch.zhaw.it.pm3.aipersonaltrainer.model.Trainer;
import ch.zhaw.it.pm3.aipersonaltrainer.model.Workout;
import ch.zhaw.it.pm3.aipersonaltrainer.utils.SceneManager;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TextArea;
import javafx.stage.Stage;

/**
 * Controller for the exercise summary view.
 * Displays a summary of the completed exercise and allows navigation to the next exercise or back to the menu.
 */
public class ExerciseSummaryController {

    @FXML
    private TextArea summaryTextArea;

    @FXML
    private Button nextBtn;

    private Workout workout;
    private Trainer trainer;

    /**
     * Initializes the controller with the Trainer facade.
     * Sets up the summary text and event handlers.
     *
     * @param trainer the trainer facade for business logic
     */
    @FXML
    public void initialize(Trainer trainer) {
        this.workout = trainer.getCurrentWorkout();
        this.trainer = trainer;

        nextBtn.setOnAction(e -> proceed());

        setSummaryText();
    }

    /**
     * Sets the summary text by retrieving it from the trainer.
     */
    private void setSummaryText() {
        summaryTextArea.setText(trainer.createExerciseSummary());
    }

    /**
     * Proceeds to the next exercise or returns to the workout selection.
     * If the workout is not finished, loads the next exercise.
     * If the workout is finished, ends the workout and returns to the selection menu.
     */
    private void proceed() {
        workout.moveToNextExercise();
        if (!workout.isFinished()){
            SceneManager.getInstance().loadExerciseLive((Stage) nextBtn.getScene().getWindow(), trainer);
        } else {
            trainer.endWorkout();
            SceneManager.getInstance().loadWorkoutSelection((Stage) nextBtn.getScene().getWindow(), trainer);
        }
    }
}