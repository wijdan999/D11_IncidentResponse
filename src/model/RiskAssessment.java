package model;

import exception.InvalidIncidentException;

public class RiskAssessment {
    public static final int SAFE_THRESHOLD = 4;   // skor <= 4 dianggap aman

    private final ThreatCategory category;
    private final int impact;
    private final int likelihood;
    private final int initialScore;
    private int currentScore;

    public RiskAssessment(ThreatCategory category, int impact, int likelihood)
            throws InvalidIncidentException {
        if (category == null) throw new InvalidIncidentException("Kategori ancaman wajib dipilih");
        if (impact < 1 || impact > 5)         throw new InvalidIncidentException("Impact harus 1-5");
        if (likelihood < 1 || likelihood > 5) throw new InvalidIncidentException("Likelihood harus 1-5");
        this.category = category;
        this.impact = impact;
        this.likelihood = likelihood;
        this.initialScore = Math.min(25, impact * likelihood + category.getBaseWeight());
        this.currentScore = initialScore;
    }

    public void reduceBy(int amount) { currentScore = Math.max(0, currentScore - amount); }
    public boolean isSafe()          { return currentScore <= SAFE_THRESHOLD; }
    public Severity getSeverity()    { return Severity.fromScore(currentScore); }

    public int getInitialScore() { return initialScore; }
    public int getCurrentScore() { return currentScore; }
    public int getImpact()       { return impact; }
    public int getLikelihood()   { return likelihood; }
    public ThreatCategory getCategory() { return category; }
}