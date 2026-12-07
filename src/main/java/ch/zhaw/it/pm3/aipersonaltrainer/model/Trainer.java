package ch.zhaw.it.pm3.aipersonaltrainer.model;

import javafx.application.Platform;

import java.util.*;

/**
 * Manages workout execution and coordinates between pose detection,
 * exercise evaluation, and UI updates.
 * Acts as a facade controller that orchestrates the training session.
 */
public class Trainer {

    // === Target Configuration ===
    private static final int TARGET_REPS = 10;

    // === Connection Settings ===
    private static final String LOCALHOST = "127.0.0.1";
    private static final int POSE_SERVER_PORT = 65432;

    // === Thread Timing (milliseconds) ===
    private static final int FRAME_WAIT_TIME_MS = 100;
    private static final int FRAME_SLEEP_TIME_MS = 30;
    private static final int COMPLETION_DELAY_MS = 2000;
    private static final int THREAD_JOIN_TIMEOUT_MS = 500;

    // === Initial Values ===
    private static final int INITIAL_REP_COUNT = 0;
    private static final double INITIAL_SCORE = 0.0;

    // === Rep Display Offset ===
    private static final int REP_NUMBER_OFFSET = 1;

    // === Status Messages ===
    private static final String STATUS_READY = "Ready";
    private static final String STATUS_POSITIONING = "⚠️ Positioning";

    // === Exercise Name Keywords ===
    private static final String KEYWORD_SQUAT = "squat";
    private static final String KEYWORD_KNIEBEUGE = "kniebeuge";
    private static final String KEYWORD_JUMP = "jump";
    private static final String KEYWORD_JUMPING_JACK = "jumping jack";
    private static final String KEYWORD_HAMPELMANN = "hampelmann";
    private static final String KEYWORD_PUSHUP = "pushup";
    private static final String KEYWORD_PUSH_UP = "push-up";
    private static final String KEYWORD_LIEGESTUETZ = "liegestütz";

    // === Body Visibility Check Keywords ===
    private static final String KEYWORD_FULL_BODY = "Full body";
    private static final String KEYWORD_STEP_BACK = "Step back";
    private static final String KEYWORD_NO_PERSON = "No person";

    // === Summary Messages ===
    private static final String SUMMARY_HEADER = "Summary for ";
    private static final String SUMMARY_UNKNOWN_EXERCISE = "Unknown Exercise";
    private static final String SUMMARY_REPS_LABEL = "Repetitions: ";
    private static final String SUMMARY_REP_FORMAT = "Rep %d: Score %.1f%%\n";
    private static final String SUMMARY_SEPARATOR = "/";
    private static final String SUMMARY_NEWLINE = "\n";
    private static final String SUMMARY_COLON_SUFFIX = ":\n";

    // === Console Output Messages ===
    private static final String CONSOLE_HEADER = "\n=== EXERCISE SUMMARY ===";
    private static final String CONSOLE_REPS_LABEL = "Repetitions: ";
    private static final String CONSOLE_REP_FORMAT = "Rep %d: Score %.1f%%\n";
    private static final String CONSOLE_FOOTER = "==============================\n";
    private static final String CONSOLE_REP_COMPLETED_FORMAT = "✅ Rep %d/%d - Score: %.1f%%";

    // === Error Messages ===
    private static final String ERROR_WORKOUT_NOT_FOUND = "Workout with ID %d not found";
    private static final String ERROR_EXERCISE_NOT_FOUND = "Exercise with ID %d not found";
    private static final String ERROR_WORKOUT_NO_EXERCISES = "Workout has no exercises";
    private static final String ERROR_NO_CURRENT_EXERCISE = "No current exercise available";

    private ImageProcessing imageProcessing;
    private final Map<Integer, Workout> workouts;
    private final Map<Integer, Exercise> exercises;
    private Workout currentWorkout;
    private final List<TrainerListener> listeners = new ArrayList<>();

    private ExerciseRepCounter repCounter;
    private int currentRepCount = INITIAL_REP_COUNT;

    /**
     * Stores current feedback for synchronizing late-joining listeners.
     */
    private Feedback currentFeedback;

    /**
     * Stores current status message for synchronizing late-joining listeners.
     */
    private String currentStatus = STATUS_READY;

    private Thread monitoringThread;
    private volatile boolean running = false;

    /**
     * Creates a new Trainer and initializes workouts and exercises from data sources.
     */
    public Trainer() {
        this.workouts = new HashMap<>();

        for (Workout workout : Workout.getWorkouts()) {
            workouts.put(workout.getwId(), workout);
        }

        this.exercises = new HashMap<>();
        for (Exercise exercise : Exercise.getExercises()) {
            exercises.put(exercise.geteID(), exercise);
        }
    }

    // === Listener Management ===

    /**
     * Adds a listener to receive training updates.
     * Immediately synchronizes the listener with current state.
     *
     * @param listener the listener to add
     */
    public void addListener(TrainerListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);

            // Synchronize new listener with current state
            if (currentFeedback != null) {
                listener.onFeedbackUpdate(currentFeedback);
            }
            if (currentStatus != null) {
                listener.onStatusUpdate(currentStatus);
            }
            listener.onRepCountUpdate(currentRepCount, TARGET_REPS);
        }
    }

    /**
     * Removes a listener from receiving updates.
     *
     * @param listener the listener to remove
     */
    public void removeListener(TrainerListener listener) {
        listeners.remove(listener);
    }

    /**
     * Notifies all listeners of a feedback update.
     *
     * @param feedback the new feedback
     */
    private void notifyFeedbackUpdate(Feedback feedback) {
        this.currentFeedback = feedback;
        for (TrainerListener listener : listeners) {
            listener.onFeedbackUpdate(feedback);
        }
    }

    /**
     * Notifies all listeners of a status update.
     *
     * @param status the new status message
     */
    private void notifyStatusUpdate(String status) {
        this.currentStatus = status;
        for (TrainerListener listener : listeners) {
            listener.onStatusUpdate(status);
        }
    }

    /**
     * Notifies all listeners of a rep count update.
     *
     * @param current current rep count
     */
    private void notifyRepCountUpdate(int current) {
        for (TrainerListener listener : listeners) {
            listener.onRepCountUpdate(current, TARGET_REPS);
        }
    }

    // === Workout / Exercise Start ===

    /**
     * Starts a workout by ID.
     *
     * @param workoutId the workout ID
     * @throws IllegalArgumentException if workout not found
     * @throws IllegalStateException if workout has no exercises
     */
    public void startWorkout(int workoutId) {
        Workout workout = workouts.get(workoutId);
        if (workout == null) {
            throw new IllegalArgumentException(String.format(ERROR_WORKOUT_NOT_FOUND, workoutId));
        }
        workout.reset();
        this.currentWorkout = workout;

        Exercise firstExercise = currentWorkout.getCurrentExercise();
        if (firstExercise == null) {
            throw new IllegalStateException(ERROR_WORKOUT_NO_EXERCISES);
        }

        resetExerciseState();
        initializeRepCounter(firstExercise);
        firstExercise.execute();
    }

    /**
     * Starts an exercise by ID.
     *
     * @param exerciseId the exercise ID
     * @throws IllegalArgumentException if exercise not found
     */
    public void startExercise(int exerciseId) {
        Exercise exercise = exercises.get(exerciseId);
        if (exercise == null) {
            throw new IllegalArgumentException(String.format(ERROR_EXERCISE_NOT_FOUND, exerciseId));
        }

        resetExerciseState();
        initializeRepCounter(exercise);
        exercise.execute();
    }

    /**
     * Resets all exercise-related state variables to their initial values.
     * This ensures a clean state when starting a new exercise.
     */
    private void resetExerciseState() {
        stopMonitoring();

        this.currentRepCount = INITIAL_REP_COUNT;
        this.currentFeedback = null;
        this.currentStatus = STATUS_READY;
        this.repCounter = null;

        // Notify listeners of reset state
        Platform.runLater(() -> {
            notifyRepCountUpdate(INITIAL_REP_COUNT);
            notifyStatusUpdate(STATUS_READY);
            notifyFeedbackUpdate(new Feedback(new LinkedHashMap<>(), "", INITIAL_SCORE));
        });
    }

    /**
     * Initializes the appropriate rep counter based on exercise name.
     * Supports squats, jumping jacks, and push-ups with their various name variations.
     *
     * @param exercise the exercise to initialize counter for
     */
    private void initializeRepCounter(Exercise exercise) {
        String exerciseName = exercise.getName().toLowerCase();

        if (exerciseName.contains(KEYWORD_SQUAT) || exerciseName.contains(KEYWORD_KNIEBEUGE)) {
            repCounter = new SquatRepCounter();
        } else if (exerciseName.contains(KEYWORD_JUMP)
                || exerciseName.contains(KEYWORD_JUMPING_JACK)
                || exerciseName.contains(KEYWORD_HAMPELMANN)) {
            repCounter = new JumpingJackRepCounter();
        } else if (exerciseName.contains(KEYWORD_PUSHUP)
                || exerciseName.contains(KEYWORD_PUSH_UP)
                || exerciseName.contains(KEYWORD_LIEGESTUETZ)) {
            repCounter = new PushUpRepCounter();
        }
    }

    // === Monitoring / Frame Processing ===

    /**
     * Begins monitoring pose detection frames and processing them.
     * Runs on a background thread and updates listeners with feedback.
     */
    public void beginMonitoring() {
        stopMonitoring();

        // Small delay to ensure thread is fully stopped
        try {
            Thread.sleep(100);
        } catch (InterruptedException ignored) {}

        running = true;

        monitoringThread = new Thread(() -> {
            try {
                ImageDetection imageDetection = new ImageDetection(LOCALHOST, POSE_SERVER_PORT);

                Exercise currentExercise = currentWorkout != null
                        ? currentWorkout.getCurrentExercise()
                        : null;

                if (currentExercise == null) {
                    throw new IllegalStateException(ERROR_NO_CURRENT_EXERCISE);
                }

                this.imageProcessing = new ImageProcessing(
                        imageDetection,
                        currentExercise.getStrategies()
                );

                while (running) {
                    PoseFrame frame = imageDetection.getNextFrame();
                    if (frame == null) {
                        Thread.sleep(FRAME_WAIT_TIME_MS);
                        continue;
                    }

                    Feedback feedback = imageProcessing.evaluate(frame);

                    // Check if body is fully visible
                    boolean bodyFullyVisible = !feedback.getSummaryMessage().contains(KEYWORD_FULL_BODY)
                            && !feedback.getSummaryMessage().contains(KEYWORD_STEP_BACK)
                            && !feedback.getSummaryMessage().contains(KEYWORD_NO_PERSON);

                    if (repCounter != null && bodyFullyVisible) {
                        boolean repCompleted = repCounter.processFrame(frame, feedback);

                        if (repCompleted) {
                            currentRepCount = repCounter.getRepCount();
                            Feedback lastRepFeedback = repCounter.getLastRepFeedback();

                            if (lastRepFeedback != null) {
                                System.out.printf(CONSOLE_REP_COMPLETED_FORMAT + "%n",
                                        currentRepCount, TARGET_REPS,
                                        lastRepFeedback.getScore() * 100);

                                Platform.runLater(() -> {
                                    notifyFeedbackUpdate(lastRepFeedback);
                                    updateStatusMessage();
                                });
                            }

                            if (currentRepCount >= TARGET_REPS) {
                                Thread.sleep(COMPLETION_DELAY_MS);
                                Platform.runLater(this::endExercise);
                                break;
                            }
                        } else if (currentRepCount == INITIAL_REP_COUNT) {
                            // Clear positioning warning when body becomes visible (only before first rep)
                            Platform.runLater(() -> notifyFeedbackUpdate(new Feedback(
                                    new LinkedHashMap<>(), "", INITIAL_SCORE)));
                        }

                        Platform.runLater(this::updateStatusMessage);
                    } else if (repCounter != null) {
                        // Body not fully visible - show positioning feedback
                        Platform.runLater(() -> {
                            notifyStatusUpdate(STATUS_POSITIONING);
                            notifyFeedbackUpdate(feedback);
                        });
                    }

                    Thread.sleep(FRAME_SLEEP_TIME_MS);
                }

                imageDetection.close();

            } catch (Exception e) {
                System.err.println("Error in monitoring thread: " + e.getMessage());
            } finally {
                running = false;
            }
        });
        monitoringThread.setDaemon(true);
        monitoringThread.start();
    }

    /**
     * Updates status message based on current rep counter state.
     * Notifies listeners of the new status and rep count.
     */
    private void updateStatusMessage() {
        if (repCounter == null) {
            notifyStatusUpdate(STATUS_READY);
            notifyRepCountUpdate(INITIAL_REP_COUNT);
            return;
        }

        String state = repCounter.getStateDescription();
        notifyStatusUpdate(state);
        notifyRepCountUpdate(currentRepCount);
    }

    /**
     * Stops the monitoring thread gracefully.
     */
    private void stopMonitoring() {
        running = false;

        if (monitoringThread != null && monitoringThread.isAlive()) {
            try {
                monitoringThread.join(THREAD_JOIN_TIMEOUT_MS);
                if (monitoringThread.isAlive()) {
                    monitoringThread.interrupt();
                }
            } catch (InterruptedException ignored) {}
        }

        monitoringThread = null;
    }

    /**
     * Creates a summary for the current exercise including rep scores.
     *
     * @return formatted summary string
     */
    public String createExerciseSummary() {
        Exercise currentExercise = currentWorkout != null
                ? currentWorkout.getCurrentExercise()
                : null;

        StringBuilder summary = new StringBuilder();
        summary.append(SUMMARY_HEADER)
                .append(currentExercise != null ? currentExercise.getName() : SUMMARY_UNKNOWN_EXERCISE)
                .append(SUMMARY_COLON_SUFFIX);
        summary.append(SUMMARY_REPS_LABEL)
                .append(currentRepCount)
                .append(SUMMARY_SEPARATOR)
                .append(TARGET_REPS)
                .append(SUMMARY_NEWLINE);

        if (repCounter != null) {
            List<Feedback> allReps = repCounter.getAllRepFeedbacks();
            for (int i = 0; i < allReps.size(); i++) {
                summary.append(String.format(SUMMARY_REP_FORMAT,
                        i + REP_NUMBER_OFFSET, allReps.get(i).getScore() * 100));
            }
        }

        return summary.toString();
    }

    /**
     * Ends the current exercise.
     * Stops monitoring and prints a summary to console.
     */
    public void endExercise() {
        stopMonitoring();

        if (repCounter != null) {
            System.out.println(CONSOLE_HEADER);
            System.out.println(CONSOLE_REPS_LABEL + currentRepCount + SUMMARY_SEPARATOR + TARGET_REPS);
            List<Feedback> allReps = repCounter.getAllRepFeedbacks();
            for (int i = 0; i < allReps.size(); i++) {
                System.out.printf(CONSOLE_REP_FORMAT,
                        i + REP_NUMBER_OFFSET, allReps.get(i).getScore() * 100);
            }
            System.out.println(CONSOLE_FOOTER);
        }
    }

    /**
     * Ends the current workout and stops monitoring.
     */
    public void endWorkout() {
        stopMonitoring();
        this.currentWorkout = null;
    }

    /**
     * Adds a workout to the available workouts.
     *
     * @param workout the workout to add
     */
    public void addWorkout(Workout workout) {
        workouts.put(workout.getwId(), workout);
    }

    /**
     * Adds an exercise to the available exercises.
     *
     * @param exercise the exercise to add
     */
    public void addExercise(Exercise exercise) {
        exercises.put(exercise.geteID(), exercise);
    }

    /**
     * Returns the current workout.
     *
     * @return current workout or null if none active
     */
    public Workout getCurrentWorkout() {
        return currentWorkout;
    }

    /**
     * Returns the current repetition count.
     *
     * @return number of completed reps
     */
    public int getRepCount() {
        return currentRepCount;
    }
}