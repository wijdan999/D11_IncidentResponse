package model;

import exception.BusinessRuleException;

public class RecoveryAction extends ResponseAction {
    private static final double BASE_PERCENTAGE = 0.30;
    private final String restoreSource;

    public RecoveryAction(String actionId, String description, SecurityAnalyst executedBy, String restoreSource)
            throws BusinessRuleException {
        super(actionId, description, executedBy);
        this.restoreSource = restoreSource == null ? "" : restoreSource.trim();
    }

    @Override
    public ActionType getActionType() { return ActionType.RECOVERY; }

    @Override
    public int calculateEffectiveness(IncidentReport incident) {
        double percentage = BASE_PERCENTAGE + specializationBonus(incident);
        return (int) Math.round(incident.getRiskAssessment().getInitialScore() * percentage);
    }

    @Override
    public String getDetail() { return restoreSource; }
}