package ch.zhaw.it.pm3.aipersonaltrainer.model;

import ch.zhaw.it.pm3.aipersonaltrainer.utils.PoseLandmark;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents a single pose frame containing all detected landmarks
 * at a given timestamp.
 *
 * <p>This version caches landmarks internally in a {@link HashMap}
 * for constant-time (O(1)) lookups by ID or {@link PoseLandmark},
 * improving performance for real-time processing.</p>
 */
public class PoseFrame {

    private List<Landmark> landmarks;
    private long timestamp;

    /** Fast lookup map built from {@link #landmarks}. */
    private final Map<Integer, Landmark> landmarkMap = new HashMap<>();

    /**
     * Creates a new pose frame.
     *
     * @param landmarks list of landmarks (may be {@code null} or empty)
     * @param timestamp timestamp in milliseconds
     */
    public PoseFrame(List<Landmark> landmarks, long timestamp) {
        setLandmarks(landmarks);
        this.timestamp = timestamp;
    }

    /**
     * Returns the list of all landmarks in this frame.
     *
     * @return list of landmarks, may be {@code null}
     */
    public List<Landmark> getLandmarks() {
        return landmarks;
    }

    /**
     * Sets the list of landmarks for this frame and rebuilds the internal
     * lookup map for O(1) access.
     *
     * @param landmarks list of landmarks to store
     */
    public void setLandmarks(List<Landmark> landmarks) {
        this.landmarks = landmarks;
        rebuildLandmarkMap();
    }

    /**
     * Rebuilds the internal {@link #landmarkMap} from the current landmarks list.
     * Called automatically by {@link #setLandmarks(List)}.
     */
    private void rebuildLandmarkMap() {
        landmarkMap.clear();
        if (landmarks != null) {
            for (Landmark l : landmarks) {
                landmarkMap.put(l.getId(), l);
            }
        }
    }

    /**
     * Returns the timestamp associated with this frame.
     *
     * @return timestamp in milliseconds
     */
    public long getTimestamp() {
        return timestamp;
    }

    /**
     * Sets the timestamp associated with this frame.
     *
     * @param timestamp timestamp in milliseconds
     */
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    /**
     * Checks whether the frame contains no landmarks.
     *
     * @return {@code true} if there are no landmarks, otherwise {@code false}
     */
    public boolean isEmpty() {
        return landmarks == null || landmarks.isEmpty();
    }

    @Override
    public String toString() {
        int count = (landmarks == null) ? 0 : landmarks.size();
        return String.format("PoseFrame{timestamp=%d, landmarks=%d}", timestamp, count);
    }

    /**
     * Returns the landmark with the given numeric id, or {@code null}
     * if no such landmark exists. Uses O(1) map lookup.
     *
     * @param id landmark id (0–32, as stored in {@link Landmark#getId()})
     * @return matching landmark or {@code null}
     */
    public Landmark getLandmarkById(int id) {
        return landmarkMap.get(id);
    }

    /**
     * Returns the first landmark for the given logical landmark enum, or
     * {@code null} if not found.
     *
     * @param landmark pose landmark enum (must not be {@code null})
     * @return matching landmark or {@code null}
     * @throws IllegalArgumentException if {@code landmark} is {@code null}
     */
    public Landmark getLandmark(PoseLandmark landmark) {
        if (landmark == null) {
            throw new IllegalArgumentException("landmark must not be null");
        }
        return landmarkMap.get(landmark.getId());
    }

    /**
     * Returns a landmark by id if its visibility and presence are at least
     * the given thresholds. Otherwise returns {@code null}.
     *
     * @param id            landmark id
     * @param visMin        minimum required visibility (0–1)
     * @param presMin       minimum required presence   (0–1)
     * @return reliable landmark or {@code null}
     */
    public Landmark getReliableLandmarkById(int id, float visMin, float presMin) {
        Landmark l = landmarkMap.get(id);
        if (l == null) return null;
        if (l.getVisibility() < visMin) return null;
        if (l.getPresence() < presMin) return null;
        return l;
    }

    /**
     * Returns a landmark for the given enum if it passes visibility and
     * presence thresholds. Otherwise returns {@code null}.
     *
     * @param landmark      pose landmark enum
     * @param visMin        minimum required visibility (0–1)
     * @param presMin       minimum required presence   (0–1)
     * @return reliable landmark or {@code null}
     * @throws IllegalArgumentException if {@code landmark} is {@code null}
     */
    public Landmark getReliableLandmark(PoseLandmark landmark, float visMin, float presMin) {
        if (landmark == null) {
            throw new IllegalArgumentException("landmark must not be null");
        }
        return getReliableLandmarkById(landmark.getId(), visMin, presMin);
    }
}