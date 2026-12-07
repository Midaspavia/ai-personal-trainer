package ch.zhaw.it.pm3.aipersonaltrainer;

import ch.zhaw.it.pm3.aipersonaltrainer.model.ImageDetection;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class ImageDetectionStartupTest {

    /**
     * Non-functional test:
     * Checks how long it takes for the Python pose detection server to start
     * and for the Java client to establish a connection.
     */
    @Test
    public void testPythonServerStartupTime() {
        long startTime = System.currentTimeMillis();

        ImageDetection detection = null;

        try {
            detection = new ImageDetection("127.0.0.1", 65432);

        } catch (Exception e) {
            fail("Python server failed to start or connect: " + e.getMessage());
        }

        long totalTime = System.currentTimeMillis() - startTime;

        System.out.println("Python server startup + connection time: " + totalTime + " ms");

        // Non-functional requirement: must start and connect within 10_000ms
        assertTrue(totalTime <= 10_000,
                "Startup time exceeded limit. Took " + totalTime + " ms");

        // cleanup
        try {
            detection.close();
        } catch (Exception ignore) {}
    }
}
