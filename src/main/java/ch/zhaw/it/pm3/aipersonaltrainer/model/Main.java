package ch.zhaw.it.pm3.aipersonaltrainer.model;

import ch.zhaw.it.pm3.aipersonaltrainer.utils.SceneManager;

import javafx.application.Application;
import javafx.stage.Stage;

public class Main extends Application{
    Trainer trainer;

    @Override
    public void start(Stage primaryStage) throws Exception {
        trainer = new Trainer();

        // Set minimum window size
        primaryStage.setMinWidth(800);
        primaryStage.setMinHeight(900);

        // Set initial window size
        primaryStage.setWidth(1000);
        primaryStage.setHeight(950);

        SceneManager.getInstance().loadWorkoutSelection(primaryStage, trainer);
        primaryStage.setTitle("Pose Correction Fitness App");
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}