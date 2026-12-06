package service;

import model.ActionType;
import model.IncidentStatus;
import model.RiskLevel;

// Ringkasan hasil satu tindakan penanganan untuk ditampilkan di panel "Hasil Tindakan Terakhir"
public class ActionResult {
    private final ActionType actionType;
    private final int reductionPoints;
    private final int scoreBefore;
    private final int scoreAfter;
    private final RiskLevel levelBefore;
    private final RiskLevel levelAfter;
    private final IncidentStatus status;

    public ActionResult(ActionType actionType, int reductionPoints, int scoreBefore, int scoreAfter,
                        RiskLevel levelBefore, RiskLevel levelAfter, IncidentStatus status) {
        this.actionType = actionType;
        this.reductionPoints = reductionPoints;
        this.scoreBefore = scoreBefore;
        this.scoreAfter = scoreAfter;
        this.levelBefore = levelBefore;
        this.levelAfter = levelAfter;
        this.status = status;
    }

    public boolean isResolved() { return status == IncidentStatus.RESOLVED; }

    public String getMessage() {
        return isResolved() ? "Insiden berhasil diselesaikan" : "Risiko belum aman. Pilih tindakan lanjutan.";
    }

    public ActionType getActionType() { return actionType; }
    public int getReductionPoints() { return reductionPoints; }
    public int getScoreBefore() { return scoreBefore; }
    public int getScoreAfter() { return scoreAfter; }
    public RiskLevel getLevelBefore() { return levelBefore; }
    public RiskLevel getLevelAfter() { return levelAfter; }
    public IncidentStatus getStatus() { return status; }

    @Override
    public String toString() {
        String level = levelBefore == levelAfter ? levelAfter.toString() : levelBefore + " -> " + levelAfter;
        String type = actionType.name().charAt(0) + actionType.name().substring(1).toLowerCase();
        return "Tindakan: " + type + " | Poin penurunan: " + reductionPoints
                + " | Skor: " + scoreBefore + " -> " + scoreAfter + " | Level: " + level + " | Status: " + status;
    }
}
