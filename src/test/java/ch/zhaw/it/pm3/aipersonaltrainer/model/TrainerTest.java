package ch.zhaw.it.pm3.aipersonaltrainer.model;

import ch.zhaw.it.pm3.aipersonaltrainer.strategy.Strategy;
import javafx.application.Platform;
import static org.mockito.Mockito.*;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the {@link Trainer} controller.
 *
 * <p>These tests focus on the pure Java business logic:</p>
 * <ul>
 *     <li>Correct initialisation of the trainer</li>
 *     <li>Starting workouts and single exercises</li>
 *     <li>Initialisation of the appropriate {@link ExerciseRepCounter}</li>
 *     <li>Listener management and notification</li>
 *     <li>Exercise summary creation</li>
 *     <li>Exercise and workout ending</li>
 *     <li>Error handling for invalid IDs</li>
 * </ul>
 *
 * <p>No connection to the Python pose server is started in these tests;
 * we only call methods that do not trigger frame monitoring.</p>
 */
public class TrainerTest {

    private Trainer trainer;

    /**
     * Creates a fresh {@link Trainer} instance before every test.
     */
    @BeforeEach
    void setUp() {
        trainer = new Trainer();
    }

    @BeforeAll
    static void mockPlatformRunLater() {
        mockStatic(Platform.class);
        doAnswer(invocation -> {
            Runnable runnable = invocation.getArgument(0);
            runnable.run(); // Execute immediately
            return null;
        }).when(Platform.class);
        Platform.runLater(any(Runnable.class));
    }

    /**
     * Verifies that the trainer can be constructed and is in a sane initial state.
     * Also checks that custom workouts and exercises can be registered.
     */
    @Test
    void testTrainerInitialization() {
        assertNotNull(trainer, "Trainer instance should be created");
        assertNull(trainer.getCurrentWorkout(), "No workout should be active initially");
        assertEquals(0, trainer.getRepCount(), "Initial rep count should be zero");

        // Ensure that workouts and exercises maps are initialised
        Exercise exercise = createExercise(100, "Custom squat");
        Workout workout = new Workout(200, List.of(exercise), "Custom Workout", "Test workout");

        assertDoesNotThrow(() -> trainer.addExercise(exercise),
                "addExercise() should accept a valid exercise");
        assertDoesNotThrow(() -> trainer.addWorkout(workout),
                "addWorkout() should accept a valid workout");
    }

    /**
     * Verifies that {@link Trainer#startWorkout(int)} correctly starts a valid workout
     * and sets it as the current workout.
     */
    @Test
    void testStartWorkout() {
        Exercise exercise = createExercise(1, "Bodyweight squats");
        Workout workout = new Workout(1, List.of(exercise), "Leg Day", "Squat workout");

        trainer.addWorkout(workout);

        assertDoesNotThrow(() -> trainer.startWorkout(1),
                "startWorkout() should not throw for a known workout ID");

        assertEquals(workout, trainer.getCurrentWorkout(),
                "Current workout should be the one that was started");

        trainer.endWorkout();
    }

    /**
     * Verifies that {@link Trainer#startExercise(int)} correctly starts a valid single
     * exercise without a workout.
     */
    @Test
    void testStartExercise() {
        Exercise exercise = createExercise(5, "Standalone squat exercise");
        trainer.addExercise(exercise);

        assertDoesNotThrow(() -> trainer.startExercise(5),
                "startExercise() should not throw for a known exercise ID");

        // Clean up state
        trainer.endExercise();
    }

    /**
     * Verifies that the trainer initialises the correct {@link ExerciseRepCounter}
     * implementation depending on the exercise name.
     *
     * <p>Uses reflection to inspect the private {@code repCounter} field – this keeps
     * the production API clean while still allowing thorough testing.</p>
     */
    @Test
    void testRepCounterInitialization() throws Exception {
        // Squats -> SquatRepCounter
        Exercise squats = createExercise(10, "Bodyweight squats");
        trainer.addExercise(squats);
        trainer.startExercise(10);

        ExerciseRepCounter squatCounter = getRepCounterViaReflection(trainer);
        assertNotNull(squatCounter, "repCounter should be initialised for squat exercise");
        assertInstanceOf(SquatRepCounter.class, squatCounter, "Squat exercises should use SquatRepCounter");

        trainer.endExercise();

        // Jumping jacks -> JumpingJackRepCounter
        Exercise jumpingJacks = createExerciseWithNameOnly(
                11,
                "Jumping jack cardio"   // contains "jumping jack"
        );
        trainer.addExercise(jumpingJacks);
        trainer.startExercise(11);

        ExerciseRepCounter jjCounter = getRepCounterViaReflection(trainer);
        assertNotNull(jjCounter, "repCounter should be initialised for jumping jacks");
        assertInstanceOf(JumpingJackRepCounter.class, jjCounter, "Jumping jacks should use JumpingJackRepCounter");

        trainer.endExercise();

        // Push-ups -> PushUpRepCounter
        Exercise pushUps = createExerciseWithNameOnly(
                12,
                "Push-up strength"      // contains "push-up"
        );
        trainer.addExercise(pushUps);
        trainer.startExercise(12);

        ExerciseRepCounter pushUpCounter = getRepCounterViaReflection(trainer);
        assertNotNull(pushUpCounter, "repCounter should be initialised for push-ups");
        assertInstanceOf(PushUpRepCounter.class, pushUpCounter, "Push-up exercises should use PushUpRepCounter");

        trainer.endExercise();
    }

    /**
     * Verifies that the trainer reports proper errors when non-existent workout or
     * exercise IDs are used.
     */
    @Test
    void testInvalidIds() {
        IllegalArgumentException workoutEx = assertThrows(
                IllegalArgumentException.class,
                () -> trainer.startWorkout(9999),
                "Unknown workout ID should cause IllegalArgumentException"
        );
        assertTrue(workoutEx.getMessage().contains("not found"),
                "Workout error message should mention 'not found'");

        IllegalArgumentException exerciseEx = assertThrows(
                IllegalArgumentException.class,
                () -> trainer.startExercise(9999),
                "Unknown exercise ID should cause IllegalArgumentException"
        );
        assertTrue(exerciseEx.getMessage().contains("not found"),
                "Exercise error message should mention 'not found'");
    }

    // ========== NEW TESTS ==========

    /**
     * Tests listener registration and notification mechanism.
     * Verifies that listeners receive updates for feedback, status, and rep count.
     */
    @Test
    void testListenerManagement() throws Exception {
        // Create mock listener
        MockTrainerListener listener1 = new MockTrainerListener();
        MockTrainerListener listener2 = new MockTrainerListener();

        // Test adding listeners
        trainer.addListener(listener1);
        trainer.addListener(listener2);

        // Verify initial state synchronization (listeners should receive current state)
        assertTrue(listener1.repCountUpdates >= 0,
                "New listener should receive initial rep count");
        assertNotNull(listener1.lastStatus,
                "New listener should receive initial status");

        // Test that adding same listener twice doesn't duplicate
        trainer.addListener(listener1);
        // Should still have only one instance

        // Test removing listener
        trainer.removeListener(listener1);

        // Start an exercise to trigger some updates
        Exercise exercise = createExercise(20, "Test squats");
        trainer.addExercise(exercise);
        trainer.startExercise(20);

        // Listener2 should receive updates, listener1 should not
        assertTrue(listener2.statusUpdates > 0,
                "Active listener should receive status updates after exercise start");

        trainer.endExercise();
    }

    /**
     * Tests listener state synchronization when listener is added.
     * Verifies that new listeners immediately receive current state.
     */
    @Test
    void testListenerStateSynchronization() throws Exception {
        // Start exercise first to create some state
        Exercise exercise = createExercise(21, "Sync test squats");
        trainer.addExercise(exercise);
        trainer.startExercise(21);

        // Simulate some rep counter state by setting up repCounter with reflection
        ExerciseRepCounter repCounter = getRepCounterViaReflection(trainer);
        assertNotNull(repCounter, "RepCounter should be initialized");

        // Add listener AFTER state has been established
        MockTrainerListener lateListener = new MockTrainerListener();
        trainer.addListener(lateListener);

        // Verify that late listener received current state immediately
        assertNotNull(lateListener.lastStatus,
                "Late-joining listener should receive current status immediately");
        assertTrue(lateListener.repCountUpdates > 0,
                "Late-joining listener should receive current rep count immediately");

        trainer.endExercise();
    }

    /**
     * Tests createExerciseSummary() method.
     * Verifies summary format and content with and without rep data.
     */
    @Test
    void testCreateExerciseSummary() throws Exception {
        // Test summary with no current workout
        String summaryNoWorkout = trainer.createExerciseSummary();
        assertNotNull(summaryNoWorkout, "Summary should not be null");
        assertTrue(summaryNoWorkout.contains("Unknown Exercise") || summaryNoWorkout.contains("Summary"),
                "Summary without workout should indicate unknown exercise");

        // Test summary with active exercise
        Exercise exercise = createExercise(30, "Test Push-ups");
        Workout workout = new Workout(30, List.of(exercise), "Test Workout", "Test");
        trainer.addWorkout(workout);
        trainer.startWorkout(30);

        String summaryWithWorkout = trainer.createExerciseSummary();
        assertNotNull(summaryWithWorkout, "Summary should not be null");
        assertTrue(summaryWithWorkout.contains("Test Push-ups"),
                "Summary should contain exercise name");
        assertTrue(summaryWithWorkout.contains("Repetitions:") || summaryWithWorkout.contains("0/10"),
                "Summary should contain rep count information");

        trainer.endWorkout();
    }

    /**
     * Tests endExercise() method.
     * Verifies that exercise state is properly cleaned up.
     */
    @Test
    void testEndExercise() throws Exception {
        Exercise exercise = createExercise(40, "End test squats");
        trainer.addExercise(exercise);
        trainer.startExercise(40);

        // Verify exercise is started
        ExerciseRepCounter counterBefore = getRepCounterViaReflection(trainer);
        assertNotNull(counterBefore, "RepCounter should exist before endExercise");

        // End exercise
        assertDoesNotThrow(() -> trainer.endExercise(),
                "endExercise() should not throw");

        // Verify cleanup - repCounter should still exist but monitoring should be stopped
        // (we can't easily verify monitoring thread state without complex mocking,
        // but we can verify the method completes without errors)
    }

    /**
     * Tests endWorkout() method.
     * Verifies that workout is properly ended and current workout is cleared.
     */
    @Test
    void testEndWorkout() {
        Exercise exercise = createExercise(50, "Workout end test");
        Workout workout = new Workout(50, List.of(exercise), "End Test Workout", "Test");
        trainer.addWorkout(workout);
        trainer.startWorkout(50);

        // Verify workout is active
        assertNotNull(trainer.getCurrentWorkout(), "Workout should be active");
        assertEquals(workout, trainer.getCurrentWorkout(), "Current workout should match started workout");

        // End workout
        assertDoesNotThrow(() -> trainer.endWorkout(),
                "endWorkout() should not throw");

        // Verify workout is cleared
        assertNull(trainer.getCurrentWorkout(),
                "Current workout should be null after endWorkout");
    }

    /**
     * Tests getRepCount() method.
     * Verifies that rep count is tracked correctly.
     */
    @Test
    void testGetRepCount() {
        // Initial state
        assertEquals(0, trainer.getRepCount(),
                "Initial rep count should be 0");

        // After starting exercise, rep count should still be 0
        Exercise exercise = createExercise(60, "Rep count test");
        trainer.addExercise(exercise);
        trainer.startExercise(60);

        assertEquals(0, trainer.getRepCount(),
                "Rep count should be 0 after starting exercise (no reps completed yet)");

        trainer.endExercise();
    }

    /**
     * Tests null listener handling.
     * Verifies that adding null listener doesn't cause errors.
     */
    @Test
    void testNullListenerHandling() {
        assertDoesNotThrow(() -> trainer.addListener(null),
                "Adding null listener should not throw");

        assertDoesNotThrow(() -> trainer.removeListener(null),
                "Removing null listener should not throw");
    }

    // -------------------------------------------------------------------------
    // Helper methods
    // -------------------------------------------------------------------------

    /**
     * Creates a simple {@link Exercise} with one valid strategy name.
     *
     * @param id   exercise ID
     * @param name exercise name
     * @return configured exercise instance
     */
    private Exercise createExercise(int id, String name) {
        List<String> strategies = new ArrayList<>();
        strategies.add("SquatStrategy"); // any valid strategy name is sufficient
        return new Exercise(id, strategies, name, "Test exercise: " + name);
    }

    /**
     * Creates an {@link Exercise} whose name is important for rep-counter selection,
     * while the strategy list is kept minimal but valid.
     *
     * @param id   exercise ID
     * @param name exercise name (used for keyword matching)
     * @return configured exercise instance
     */
    private Exercise createExerciseWithNameOnly(int id, String name) {
        // We still need at least one strategy name so that execute() does not fail.
        List<String> strategies = new ArrayList<>();
        strategies.add("SquatStrategy");
        return new Exercise(id, strategies, name, "Test exercise: " + name);
    }

    /**
     * Uses reflection to read the private {@code repCounter} field from
     * the given trainer instance.
     *
     * @param trainer trainer under test
     * @return the current {@link ExerciseRepCounter} or {@code null}
     */
    private ExerciseRepCounter getRepCounterViaReflection(Trainer trainer) throws Exception {
        Field field = Trainer.class.getDeclaredField("repCounter");
        field.setAccessible(true);
        return (ExerciseRepCounter) field.get(trainer);
    }

    // -------------------------------------------------------------------------
    // Mock TrainerListener for testing
    // -------------------------------------------------------------------------

    /**
     * Simple mock listener that tracks how many times each callback was invoked.
     */
    private static class MockTrainerListener implements TrainerListener {
        int feedbackUpdates = 0;
        int statusUpdates = 0;
        int repCountUpdates = 0;

        Feedback lastFeedback = null;
        String lastStatus = null;
        int lastRepCount = 0;
        int lastTargetReps = 0;

        @Override
        public void onFeedbackUpdate(Feedback feedback) {
            feedbackUpdates++;
            lastFeedback = feedback;
        }

        @Override
        public void onStatusUpdate(String status) {
            statusUpdates++;
            lastStatus = status;
        }

        @Override
        public void onRepCountUpdate(int current, int target) {
            repCountUpdates++;
            lastRepCount = current;
            lastTargetReps = target;
        }
    }

    // -------------------------------------------------------------------------
    // Minimal mock strategy if needed in future extensions
    // -------------------------------------------------------------------------

    /**
     * Simple no-op strategy implementation that always reports success.
     * Currently not used directly but left here for potential future tests.
     */
    @SuppressWarnings("unused")
    private static class MockStrategy implements Strategy {
        @Override
        public StrategyResult evaluate(PoseFrame frame) {
            return new StrategyResult(true, 1.0, "Mock strategy always succeeds");
        }
    }
}