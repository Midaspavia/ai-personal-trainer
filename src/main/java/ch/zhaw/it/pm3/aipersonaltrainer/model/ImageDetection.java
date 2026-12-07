package ch.zhaw.it.pm3.aipersonaltrainer.model;

import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import javax.json.*;

/**
 * Manages pose detection by connecting to a Python server running MediaPipe.
 * Handles server startup, socket communication, and frame parsing.
 * Optionally provides debug logging at configurable intervals.
 */
public class ImageDetection {

    // === Timing Constants ===
    private static final long SERVER_STARTUP_WAIT_MS = 5000;
    private static final double MILLISECONDS_PER_SECOND = 1000.0;
    private static final int MIN_DEBUG_FRAMES = 1;

    // === Default Values ===
    private static final int DEFAULT_LANDMARK_ID = -1;
    private static final int FIRST_LANDMARK_INDEX = 0;

    // === Log Prefixes ===
    private static final String LOG_PREFIX = "[ImageDetection] ";
    private static final String PYTHON_LOG_PREFIX = "[PYTHON] ";
    private static final String DEBUG_LOG_PREFIX = "[DEBUG] ";

    // === Path Constants ===
    private static final String PYTHON_DIR = "python";
    private static final String POSE_SERVER_SCRIPT = "pose_detection_server.py";
    private static final String VENV_DIR = "venv";
    private static final String WINDOWS_SCRIPTS_DIR = "Scripts";
    private static final String UNIX_BIN_DIR = "bin";
    private static final String WINDOWS_PYTHON_EXE = "python.exe";
    private static final String UNIX_PYTHON_EXE = "python";

    // === System Property Keys ===
    private static final String USER_DIR_PROPERTY = "user.dir";
    private static final String OS_NAME_PROPERTY = "os.name";
    private static final String WINDOWS_OS_IDENTIFIER = "win";

    // === Environment Variable ===
    private static final String PYTHON_PATH_ENV = "PYTHON_PATH";

    // === JSON Keys ===
    private static final String JSON_KEY_TIMESTAMP = "timestamp_ms";
    private static final String JSON_KEY_LANDMARKS = "landmarks";
    private static final String JSON_KEY_ID = "id";
    private static final String JSON_KEY_X = "x";
    private static final String JSON_KEY_Y = "y";
    private static final String JSON_KEY_Z = "z";
    private static final String JSON_KEY_VISIBILITY = "visibility";
    private static final String JSON_KEY_PRESENCE = "presence";

    // === Log Messages ===
    private static final String MSG_WAITING_FOR_SERVER = "Waiting for Python Pose Server to start...";
    private static final String MSG_CONNECTED = "Connected to Python Pose Server.";
    private static final String MSG_LAUNCHING_SERVER = "Launching Python server...";
    private static final String MSG_PROCESS_TERMINATED = "Python process terminated.";
    private static final String DEBUG_FRAME_FORMAT = "Frame @ %d | First landmark → %s%n";

    // === Connection ===
    private final Socket socket;
    private final BufferedReader reader;
    private Process pythonProcess;

    // === Debug Configuration ===
    private final boolean debug;
    private final int debugFrames;
    private final double debugDuration;
    private long lastDebugTime = 0;
    private double debugIntervalMillis;

    /**
     * Creates an ImageDetection instance with default debug settings (disabled).
     *
     * @param host the hostname of the Python server
     * @param port the port of the Python server
     * @throws IOException if connection fails
     * @throws InterruptedException if startup wait is interrupted
     */
    public ImageDetection(String host, int port) throws IOException, InterruptedException {
        this(host, port, false, 10, 2.0);
    }

    /**
     * Creates an ImageDetection instance with custom debug settings.
     *
     * @param host the hostname of the Python server
     * @param port the port of the Python server
     * @param debug whether to enable debug logging
     * @param debugFrames number of debug frames to log during debugDuration
     * @param debugDuration duration in seconds over which to spread debug logs
     * @throws IOException if connection fails
     * @throws InterruptedException if startup wait is interrupted
     */
    public ImageDetection(String host, int port, boolean debug, int debugFrames, double debugDuration)
            throws IOException, InterruptedException {

        this.debug = debug;
        this.debugFrames = debugFrames;
        this.debugDuration = debugDuration;
        this.debugIntervalMillis = (debugDuration / Math.max(MIN_DEBUG_FRAMES, debugFrames)) * MILLISECONDS_PER_SECOND;

        startPythonServer();

        System.out.println(LOG_PREFIX + MSG_WAITING_FOR_SERVER);
        Thread.sleep(SERVER_STARTUP_WAIT_MS);

        this.socket = new Socket(host, port);
        this.reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        System.out.println(LOG_PREFIX + MSG_CONNECTED);
    }

    /**
     * Starts the Python pose detection server as a subprocess.
     * Detects the operating system and uses the appropriate Python executable.
     * Captures and logs server output in a separate daemon thread.
     *
     * @throws IOException if the server process cannot be started
     */
    private void startPythonServer() throws IOException {
        Path scriptPath = Paths.get(PYTHON_DIR, POSE_SERVER_SCRIPT).toAbsolutePath();
        Path projectRoot = Paths.get(System.getProperty(USER_DIR_PROPERTY));
        Path pythonPath;

        if (System.getProperty(OS_NAME_PROPERTY).toLowerCase().contains(WINDOWS_OS_IDENTIFIER)) {
            pythonPath = projectRoot.resolve(VENV_DIR).resolve(WINDOWS_SCRIPTS_DIR).resolve(WINDOWS_PYTHON_EXE);
        } else {
            pythonPath = projectRoot.resolve(VENV_DIR).resolve(UNIX_BIN_DIR).resolve(UNIX_PYTHON_EXE);
        }

        String pythonExe = System.getenv().getOrDefault(PYTHON_PATH_ENV, pythonPath.toString());
        System.out.println(LOG_PREFIX + MSG_LAUNCHING_SERVER);
        ProcessBuilder pb = new ProcessBuilder(pythonExe, scriptPath.toString());
        pb.redirectErrorStream(true);
        pb.directory(projectRoot.toFile());
        pythonProcess = pb.start();

        // Capture Python output
        Thread pythonLogger = new Thread(() -> {
            try (BufferedReader logReader = new BufferedReader(new InputStreamReader(pythonProcess.getInputStream()))) {
                String line;
                while ((line = logReader.readLine()) != null) {
                    System.out.println(PYTHON_LOG_PREFIX + line);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
        pythonLogger.setDaemon(true);
        pythonLogger.start();
    }

    /**
     * Reads and parses the next pose frame from the Python server.
     * Blocks until a frame is available or the connection is closed.
     *
     * @return the next pose frame or null if connection closed
     * @throws IOException if reading fails
     */
    public PoseFrame getNextFrame() throws IOException {
        String line = reader.readLine();
        if (line == null) {
            return null;
        }

        JsonReader jsonReader = Json.createReader(new StringReader(line));
        JsonObject jsonObject = jsonReader.readObject();
        jsonReader.close();

        long timestamp = jsonObject.containsKey(JSON_KEY_TIMESTAMP)
                ? jsonObject.getJsonNumber(JSON_KEY_TIMESTAMP).longValue()
                : System.currentTimeMillis();

        JsonArray landmarksArray = jsonObject.getJsonArray(JSON_KEY_LANDMARKS);
        List<Landmark> landmarks = new ArrayList<>();

        for (JsonValue value : landmarksArray) {
            JsonObject lm = value.asJsonObject();
            landmarks.add(new Landmark(
                    lm.getInt(JSON_KEY_ID, DEFAULT_LANDMARK_ID),
                    (float) lm.getJsonNumber(JSON_KEY_X).doubleValue(),
                    (float) lm.getJsonNumber(JSON_KEY_Y).doubleValue(),
                    (float) lm.getJsonNumber(JSON_KEY_Z).doubleValue(),
                    (float) lm.getJsonNumber(JSON_KEY_VISIBILITY).doubleValue(),
                    (float) lm.getJsonNumber(JSON_KEY_PRESENCE).doubleValue()
            ));
        }

        PoseFrame frame = new PoseFrame(landmarks, timestamp);
        debugLog(frame);
        return frame;
    }

    /**
     * Logs debug information about a frame if debug mode is enabled.
     * Respects the configured debug interval to avoid excessive logging.
     *
     * @param frame the frame to log
     */
    private void debugLog(PoseFrame frame) {
        if (!debug || frame.isEmpty()) {
            return;
        }

        long now = System.currentTimeMillis();
        if (now - lastDebugTime >= debugIntervalMillis) {
            lastDebugTime = now;
            Landmark first = frame.getLandmarks().get(FIRST_LANDMARK_INDEX);
            System.out.printf(DEBUG_LOG_PREFIX + DEBUG_FRAME_FORMAT,
                    frame.getTimestamp(), first.toString());
        }
    }

    /**
     * Closes the connection and terminates the Python server process.
     *
     * @throws IOException if closing the connection fails
     */
    public void close() throws IOException {
        reader.close();
        socket.close();

        if (pythonProcess != null && pythonProcess.isAlive()) {
            pythonProcess.destroy();
            System.out.println(LOG_PREFIX + MSG_PROCESS_TERMINATED);
        }
    }
}