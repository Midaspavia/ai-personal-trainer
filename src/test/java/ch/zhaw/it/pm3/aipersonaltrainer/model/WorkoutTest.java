package ch.zhaw.it.pm3.aipersonaltrainer.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Unit tests for the {@link Workout} class.
 * Tests workout creation, JSON loading, exercise progression, setters, and edge cases.
 */
public class WorkoutTest {

    private Workout workout;
    private Exercise exercise1;
    private Exercise exercise2;
    private Exercise exercise3;

    /**
     * Setup method to initialize test data before each test.
     */
    @BeforeEach
    public void setUp() {
        exercise1 = new Exercise(0, new ArrayList<>(), "Squats", "Leg exercise");
        exercise2 = new Exercise(1, new ArrayList<>(), "Push-ups", "Chest exercise");
        exercise3 = new Exercise(2, new ArrayList<>(), "Plank", "Core exercise");

        List<Exercise> exercises = new ArrayList<>();
        exercises.add(exercise1);
        exercises.add(exercise2);
        exercises.add(exercise3);

        workout = new Workout(1, exercises, "Full Body", "Complete workout");
    }

    /**
     * Tests that the constructor correctly initializes all fields.
     * Corresponds to: testWorkoutCreation()
     */
    @Test
    public void testWorkoutCreation() {
        // Assert
        assertEquals(1, workout.getwId());
        assertEquals("Full Body", workout.getName());
        assertEquals("Complete workout", workout.getDescription());
        assertEquals(3, workout.getExercises().size());
        assertEquals(exercise1, workout.getCurrentExercise(),
                "First exercise should be current after construction");
    }

    /**
     * Tests that getWorkouts() loads workouts from workouts.json successfully.
     * Corresponds to: testGetWorkoutsFromJSON()
     */
    @Test
    public void testGetWorkoutsFromJSON() {
        // Act
        List<Workout> workouts = Workout.getWorkouts();

        // Assert
        assertNotNull(workouts, "Workouts list should not be null");
        assertFalse(workouts.isEmpty(), "Should load at least one workout from JSON");

        // Verify structure
        for (Workout w : workouts) {
            assertNotNull(w.getName());
            assertNotNull(w.getDescription());
            assertNotNull(w.getExercises());
            assertTrue(w.getwId() >= 0);
        }
    }

    /**
     * Tests that getCurrentExercise returns the correct current exercise.
     * Corresponds to: testGetCurrentExercise()
     */
    @Test
    public void testGetCurrentExercise() {
        // Assert initial state
        assertEquals(exercise1, workout.getCurrentExercise());

        // Progress and check
        workout.moveToNextExercise();
        assertEquals(exercise2, workout.getCurrentExercise());

        workout.moveToNextExercise();
        assertEquals(exercise3, workout.getCurrentExercise());
    }

    /**
     * Tests that moveToNextExercise navigates through exercises correctly.
     * Corresponds to: testMoveToNextExercise()
     */
    @Test
    public void testMoveToNextExercise() {
        // Initial state
        assertEquals(exercise1, workout.getCurrentExercise());
        assertFalse(workout.isFinished());

        // Move to exercise 2
        workout.moveToNextExercise();
        assertEquals(exercise2, workout.getCurrentExercise());
        assertFalse(workout.isFinished());

        // Move to exercise 3
        workout.moveToNextExercise();
        assertEquals(exercise3, workout.getCurrentExercise());
        assertFalse(workout.isFinished());

        // Move past last exercise
        workout.moveToNextExercise();
        assertTrue(workout.isFinished());
    }

    /**
     * Tests that isFinished correctly detects the end of the workout.
     * Corresponds to: testIsFinished()
     */
    @Test
    public void testIsFinished() {
        // Should not be finished at start
        assertFalse(workout.isFinished());

        // Should not be finished during progression
        workout.moveToNextExercise();
        assertFalse(workout.isFinished());

        workout.moveToNextExercise();
        assertFalse(workout.isFinished());

        // Should be finished after moving past last exercise
        workout.moveToNextExercise();
        assertTrue(workout.isFinished());
    }

    /**
     * Tests that getCurrentExercise returns null after the workout is finished.
     * Corresponds to: testGetCurrentExerciseAfterFinished()
     */
    @Test
    public void testGetCurrentExerciseAfterFinished() {
        // Move through all exercises
        workout.moveToNextExercise(); // to exercise2
        workout.moveToNextExercise(); // to exercise3
        workout.moveToNextExercise(); // past last exercise

        // Verify finished state
        assertTrue(workout.isFinished());
        assertNull(workout.getCurrentExercise(),
                "getCurrentExercise should return null after workout is finished");

        // Multiple calls should still return null
        assertNull(workout.getCurrentExercise());
    }

    // ========== NEW TESTS ==========

    /**
     * Tests setName() correctly updates the workout name.
     */
    @Test
    public void testSetName() {
        // Initial name
        assertEquals("Full Body", workout.getName());

        // Update name
        workout.setName("Upper Body Focus");
        assertEquals("Upper Body Focus", workout.getName(),
                "Name should be updated after setName()");

        // Set to null should also work
        workout.setName(null);
        assertNull(workout.getName(), "Should accept null name");
    }

    /**
     * Tests setDescription() correctly updates the workout description.
     */
    @Test
    public void testSetDescription() {
        // Initial description
        assertEquals("Complete workout", workout.getDescription());

        // Update description
        workout.setDescription("Advanced strength training");
        assertEquals("Advanced strength training", workout.getDescription(),
                "Description should be updated after setDescription()");

        // Set to null should also work
        workout.setDescription(null);
        assertNull(workout.getDescription(), "Should accept null description");
    }

    /**
     * Tests setExercises() correctly updates the exercise list.
     */
    @Test
    public void testSetExercises() {
        // Initial exercises
        assertEquals(3, workout.getExercises().size());
        assertEquals(exercise1, workout.getCurrentExercise());

        // Create new exercise list
        Exercise newExercise1 = new Exercise(10, new ArrayList<>(), "Lunges", "Leg exercise");
        Exercise newExercise2 = new Exercise(11, new ArrayList<>(), "Pull-ups", "Back exercise");
        List<Exercise> newExercises = new ArrayList<>();
        newExercises.add(newExercise1);
        newExercises.add(newExercise2);

        // Update exercises
        workout.setExercises(newExercises);

        // Verify update
        assertEquals(2, workout.getExercises().size(),
                "Exercise list size should be updated");
        assertEquals(newExercise1, workout.getExercises().get(0),
                "First exercise should be the new exercise");
        assertEquals(newExercise2, workout.getExercises().get(1),
                "Second exercise should be the new exercise");

        // Note: currentExerciseIndex is not reset, so getCurrentExercise()
        // behavior depends on current index state
    }

    /**
     * Tests toString() returns proper string representation.
     */
    @Test
    public void testToString() {
        String result = workout.toString();

        assertNotNull(result, "toString() should not return null");
        assertTrue(result.contains("Full Body"),
                "toString() should contain workout name");
        assertTrue(result.contains("Complete workout"),
                "toString() should contain workout description");
        assertTrue(result.contains(":"),
                "toString() should contain separator colon");

        // Expected format: "name: description"
        assertEquals("Full Body: Complete workout", result,
                "toString() should follow 'name: description' format");
    }

    /**
     * Tests toString() with different name and description combinations.
     */
    @Test
    public void testToStringVariations() {
        workout.setName("Quick HIIT");
        workout.setDescription("15 minute intense workout");

        String result = workout.toString();
        assertEquals("Quick HIIT: 15 minute intense workout", result,
                "toString() should reflect updated name and description");
    }

    // ========== EDGE CASE TESTS ==========

    /**
     * Tests getCurrentExercise() with empty exercise list.
     */
    @Test
    public void testGetCurrentExerciseWithEmptyList() {
        // Create workout with empty exercise list
        Workout emptyWorkout = new Workout(99, new ArrayList<>(), "Empty", "No exercises");

        assertNull(emptyWorkout.getCurrentExercise(),
                "getCurrentExercise() should return null for empty exercise list");
    }

    /**
     * Tests getCurrentExercise() with null exercise list.
     */
    @Test
    public void testGetCurrentExerciseWithNullList() {
        // Create workout and set exercises to null
        Workout nullWorkout = new Workout(99, new ArrayList<>(), "Null", "Null exercises");
        nullWorkout.setExercises(null);

        assertNull(nullWorkout.getCurrentExercise(),
                "getCurrentExercise() should return null for null exercise list");
    }

    /**
     * Tests isFinished() with empty exercise list.
     */
    @Test
    public void testIsFinishedWithEmptyList() {
        // Create workout with empty exercise list
        Workout emptyWorkout = new Workout(99, new ArrayList<>(), "Empty", "No exercises");

        assertTrue(emptyWorkout.isFinished(),
                "isFinished() should return true for empty exercise list");
    }

    /**
     * Tests isFinished() with null exercise list.
     */
    @Test
    public void testIsFinishedWithNullList() {
        // Create workout and set exercises to null
        Workout nullWorkout = new Workout(99, new ArrayList<>(), "Null", "Null exercises");
        nullWorkout.setExercises(null);

        assertTrue(nullWorkout.isFinished(),
                "isFinished() should return true for null exercise list");
    }

    /**
     * Tests workout behavior after replacing exercises mid-workout.
     */
    @Test
    public void testReplaceExercisesMidWorkout() {
        // Start workout
        assertEquals(exercise1, workout.getCurrentExercise());

        // Move to second exercise
        workout.moveToNextExercise();
        assertEquals(exercise2, workout.getCurrentExercise());

        // Replace exercises with a shorter list
        Exercise newExercise = new Exercise(20, new ArrayList<>(), "Solo", "One exercise");
        List<Exercise> newExercises = new ArrayList<>();
        newExercises.add(newExercise);

        workout.setExercises(newExercises);

        // Current index is now 1, but new list has only 1 element (index 0)
        // So getCurrentExercise should return null (index out of bounds)
        assertNull(workout.getCurrentExercise(),
                "getCurrentExercise() should return null when index exceeds new list size");
        assertTrue(workout.isFinished(),
                "isFinished() should return true when index exceeds new list size");
    }

    /**
     * Tests workout with single exercise.
     */
    @Test
    public void testWorkoutWithSingleExercise() {
        Exercise singleExercise = new Exercise(50, new ArrayList<>(), "Only One", "Single exercise");
        List<Exercise> singleList = new ArrayList<>();
        singleList.add(singleExercise);

        Workout singleWorkout = new Workout(50, singleList, "Solo Workout", "One exercise only");

        // Should start with the exercise
        assertEquals(singleExercise, singleWorkout.getCurrentExercise());
        assertFalse(singleWorkout.isFinished());

        // After one move, should be finished
        singleWorkout.moveToNextExercise();
        assertTrue(singleWorkout.isFinished());
        assertNull(singleWorkout.getCurrentExercise());
    }

    /**
     * Tests that getExercises() returns the actual list (not a copy).
     * This verifies the current implementation behavior.
     */
    @Test
    public void testGetExercisesReturnsSameList() {
        List<Exercise> retrievedList = workout.getExercises();

        // Should be the same reference
        assertSame(workout.getExercises(), retrievedList,
                "getExercises() should return the same list reference");

        // Modifications to retrieved list affect workout
        Exercise newExercise = new Exercise(100, new ArrayList<>(), "Added", "Added exercise");
        retrievedList.add(newExercise);

        assertEquals(4, workout.getExercises().size(),
                "Changes to retrieved list should affect workout's exercise list");
    }
}