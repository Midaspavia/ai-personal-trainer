package ch.zhaw.it.pm3.aipersonaltrainer.model;

import com.google.gson.*;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import javax.json.*;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a workout consisting of multiple exercises that are executed in sequence.
 * Manages the progression through exercises and tracks the current state.
 */
public class Workout {
    private int wId;
    private List<Exercise> exercises;
    private String name;
    private String description;
    private int currentExerciseIndex;

    /**
     * Creates a new workout with the specified parameters.
     *
     * @param wId the unique identifier for this workout
     * @param exercises the list of exercises in this workout
     * @param name the display name of the workout
     * @param description a detailed description of the workout
     */
    public Workout(int wId, List<Exercise> exercises, String name, String description) {
        this.name = name;
        this.wId = wId;
        this.exercises = exercises;
        this.description = description;
        this.currentExerciseIndex = 0;
    }

    /**
     * Creates a workout json file in User.home if it does not exist
     * and returns a path to that file
     *
     * @return
     * @throws IOException
     */
    private static Path getWorkoutFilePath() throws IOException {
        Path path = Paths.get(System.getProperty("user.home"), "ai_trainer", "workouts.json");
        if (!Files.exists(path)) {
            Files.createDirectories(path.getParent());
            // Copy default JSON from resources
            try (InputStream in = Workout.class.getClassLoader()
                    .getResourceAsStream("ch/zhaw/it/pm3/aipersonaltrainer/data/workouts.json")) {
                if (in == null) throw new FileNotFoundException("Default workouts.json not found in resources");
                Files.copy(in, path);
            }
        }
        return path;
    }

    /**
     * Retrieves a list of all available workouts. from the json file.
     *
     * @return a list of workouts
     */
    public static List<Workout> getWorkouts() {
        List<Workout> workouts = new ArrayList<>();
        List<Exercise> allExercises = Exercise.getExercises();

        try (Reader reader = Files.newBufferedReader(getWorkoutFilePath())) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            JsonArray jsonArray = root.getAsJsonArray("workouts");
            for (JsonElement elem : jsonArray) {
                JsonObject obj = elem.getAsJsonObject();
                int wId = obj.get("id").getAsInt();
                String name = obj.get("name").getAsString();
                String description = obj.get("description").getAsString();

                List<Exercise> exercises = new ArrayList<>();
                JsonArray exerciseIds = obj.getAsJsonArray("exercises");
                for (JsonElement idElem : exerciseIds) {
                    int eId = idElem.getAsInt();
                    for (Exercise ex : allExercises) {
                        if (ex.geteID() == eId) {
                            exercises.add(ex);
                            break;
                        }
                    }
                }

                workouts.add(new Workout(wId, exercises, name, description));
            }
        } catch (Exception e) {
            System.out.println("Error loading workouts: " + e.getMessage());
        }

        return workouts;
    }

    /**
     * Used to delete workouts out of the local copy of the json file
     *
     * @param workoutId
     */
    public static void deleteWorkoutFromJson(int workoutId) {
        try {
            Path path = getWorkoutFilePath();

            // Read JSON
            String json = Files.readString(path);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            JsonArray workoutsArray = root.getAsJsonArray("workouts");

            // Create a new array without the selected workout
            JsonArray newArray = new JsonArray();
            for (JsonElement elem : workoutsArray) {
                JsonObject obj = elem.getAsJsonObject();
                int id = obj.get("id").getAsInt();
                if (id != workoutId) {
                    newArray.add(obj);
                }
            }

            // Put back
            root.add("workouts", newArray);

            // Write back to file
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            Files.writeString(path, gson.toJson(root));

        } catch (Exception e) {
            System.err.println("Error deleting workout: " + e.getMessage());
        }
    }



    /**
     * Adds a workout to the workout json file
     *
     * @param workout the workout that should be added
     */
    public static void addWorkoutToJson(Workout workout) {
        try {
            Path path = getWorkoutFilePath();

            Gson gson = new Gson();
            JsonObject root;
            try (Reader reader = Files.newBufferedReader(path)) {
                root = gson.fromJson(reader, JsonObject.class);
            }

            JsonArray oldArray = root.getAsJsonArray("workouts");

            // Create new workout JSON
            JsonObject workoutJson = new JsonObject();
            workoutJson.addProperty("id", workout.getwId());
            workoutJson.addProperty("name", workout.getName());
            workoutJson.addProperty("description", workout.getDescription());

            JsonArray exArray = new JsonArray();
            for (Exercise ex : workout.getExercises()) {
                exArray.add(ex.geteID());
            }
            workoutJson.add("exercises", exArray);

            // Append new workout
            oldArray.add(workoutJson);
            root.add("workouts", oldArray);

            // Save back to file
            try (Writer writer = Files.newBufferedWriter(path)) {
                gson.toJson(root, writer);
            }

        } catch (Exception e) {
            System.out.println("Error saving workout: " + e.getMessage());
        }
    }


    /**
     * Gets the unique identifier of this workout.
     *
     * @return the workout ID
     */
    public int getwId() {
        return wId;
    }

    /**
     * Gets the list of exercises in this workout.
     *
     * @return the list of exercises
     */
    public List<Exercise> getExercises() {
        return exercises;
    }

    /**
     * Gets the description of this workout.
     *
     * @return the workout description
     */
    public String getDescription() {
        return description;
    }

    /**
     * Sets the list of exercises for this workout.
     *
     * @param exercises the new list of exercises
     */
    public void setExercises(List<Exercise> exercises) {
        this.exercises = exercises;
    }

    /**
     * Sets the description of this workout.
     *
     * @param description the new description
     */
    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * Gets the currently active exercise in the workout sequence.
     *
     * @return the current exercise, or null if the workout is empty or finished
     */
    public Exercise getCurrentExercise() {
        if (exercises == null || exercises.isEmpty()) {
            return null;
        }

        if (currentExerciseIndex >= exercises.size()) {
            return null;
        }

        return exercises.get(currentExerciseIndex);
    }

    /**
     * Advances to the next exercise in the workout sequence.
     * If already at the last exercise, this method has no effect.
     */
    public void moveToNextExercise() {
        currentExerciseIndex++;
    }

    /**
     * Checks whether all exercises in this workout have been completed.
     *
     * @return true if the workout is finished or empty, false otherwise
     */
    public boolean isFinished() {
        if (exercises == null || exercises.isEmpty()) {
            return true;
        }

        return currentExerciseIndex >= exercises.size();
    }

    /**
     * Resets the workout to its initial state.
     * This allows the workout to be restarted from the beginning.
     */
    public void reset() {
        this.currentExerciseIndex = 0;
    }

    /**
     * Gets the display name of this workout.
     *
     * @return the workout name
     */
    public String getName() {
        return name;
    }

    /**
     * Sets the display name of this workout.
     *
     * @param name the new workout name
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Returns a string representation of the workout, including its name and description.
     *
     * @return a string representation of the workout
     */
    @Override
    public String toString() {
        return name + ": " + description;
    }
}