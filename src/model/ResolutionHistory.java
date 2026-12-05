package model;

import java.time.LocalDateTime;

/** Catatan penyelesaian sebuah insiden. Dibuat otomatis oleh IncidentReport saat resolve. */
public class ResolutionHistory {
    private final String incidentId;
    private final String summary;
    private final int initialScore;
    private final int finalScore;
    private final int actionCount;
    private final LocalDateTime resolvedAt = LocalDateTime.now();

    public ResolutionHistory(String incidentId, String summary, int initialScore, int finalScore, int actionCount) {
        this.incidentId = incidentId;
        this.summary = summary;
        this.initialScore = initialScore;
        this.finalScore = finalScore;
        this.actionCount = actionCount;
    }

    public String getIncidentId() { return incidentId; }
    public String getSummary() { return summary; }
    public int getInitialScore() { return initialScore; }
    public int getFinalScore() { return finalScore; }
    public int getActionCount() { return actionCount; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }

    @Override public String toString() {
        return incidentId + ": skor " + initialScore + " -> " + finalScore
                + " lewat " + actionCount + " tindakan. " + summary;
    }
}