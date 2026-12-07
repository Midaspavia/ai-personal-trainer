import socket
import json
import cv2
import mediapipe as mp
import time


class PoseDetectionServer:
    def __init__(self, host='127.0.0.1', port=65432,
                 debug=False, debug_frames=10, debug_duration=5.0):
        """
        :param debug: enable debug output
        :param debug_frames: number of frames to print during debug
        :param debug_duration: total duration in seconds for debug logging
        """
        self.host = host
        self.port = port
        self.debug = debug
        self.debug_frames = debug_frames
        self.debug_duration = debug_duration
        self._debug_last_time = 0
        self._debug_interval = self.debug_duration / max(1, self.debug_frames)

        self.sock = None
        self.conn = None
        self.addr = None
        self.running = False

        self.mp_pose = mp.solutions.pose
        self.pose = self.mp_pose.Pose(
            static_image_mode=False,
            model_complexity=1,
            smooth_landmarks=True,
            enable_segmentation=False,
            min_detection_confidence=0.5,
            min_tracking_confidence=0.5
        )

    def start(self):
        self.sock = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
        self.sock.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        self.sock.bind((self.host, self.port))
        self.sock.listen(1)
        print(f"[PoseDetectionServer] Waiting for connection on {self.host}:{self.port} ...")

        try:
            self.conn, self.addr = self.sock.accept()
            print(f"[PoseDetectionServer] Connected by {self.addr}")
            self.running = True

            cap = cv2.VideoCapture(0)
            if not cap.isOpened():
                print("[ERROR] Could not access webcam.")
                return

            while self.running:
                success, frame = cap.read()
                if not success:
                    continue

                frame_rgb = cv2.cvtColor(frame, cv2.COLOR_BGR2RGB)
                results = self.pose.process(frame_rgb)

                if results.pose_landmarks:
                    pose_frame = self._create_poseframe(results)
                    self._send_poseframe(pose_frame)
                    self._debug_log(pose_frame)

                cv2.imshow('Pose Detection - Press Q to quit', frame)
                if cv2.waitKey(1) & 0xFF == ord('q'):
                    print("[PoseDetectionServer] Quitting by user request.")
                    break

        except KeyboardInterrupt:
            print("\n[PoseDetectionServer] Interrupted by user.")
        finally:
            if self.conn:
                self.conn.close()
            if self.sock:
                self.sock.close()
            cv2.destroyAllWindows()
            print("[PoseDetectionServer] Closed connections.")

    def _create_poseframe(self, results):
        landmarks = []
        for idx, lm in enumerate(results.pose_landmarks.landmark):
            landmarks.append({
                "id": idx,
                "x": lm.x,
                "y": lm.y,
                "z": lm.z,
                "visibility": lm.visibility,
                "presence": getattr(lm, "presence", 1.0)
            })
        return {"landmarks": landmarks, "timestamp_ms": int(time.time() * 1000)}

    def _send_poseframe(self, pose_frame):
        json_data = json.dumps(pose_frame) + "\n"
        try:
            self.conn.sendall(json_data.encode("utf-8"))
        except (BrokenPipeError, ConnectionResetError):
            print("[PoseDetectionServer] Connection lost.")
            self.running = False

    def _debug_log(self, pose_frame):
        """Print a landmark frame every X seconds if debug enabled."""
        if not self.debug:
            return
        now = time.time()
        if now - self._debug_last_time >= self._debug_interval:
            self._debug_last_time = now
            first = pose_frame["landmarks"][0]
            print(f"[DEBUG] Frame @ {pose_frame['timestamp_ms']} | First landmark → "
                  f"id={first['id']}, x={first['x']:.3f}, y={first['y']:.3f}, z={first['z']:.3f}")


if __name__ == "__main__":
    server = PoseDetectionServer(debug=True, debug_frames=10, debug_duration=5.0)
    server.start()