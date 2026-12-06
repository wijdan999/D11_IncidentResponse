package model;

import exception.BusinessRuleException;
import java.time.LocalDateTime;

public abstract class ResponseAction {
    protected final String actionId;
    protected final String description;
    protected LocalDateTime executedAt;
    protected final SecurityAnalyst executedBy;
    protected int reductionPoints;

    protected ResponseAction(String actionId, String description, SecurityAnalyst executedBy)
            throws BusinessRuleException {
        if (actionId == null || actionId.isBlank()) throw new BusinessRuleException("VALIDASI", "ID tindakan wajib diisi");
        if (description == null || description.isBlank()) throw new BusinessRuleException("VALIDASI", "Deskripsi tindakan wajib diisi");
        if (executedBy == null) throw new BusinessRuleException("VALIDASI", "Pelaksana tindakan wajib ada");
        this.actionId = actionId.trim();
        this.description = description.trim();
        this.executedBy = executedBy;
    }

    // Memulihkan tindakan yang sudah dijalankan dari penyimpanan (hasil dan waktunya diisi apa adanya)
    public static ResponseAction restore(ActionType type, String actionId, String description, SecurityAnalyst executedBy,
                                         String detail, int reductionPoints, LocalDateTime executedAt) throws BusinessRuleException {
        if (type == null || executedAt == null) throw new BusinessRuleException("VALIDASI", "Data tindakan tersimpan tidak lengkap");
        ResponseAction action;
        switch (type) {
            case CONTAINMENT: action = new ContainmentAction(actionId, description, executedBy, detail); break;
            case ERADICATION: action = new EradicationAction(actionId, description, executedBy, detail); break;
            case RECOVERY: action = new RecoveryAction(actionId, description, executedBy, detail); break;
            default: throw new BusinessRuleException("VALIDASI", "Jenis tindakan tidak dikenal: " + type);
        }
        action.reductionPoints = Math.max(0, reductionPoints);
        action.executedAt = executedAt;
        return action;
    }

    public abstract ActionType getActionType();

    public abstract int calculateEffectiveness(IncidentReport incident);

    public abstract String getDetail();

    // BR-06: hitung efektivitas, simpan hasilnya, lalu turunkan skor risiko.
    // Sengaja package-private: hanya IncidentReport.performAction() yang boleh memanggilnya,
    // sehingga tindakan tidak bisa dijalankan di luar aturan status dan pelaksana.
    int execute(IncidentReport incident) throws BusinessRuleException {
        if (executedAt != null) throw new BusinessRuleException("VALIDASI", "Tindakan " + actionId + " sudah pernah dijalankan");
        int points = calculateEffectiveness(incident);
        this.reductionPoints = points;
        this.executedAt = LocalDateTime.now();
        incident.getRiskAssessment().applyReduction(points);
        return points;
    }

    protected double specializationBonus(IncidentReport incident) {
        return executedBy.getSpecialization().equals(incident.getCategory()) ? 0.10 : 0.0;
    }

    public String getActionId() { return actionId; }
    public String getDescription() { return description; }
    public LocalDateTime getExecutedAt() { return executedAt; }
    public SecurityAnalyst getExecutedBy() { return executedBy; }
    public int getReductionPoints() { return reductionPoints; }
}