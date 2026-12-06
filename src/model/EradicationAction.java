package model;

import exception.BusinessRuleException;

public class EradicationAction extends ResponseAction {
    private static final double BASE_PERCENTAGE = 0.40;
    private final String removedArtifact;

    public EradicationAction(String actionId, String description, SecurityAnalyst executedBy, String removedArtifact)
            throws BusinessRuleException {
        super(actionId, description, executedBy);
        this.removedArtifact = removedArtifact == null ? "" : removedArtifact.trim();
    }

    @Override
    public ActionType getActionType() { return ActionType.ERADICATION; }

    @Override
    public int calculateEffectiveness(IncidentReport incident) {
        double percentage = BASE_PERCENTAGE + specializationBonus(incident);
        return (int) Math.round(incident.getRiskAssessment().getInitialScore() * percentage);
    }

    @Override
    public String getDetail() { return removedArtifact; }
}