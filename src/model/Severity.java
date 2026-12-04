package model;

public enum Severity {
    LOW, MEDIUM, HIGH, CRITICAL;

    public static Severity fromScore(int score) {
        if (score <= 4)  return LOW;
        if (score <= 9)  return MEDIUM;
        if (score <= 16) return HIGH;
        return CRITICAL;
    }
}