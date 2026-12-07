package ch.zhaw.it.pm3.aipersonaltrainer.controller;

import java.util.ArrayList;
import java.util.List;

import ch.zhaw.it.pm3.aipersonaltrainer.model.Exercise;
import ch.zhaw.it.pm3.aipersonaltrainer.model.Trainer;
import ch.zhaw.it.pm3.aipersonaltrainer.model.Workout;
import ch.zhaw.it.pm3.aipersonaltrainer.utils.SceneManager;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.collections.FXCollections;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextArea;
import javafx.scene.control.Button;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;

public class WorkoutCreationController {

    @FXML
    private ListView<Exercise> availableList;
    @FXML
    private ListView<Exercise> selectedList;

    @FXML
    private TextField workoutTitleField;
    @FXML
    private TextArea workoutDescriptionArea;
    @FXML
    private Button createButton;

    private List<Exercise> availableExercises = Exercise.getExercises();
    private Trainer trainer;

    @FXML
    public void initialize(Trainer trainer) {
        this.trainer = trainer;
        availableList.setItems(FXCollections.observableArrayList(availableExercises));

        setupCreateButtonDisableLogic();
    }

    private void setupCreateButtonDisableLogic() {
        BooleanBinding noName = workoutTitleField.textProperty().isEmpty();
        BooleanBinding noDescription = workoutDescriptionArea.textProperty().isEmpty();
        BooleanBinding noExercises = Bindings.size(selectedList.getItems()).lessThan(1);

        createButton.disableProperty().bind(noName.or(noDescription).or(noExercises));
    }


    @FXML
    private void addExercise(MouseEvent event) {
        Exercise ex = availableList.getSelectionModel().getSelectedItem();
        if (ex != null && !selectedList.getItems().contains(ex)) {
            selectedList.getItems().add(ex);
        }
    }

    @FXML
    private void removeExercise(MouseEvent event) {
        Exercise ex = selectedList.getSelectionModel().getSelectedItem();
        if (ex != null) {
            selectedList.getItems().remove(ex);
        }
    }

    @FXML
    private void saveWorkout(Event e) {
        String name = workoutTitleField.getText();
        String description = workoutDescriptionArea.getText();

        int id = Workout.getWorkouts().size();
        Workout newWorkout = new Workout(id, new ArrayList<>(selectedList.getItems()),name,description);
        Workout.addWorkoutToJson(newWorkout);
        trainer.addWorkout(newWorkout);
        trainer.startWorkout(id);
        SceneManager.getInstance().loadExerciseLive((Stage) ((Node) e.getSource()).getScene().getWindow(),trainer);

    }

    @FXML
    private void cancel(Event e){
        SceneManager.getInstance().loadWorkoutSelection((Stage) ((Node) e.getSource()).getScene().getWindow(),trainer);
    }
}
