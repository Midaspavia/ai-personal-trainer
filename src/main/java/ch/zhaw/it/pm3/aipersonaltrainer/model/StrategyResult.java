package ch.zhaw.it.pm3.aipersonaltrainer.model;

/**
 * StrategyResult speichert das Ergebnis einer einzelnen Strategieauswertung
 * für eine Übung. Es enthält Informationen darüber, ob die Strategie bestanden wurde,
 * den Score, eine Nachricht mit Details sowie optional die Anzahl der Wiederholungen.
 * Dieses Objekt wird von allen Strategien zurückgegeben.
 * Einige Strategien evaluieren nur die Form (passed/score/message),
 * während andere zusätzlich Wiederholungen zählen (repCount).
 */
public class StrategyResult {

    /**
     * Gibt an, ob die Strategie bestanden wurde
     * ODER ob eine Wiederholung abgeschlossen wurde
     * (je nach Strategie).
     * Für Form-Strategien: "passed" bedeutet korrekt ausgeführt.
     * Für rep-basierten Strategien: "passed = true" bedeutet "repCompleted = true".
     */
    private boolean passed;

    /**
     * Bewertung der Strategie (0.0 bis 1.0).
     */
    private double score;

    /**
     * Nachricht mit Details zum Ergebnis.
     */
    private String message;

    /**
     * Anzahl der Wiederholungen (wenn die Strategie Wiederholungen zählt).
     * Ist 0, wenn die Strategie nicht auf Wiederholungen basiert.
     */
    private int repCount;

    /**
     * Vollständiger Konstruktor für Strategien,
     * die Wiederholungen zählen.
     *
     * @param passed true, wenn die Strategie bestanden wurde bzw. eine Wiederholung abgeschlossen wurde
     * @param score Score der Strategie
     * @param message Nachricht mit Details
     * @param repCount aktuelle Anzahl Wiederholungen
     */
    public StrategyResult(boolean passed, double score, String message, int repCount) {
        this.passed = passed;
        this.score = score;
        this.message = message;
        this.repCount = repCount;
    }

    /**
     * Kompatibilitäts-Konstruktor für Strategien,
     * die keine Wiederholungen zählen.
     * Dieser Konstruktor existierte in der alten Version und
     * wird weiterhin von vielen Strategien benötigt.
     *
     * @param passed true, wenn die Strategie bestanden wurde
     * @param score Score der Strategie
     * @param message Nachricht mit Details
     */
    public StrategyResult(boolean passed, double score, String message) {
        this.passed = passed;
        this.score = score;
        this.message = message;
        this.repCount = 0; // Standardwert für Strategien ohne Rep-Tracking
    }

    /**
     * Gibt zurück, ob die Strategie bestanden wurde
     * ODER ob eine Wiederholung abgeschlossen wurde.
     *
     * @return true, wenn die Strategie passed ist oder eine Wiederholung beendet wurde
     */
    public boolean isPassed() {
        return passed;
    }

    /**
     * Setzt das "passed"-Flag.
     *
     * @param passed true, wenn bestanden
     */
    public void setPassed(boolean passed) {
        this.passed = passed;
    }

    /**
     * Gibt die Bewertung der Strategie zurück.
     *
     * @return Score (0.0 bis 1.0)
     */
    public double getScore() {
        return score;
    }

    /**
     * Setzt die Bewertung der Strategie.
     *
     * @param score Score
     */
    public void setScore(double score) {
        this.score = score;
    }

    /**
     * Gibt die detaillierte Nachricht zurück.
     *
     * @return Nachricht
     */
    public String getMessage() {
        return message;
    }

    /**
     * Setzt die Nachricht.
     *
     * @param message Nachricht
     */
    public void setMessage(String message) {
        this.message = message;
    }

    /**
     * Gibt an, ob eine Wiederholung abgeschlossen wurde.
     * Für reine Form-Strategien: Immer false.
     * Für rep-basierte Strategien: true, wenn eine Wiederholung abgeschlossen wurde.
     *
     * @return true, wenn eine Wiederholung abgeschlossen wurde
     */
    public boolean isRepCompleted() {
        return repCount > 0;
    }

    /**
     * Gibt die Anzahl der Wiederholungen zurück.
     *
     * @return Wiederholungen (oder 0, falls nicht relevant)
     */
    public int getRepCount() {
        return repCount;
    }
}
