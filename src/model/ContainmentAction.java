package model;

import exception.BusinessRuleException;

public class ContainmentAction extends ResponseAction {
    private static final double BASE_PERCENTAGE = 0.30;
    private final String isolationTarget;

    public ContainmentAction(String actionId, String description, SecurityAnalyst executedBy, String isolationTarget)
            throws BusinessRuleException {
        super(actionId, description, executedBy);
        this.isolationTarget = isolationTarget == null ? "" : isolationTarget.trim();
    }

    @Override
    public ActionType getActionType() { return ActionType.CONTAINMENT; }

    @Override
    public int calculateEffectiveness(IncidentReport incident) {
        double percentage = BASE_PERCENTAGE + specializationBonus(incident);
        return (int) Math.round(incident.getRiskAssessment().getInitialScore() * percentage);
    }

    @Override
    public String getDetail() { return isolationTarget; }
}