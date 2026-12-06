package model;

public enum RiskLevel {
    LOW, MEDIUM, HIGH, CRITICAL;

    public static RiskLevel fromScore(int score) {
        if (score <= 5) return LOW;
        if (score <= 11) return MEDIUM;
        if (score <= 19) return HIGH;
        return CRITICAL;
    }
}