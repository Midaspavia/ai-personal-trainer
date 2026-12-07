package ch.zhaw.it.pm3.aipersonaltrainer.model;

import ch.zhaw.it.pm3.aipersonaltrainer.strategy.JumpingJacksStrategy;
import ch.zhaw.it.pm3.aipersonaltrainer.strategy.PushUpStrategy;
import ch.zhaw.it.pm3.aipersonaltrainer.strategy.SquatStrategy;
import ch.zhaw.it.pm3.aipersonaltrainer.strategy.Strategy;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the {@link Exercise} domain model.
 *
 * <p>Covers:</p>
 * <ul>
 *     <li>Basic construction and getters</li>
 *     <li>Loading exercises from JSON</li>
 *     <li>Strategy creation via {@code StrategyFactory}</li>
 *     <li>Validation behaviour of {@link Exercise#execute()}</li>
 * </ul>
 */
class ExerciseTest {

    /**
     * Verifies that the constructor correctly initialises all fields and
     * that the basic getters and {@link Exercise#toString()} behave as expected.
     */
    @Test
    void testExerciseCreationAndBasics() {
        List<String> strategyNames = new ArrayList<>();
        strategyNames.add("SquatStrategy");

        Exercise exercise = new Exercise(
                42,
                strategyNames,
                "Test Exercise",
                "This is a test exercise"
        );

        assertEquals(42, exercise.geteID(), "Exercise ID should match constructor value");
        assertEquals("Test Exercise", exercise.getName(), "Exercise name should match constructor value");
        assertEquals("This is a test exercise", exercise.getDescription(),
                "Exercise description should match constructor value");

        String toString = exercise.toString();
        assertTrue(toString.contains("Test Exercise"), "toString() should contain the name");
        assertTrue(toString.contains("This is a test exercise"), "toString() should contain the description");
        assertEquals("Test Exercise: This is a test exercise", toString,
                "toString() format should be 'name: description'");
    }

    /**
     * Verifies that exercises can be loaded from the {@code exercises.json}
     * configuration file via {@link Exercise#getExercises()}.
     *
     * <p>The test only checks structure, not specific IDs or names, so it
     * remains stable if the JSON content is extended.</p>
     */
    @Test
    void testGetExercisesFromJSON() {
        List<Exercise> exercises = Exercise.getExercises();

        assertNotNull(exercises, "getExercises() must never return null");
        assertFalse(exercises.isEmpty(), "There should be at least one exercise loaded from JSON");

        for (Exercise ex : exercises) {
            assertNotNull(ex.getName(), "Exercise name should not be null");
            assertNotNull(ex.getDescription(), "Exercise description should not be null");
            // Strategies may be created lazily – just ensure the call succeeds
            assertNotNull(ex.getStrategies(), "getStrategies() should never return null");
        }
    }

    /**
     * Verifies that {@link Exercise#getStrategies()} uses {@link ch.zhaw.it.pm3.aipersonaltrainer.strategy.StrategyFactory}
     * to create the correct strategy instances from the stored strategy names.
     */
    @Test
    void testGetStrategies() {
        List<String> strategyNames = Arrays.asList(
                "SquatStrategy",
                "PushUpStrategy",
                "JumpingJacksStrategy"
        );

        Exercise exercise = new Exercise(1, strategyNames, "Combined", "Test strategies");
        List<Strategy> strategies = exercise.getStrategies();

        assertNotNull(strategies, "getStrategies() should not return null");
        assertEquals(3, strategies.size(), "Exactly three strategies should be created");

        assertInstanceOf(SquatStrategy.class, strategies.get(0), "First strategy should be SquatStrategy");
        assertInstanceOf(PushUpStrategy.class, strategies.get(1), "Second strategy should be PushUpStrategy");
        assertInstanceOf(JumpingJacksStrategy.class, strategies.get(2), "Third strategy should be JumpingJacksStrategy");
    }

    /**
     * Verifies that {@link Exercise#execute()} validates the configuration and
     * throws an {@link IllegalStateException} if no strategy names are defined.
     * Also checks that execution succeeds when at least one strategy name is set.
     */
    @Test
    void testExecuteWithoutStrategies() {
        // No strategies (null)
        Exercise withNullStrategies = new Exercise(
                1,
                null,
                "Invalid Exercise",
                "No strategies defined"
        );

        assertThrows(IllegalStateException.class,
                withNullStrategies::execute,
                "execute() must throw when strategyNames is null");

        // Empty strategies list
        Exercise withEmptyStrategies = new Exercise(
                2,
                new ArrayList<>(),
                "Invalid Exercise",
                "No strategies defined"
        );

        assertThrows(IllegalStateException.class,
                withEmptyStrategies::execute,
                "execute() must throw when strategyNames is empty");

        // Valid strategies
        List<String> validStrategyNames = List.of("SquatStrategy");
        Exercise validExercise = new Exercise(
                3,
                validStrategyNames,
                "Valid Exercise",
                "Has strategies"
        );

        assertDoesNotThrow(validExercise::execute,
                "execute() must not throw when at least one strategy is configured");
    }

    /**
     * Verifies that the mutators {@link Exercise#setDescription(String)} and
     * {@link Exercise#setStrategies(List)} update the internal state correctly.
     */
    @Test
    void testSetters() {
        List<String> initialNames = new ArrayList<>();
        initialNames.add("SquatStrategy");

        Exercise exercise = new Exercise(
                10,
                initialNames,
                "Initial",
                "Initial description"
        );

        // Update description
        exercise.setDescription("Updated description");
        assertEquals("Updated description", exercise.getDescription(),
                "Description should be updated by setDescription()");

        // Update strategies via Strategy list
        List<Strategy> newStrategies = new ArrayList<>();
        newStrategies.add(new PushUpStrategy());
        exercise.setStrategies(newStrategies);

        List<Strategy> created = exercise.getStrategies();
        assertEquals(1, created.size(), "Exactly one strategy should be returned after update");
        assertInstanceOf(PushUpStrategy.class, created.getFirst(), "Updated strategy should be a PushUpStrategy instance");
    }
}