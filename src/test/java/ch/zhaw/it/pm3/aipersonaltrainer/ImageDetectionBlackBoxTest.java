package ch.zhaw.it.pm3.aipersonaltrainer;

import ch.zhaw.it.pm3.aipersonaltrainer.model.ImageDetection;

import ch.zhaw.it.pm3.aipersonaltrainer.model.Landmark;
import ch.zhaw.it.pm3.aipersonaltrainer.model.PoseFrame;
import org.junit.jupiter.api.*;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;

import static org.junit.jupiter.api.Assertions.*;


public class ImageDetectionBlackBoxTest {

    private static final int TEST_PORT = 55555;

    
    //Creates a fake "Python pose server" that sends exactly one JSON frame.   
    private Thread startFakePythonServer() throws IOException {
        ServerSocket serverSocket = new ServerSocket(TEST_PORT);

        Thread serverThread = new Thread(() -> {
            try (Socket client = serverSocket.accept();
                 BufferedWriter writer = new BufferedWriter(
                         new OutputStreamWriter(client.getOutputStream()))) {

                // A minimal, valid PoseFrame JSON
                String fakeJson = "{\"timestamp_ms\":123456,"
                        + "\"landmarks\":["
                        + "{\"id\":0,\"x\":0.1,\"y\":0.2,\"z\":0.3,\"visibility\":0.9,\"presence\":1.0},"
                        + "{\"id\":1,\"x\":0.4,\"y\":0.5,\"z\":0.6,\"visibility\":0.8,\"presence\":1.0}"
                        + "]}\n";

                writer.write(fakeJson);
                writer.flush();
                Thread.sleep(500);

            } catch (Exception ignored) {
            }
        });

        serverThread.start();
        return serverThread;
    }

    @Test
    public void testImageDetectionParsesValidPoseFrame() throws Exception {
        Thread serverThread = startFakePythonServer();

        ImageDetection detection = new ImageDetection("127.0.0.1", TEST_PORT, false, 0, 0);

        PoseFrame frame = detection.getNextFrame();

        assertNotNull(frame, "Frame must not be null");

        assertEquals(123456L, frame.getTimestamp(), 
                "Timestamp should match JSON");

        assertEquals(2, frame.getLandmarks().size(),
                "Landmark count must match JSON");

        Landmark first = frame.getLandmarks().getFirst();
        assertEquals(0, first.getId());
        assertEquals(0.1f, first.getX(), 0.0001);
        assertEquals(0.2f, first.getY(), 0.0001);
        assertEquals(0.3f, first.getZ(), 0.0001);
        assertEquals(0.9f, first.getVisibility(), 0.0001);
        assertEquals(1.0f, first.getPresence(), 0.0001);

        detection.close();
        serverThread.join();
    }
}