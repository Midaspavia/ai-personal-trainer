package ch.zhaw.it.pm3.aipersonaltrainer.model;

import ch.zhaw.it.pm3.aipersonaltrainer.strategy.Strategy;
import ch.zhaw.it.pm3.aipersonaltrainer.strategy.StrategyFactory;
import com.google.gson.*;

import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Represents a single exercise with associated evaluation strategies.
 * An exercise defines what movement should be performed and which strategies
 * should be used to analyze the correctness of the execution.
 */
public class Exercise {
    private final int eID;
    private List<String> strategyNames;
    private final String name;
    private String description;


    /**
     * Creates a new exercise with the specified parameters.
     *
     * @param eID the unique identifier for this exercise
     * @param strategyNames the list of strategy names associated with this exercise
     * @param name the display name of the exercise
     * @param description a detailed description of how to perform the exercise
     */
    public Exercise(int eID, List<String> strategyNames, String name, String description) {
        this.eID = eID;
        this.strategyNames = strategyNames;
        this.name = name;
        this.description = description;
    }

    /**
     * Retrieves a list of all available exercises. from the json file.
     *
     * @return a list of exercises
     */
     public static List<Exercise> getExercises() {
        List<Exercise> exercises = new ArrayList<>();

        try (InputStreamReader reader = new InputStreamReader(
                Objects.requireNonNull(Exercise.class.getClassLoader().getResourceAsStream("ch/zhaw/it/pm3/aipersonaltrainer/data/exercises.json")))) {

            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            JsonArray jsonArray = root.getAsJsonArray("exercises");
            for (JsonElement elem : jsonArray) {
                JsonObject obj = elem.getAsJsonObject();
                int eID = obj.get("id").getAsInt();
                String name = obj.get("name").getAsString();
                String description = obj.get("description").getAsString();

                List<String> strategyNames = new ArrayList<>();
                JsonArray strategyArray = obj.getAsJsonArray("strategies");
                for (JsonElement s : strategyArray) {
                    strategyNames.add(s.getAsString());
                }
                exercises.add(new Exercise(eID, strategyNames, name, description));
            }
        } catch (Exception e) {
            System.out.println("Error loading exercises: " + e.getMessage());
        }
        return exercises;
    }

    /**
     * Initializes and validates this exercise for execution.
     * Ensures that the exercise has the necessary evaluation strategies defined.
     *
     * @throws IllegalStateException if no strategies are defined for this exercise
     */
    public void execute() {
        if (strategyNames == null || strategyNames.isEmpty()) {
            throw new IllegalStateException("No strategies defined for exercise " + eID);
        }
    }


    /**
     * Gets the unique identifier of this exercise.
     *
     * @return the exercise ID
     */
    public int geteID() {
        return eID;
    }

    /**
     * Gets a fresh list of evaluation strategies for this exercise.
     * Each call returns new instances of the strategies to avoid shared state.
     *
     * @return a list of strategy instances
     */
    public List<Strategy> getStrategies() {
        List<Strategy> freshStrategies = new ArrayList<>();
        for (String name : strategyNames) {
            freshStrategies.add(StrategyFactory.create(name));
        }
        return freshStrategies;
    }


    /**
     * Gets the detailed description of this exercise.
     *
     * @return the exercise description
     */
    public String getDescription() {
        return description;
    }

    /**
     * Gets the display name of this exercise.
     *
     * @return the exercise name
     */
    public String getName() {
        return name;
    }

    /**
     * Sets the list of evaluation strategies for this exercise.
     *
     * @param strategies the new list of strategies
     */
    public void setStrategies(List<Strategy> strategies) {
        List<String> names = new ArrayList<>();
        for (Strategy s : strategies) {
            names.add(s.getClass().getSimpleName());
        }
        this.strategyNames = names;
    }


    /**
     * Sets the description of this exercise.
     *
     * @param description the new exercise description
     */
    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * Returns a string representation of the exercise, including its name and description.
     *
     * @return a string representation of the exercise
     */
    @Override
    public String toString() {
        return name + ": " + description;
    }
}