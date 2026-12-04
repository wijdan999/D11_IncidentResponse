package model;

import exception.InvalidIncidentException;

/** Membatasi penyebaran ancaman. Efek kecil tapi selalu ada. */
public class ContainmentAction extends ResponseAction {
    public ContainmentAction(String description) throws InvalidIncidentException { super(description); }

    @Override protected int calculateEffectiveness(RiskAssessment risk) {
        return Math.max(2, risk.getCurrentScore() / 4);
    }
    @Override public String getType() { return "Containment"; }
}