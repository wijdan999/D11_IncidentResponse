package model;

import exception.BusinessRuleException;

public class RiskAssessment {
    public static final int SAFE_THRESHOLD = 5;

    private final int impact;
    private final int likelihood;
    private int initialScore;
    private int currentScore;
    private RiskLevel level;

    public RiskAssessment(int impact, int likelihood, double baseWeight) throws BusinessRuleException {
        validateRange(impact);
        validateRange(likelihood);
        this.impact = impact;
        this.likelihood = likelihood;
        calculateScore(baseWeight);
    }

    private RiskAssessment(int impact, int likelihood, int initialScore, int currentScore) throws BusinessRuleException {
        validateRange(impact);
        validateRange(likelihood);
        if (initialScore < 1 || initialScore > 25 || currentScore < 0 || currentScore > initialScore) {
            throw new BusinessRuleException("VALIDASI", "Skor risiko tersimpan tidak valid (awal " + initialScore + ", saat ini " + currentScore + ")");
        }
        this.impact = impact;
        this.likelihood = likelihood;
        this.initialScore = initialScore;
        this.currentScore = currentScore;
        updateLevel();
    }

    // Memulihkan penilaian dari penyimpanan; skor awal disimpan apa adanya karena bobot kategori bisa berubah setelahnya
    public static RiskAssessment restore(int impact, int likelihood, int initialScore, int currentScore) throws BusinessRuleException {
        return new RiskAssessment(impact, likelihood, initialScore, currentScore);
    }

    // BR-01: skor = impact x likelihood x bobot kategori, dibatasi 1 sampai 25
    private int calculateScore(double baseWeight) {
        int score = (int) Math.round(impact * likelihood * baseWeight);
        initialScore = Math.max(1, Math.min(25, score));
        currentScore = initialScore;
        updateLevel();
        return initialScore;
    }

    public void applyReduction(int points) {
        currentScore = Math.max(0, currentScore - Math.max(0, points));
        updateLevel();
    }

    public boolean isSafe() { return currentScore <= SAFE_THRESHOLD; }

    private void validateRange(int value) throws BusinessRuleException {
        if (value < 1 || value > 5) throw new BusinessRuleException("BR-01", "Impact dan likelihood harus bernilai 1 sampai 5");
    }

    private void updateLevel() { level = RiskLevel.fromScore(currentScore); }

    public int getImpact() { return impact; }
    public int getLikelihood() { return likelihood; }
    public int getInitialScore() { return initialScore; }
    public int getCurrentScore() { return currentScore; }
    public RiskLevel getLevel() { return level; }
}