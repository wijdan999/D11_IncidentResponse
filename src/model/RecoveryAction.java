package model;

import exception.InvalidIncidentException;

/** Memulihkan sistem ke kondisi normal. Efek sedang. */
public class RecoveryAction extends ResponseAction {
    public RecoveryAction(String description) throws InvalidIncidentException { super(description); }

    @Override protected int calculateEffectiveness(RiskAssessment risk) {
        return Math.max(1, risk.getCurrentScore() / 3);
    }
    @Override public String getType() { return "Recovery"; }
}