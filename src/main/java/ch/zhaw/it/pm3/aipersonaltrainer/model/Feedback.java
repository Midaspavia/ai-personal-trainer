package ch.zhaw.it.pm3.aipersonaltrainer.model;

import java.util.Map;

import ch.zhaw.it.pm3.aipersonaltrainer.strategy.Strategy;

/**
 * Die Feedback-Klasse speichert die Ergebnisse der ausgeführten Strategien,
 * eine Zusammenfassungsnachricht und einen Score für eine Übung.
 * Sie kann verwendet werden, um die Resultate nach einer Übung weiterzugeben.
 */
public class Feedback {
    /**
     * Map mit den ausgeführten Strategien und deren jeweiligen Resultaten.
     */
    private Map<Strategy, StrategyResult> strategyResult;
    /**
     * Zusammenfassende Nachricht zur Übung.
     */
    private String summaryMessage;
    /**
     * Gesamtbewertung der Übung.
     */
    private double score;

    /**
     * Erstellt ein neues Feedback-Objekt.
     * @param strategyResult Map mit Strategien und deren Resultaten
     * @param summaryMessage Zusammenfassende Nachricht
     * @param score Gesamtbewertung
     */
    public Feedback(Map<Strategy, StrategyResult> strategyResult, String summaryMessage, double score) {
        this.strategyResult = strategyResult;
        this.summaryMessage = summaryMessage;
        this.score = score;
    }

    public Feedback(String summaryMessage, double score) {
        this.summaryMessage = summaryMessage;
        this.score = score;
        this.strategyResult = null; // not used in the new system
    }


    /**
     * Gibt die Zusammenfassungsnachricht zurück.
     * @return Zusammenfassungsnachricht
     */
    public String getSummaryMessage() {
        return summaryMessage;
    }

    /**
     * Setzt die Zusammenfassungsnachricht.
     * @param summaryMessage Zusammenfassungsnachricht
     */
    public void setSummaryMessage(String summaryMessage) {
        this.summaryMessage = summaryMessage;
    }

    /**
     * Gibt die Map der Strategien und deren Resultaten zurück.
     * @return Map mit Strategien und Resultaten
     */
    public Map<Strategy, StrategyResult> getStrategyResult() {
        return strategyResult;
    }

    /**
     * Setzt die Map der Strategien und deren Resultaten.
     * @param strategyResult Map mit Strategien und Resultaten
     */
    public void setStrategyResult(Map<Strategy, StrategyResult> strategyResult) {
        this.strategyResult = strategyResult;
    }

    /**
     * Gibt die Gesamtbewertung zurück.
     * @return Score
     */
    public double getScore() {
        return score;
    }

    /**
     * Setzt die Gesamtbewertung.
     * @param score Score
     */
    public void setScore(double score) {
        this.score = score;
    }
}
