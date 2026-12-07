package ch.zhaw.it.pm3.aipersonaltrainer.utils;

import java.io.IOException;
import java.util.Optional;

import ch.zhaw.it.pm3.aipersonaltrainer.controller.ExerciseLiveController;
import ch.zhaw.it.pm3.aipersonaltrainer.controller.ExerciseSummaryController;
import ch.zhaw.it.pm3.aipersonaltrainer.controller.WorkoutCreationController;
import ch.zhaw.it.pm3.aipersonaltrainer.controller.WorkoutSelectionController;
import ch.zhaw.it.pm3.aipersonaltrainer.model.Trainer;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class SceneManager {
    private static SceneManager instance;
    private Stage stage;

    /**
     * Returns the singleton instance of SceneManager.
     *
     * @return the singleton instance
     */
    public static synchronized SceneManager getInstance() {
        if (instance == null) {
            instance = new SceneManager();
        }
        return instance;
    }

    public void loadWorkoutSelection(Stage stage, Trainer trainer) {
        loadView("/ch/zhaw/it/pm3/aipersonaltrainer/view/workout_selection.fxml", stage, trainer);
    }

    public void loadWorkoutCreation(Stage stage, Trainer trainer) {
        loadView("/ch/zhaw/it/pm3/aipersonaltrainer/view/workout_creation.fxml", stage, trainer);
    }

    public void loadExerciseLive(Stage stage, Trainer trainer) {
        loadView("/ch/zhaw/it/pm3/aipersonaltrainer/view/exercise_live.fxml", stage, trainer);
    }

    public void loadExerciseSummary(Stage stage, Trainer trainer) {
        loadView("/ch/zhaw/it/pm3/aipersonaltrainer/view/exercise_summary.fxml", stage, trainer);
    }

    public void loadView(String fxml, Stage stage, Trainer trainer){
        Optional.ofNullable(stage).ifPresent(value -> this.stage = value);

        try {
            FXMLLoader loader = new FXMLLoader(SceneManager.class.getResource(fxml));
            Parent root = loader.load();
            Object controller = loader.getController();

            initializeController(controller, trainer);

            
            double width = stage.getWidth();
            double height = stage.getHeight();
            double x = stage.getX();
            double y = stage.getY();

            
            Scene scene = new Scene(root);
            stage.setScene(scene);

            //Restore previous window size and position
            stage.setWidth(width);
            stage.setHeight(height);
            stage.setX(x);
            stage.setY(y);

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void initializeController(Object controller, Trainer trainer) {
        switch (controller) {
            case ExerciseLiveController elc -> elc.initialize(trainer);
            case ExerciseSummaryController esc -> esc.initialize(trainer);
            case WorkoutCreationController wcc -> wcc.initialize(trainer);
            case WorkoutSelectionController wsc -> wsc.initialize(trainer);
            default -> System.out.println("Unknown controller type: " + controller.getClass());
        }
    }
}
