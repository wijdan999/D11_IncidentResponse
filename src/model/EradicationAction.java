package model;

import exception.InvalidIncidentException;

/** Menghilangkan akar penyebab ancaman. Efek paling besar. */
public class EradicationAction extends ResponseAction {
    public EradicationAction(String description) throws InvalidIncidentException { super(description); }

    @Override protected int calculateEffectiveness(RiskAssessment risk) {
        return Math.max(3, risk.getCurrentScore() / 2);
    }
    @Override public String getType() { return "Eradication"; }
}