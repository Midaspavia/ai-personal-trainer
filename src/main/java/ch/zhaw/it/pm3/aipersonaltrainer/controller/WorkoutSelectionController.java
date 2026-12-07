package ch.zhaw.it.pm3.aipersonaltrainer.controller;

import java.util.List;

import ch.zhaw.it.pm3.aipersonaltrainer.model.Trainer;
import ch.zhaw.it.pm3.aipersonaltrainer.model.Workout;
import ch.zhaw.it.pm3.aipersonaltrainer.utils.SceneManager;


import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

public class WorkoutSelectionController {

    private Trainer trainer;
    @FXML
    private ListView<Workout> workoutList;

    @FXML
    private Button startWorkoutBtn;

    @FXML
    public void initialize(Trainer trainer) {
        System.out.println("🟢 WorkoutSelectionController.initialize() called"); // DEBUG
        this.trainer = trainer;
        List<Workout> workouts = Workout.getWorkouts();
        System.out.println("📋 Loaded " + workouts.size() + " workouts"); // DEBUG

        workoutList.getItems().setAll(Workout.getWorkouts());

        workoutList.setCellFactory(listView -> new ListCell<>() {
            private final Button deleteBtn = new Button("🗑");
            private final HBox container = new HBox(10);

            {
                deleteBtn.getStyleClass().add("delete-button");
                deleteBtn.setOnAction(e -> {
                    Workout selected = getItem();
                    if (selected != null) {
                        Workout.deleteWorkoutFromJson(selected.getwId());
                        workoutList.getItems().remove(selected);
                    }
                });
                container.setAlignment(Pos.CENTER_LEFT);
                container.getChildren().addAll(deleteBtn);
            }

            @Override
            protected void updateItem(Workout workout, boolean empty) {
                super.updateItem(workout, empty);

                if (empty || workout == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    setText(workout.getName() + ": " + workout.getDescription());
                    setGraphic(container);
                }
            }


        });



        // Set up the Start Workout button handler
        startWorkoutBtn.setOnAction(e -> {
            System.out.println("🔘 Start Workout button clicked"); // DEBUG
            startWorkout();
        });

        System.out.println("✅ WorkoutSelectionController initialization complete"); // DEBUG
    }


    private void startWorkout() {
        Workout selected = workoutList.getSelectionModel().getSelectedItem();

        if (selected == null) {
            // ⚠️ FEEDBACK: Show alert when no workout is selected
            System.out.println("⚠️ No workout selected!"); // DEBUG
            showAlert("No Workout Selected",
                    "Please select a workout from the list before starting.");
            return;
        }

        // ✅ Workout selected - proceed
        System.out.println("✅ Starting workout: " + selected.getName()); // DEBUG
        trainer.startWorkout(selected.getwId());
        SceneManager.getInstance().loadExerciseLive((Stage) startWorkoutBtn.getScene().getWindow(), trainer);
    }

    @FXML
    private void onCreateWorkout() {
        System.out.println("🔘 Create Workout button clicked"); // DEBUG
        SceneManager.getInstance().loadWorkoutCreation((Stage) startWorkoutBtn.getScene().getWindow(), trainer);
    }

    /**
     * Shows an alert dialog to the user.
     */
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}