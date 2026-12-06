package model;

import exception.BusinessRuleException;

public class SecurityAnalyst {
    public static final int MAX_ACTIVE_INCIDENTS = 3;

    private final String analystId;
    private final String name;
    private final ThreatCategory specialization;
    private final AnalystLevel level;
    private AnalystStatus status = AnalystStatus.AVAILABLE;
    private int activeIncidentCount = 0;

    public SecurityAnalyst(String analystId, String name, ThreatCategory specialization, AnalystLevel level)
            throws BusinessRuleException {
        if (analystId == null || analystId.isBlank()) throw new BusinessRuleException("VALIDASI", "ID analis wajib diisi");
        if (name == null || name.isBlank()) throw new BusinessRuleException("VALIDASI", "Nama analis wajib diisi");
        if (specialization == null || level == null) throw new BusinessRuleException("VALIDASI", "Spesialisasi dan level wajib diisi");
        this.analystId = analystId.trim();
        this.name = name.trim();
        this.specialization = specialization;
        this.level = level;
    }

    public boolean isAvailable() { return status == AnalystStatus.AVAILABLE; }

    public boolean hasCapacity() { return activeIncidentCount < MAX_ACTIVE_INCIDENTS; }

    // BR-02: insiden CRITICAL hanya untuk spesialis yang sesuai atau level SENIOR
    public boolean isQualifiedFor(IncidentReport incident) {
        if (!isAvailable()) return false;
        if (incident.getRiskAssessment().getLevel() == RiskLevel.CRITICAL) {
            return specialization.equals(incident.getCategory()) || level == AnalystLevel.SENIOR;
        }
        return true;
    }

    // Satu sumber kebenaran BR-03 lalu BR-02; dipakai saat menugaskan dan untuk menampilkan keterangan per analis
    public void checkEligibility(IncidentReport incident) throws BusinessRuleException {
        if (!hasCapacity()) {
            throw new BusinessRuleException("BR-03", "Kapasitas analis penuh (" + activeIncidentCount + "/" + MAX_ACTIVE_INCIDENTS + " insiden aktif)");
        }
        if (!isAvailable()) {
            throw new BusinessRuleException("BR-02", name + " tidak tersedia (status " + status + ")");
        }
        if (!isQualifiedFor(incident)) {
            throw new BusinessRuleException("BR-02", "Bukan spesialis " + incident.getCategory() + " dan belum SENIOR (level " + level + ")");
        }
    }

    // null jika analis memenuhi syarat
    public String getIneligibilityReason(IncidentReport incident) {
        try {
            checkEligibility(incident);
            return null;
        } catch (BusinessRuleException e) {
            return e.getMessage();
        }
    }

    public void takeIncident() throws BusinessRuleException {
        if (!hasCapacity()) throw new BusinessRuleException("BR-03", name + " sudah menangani " + MAX_ACTIVE_INCIDENTS + " insiden aktif");
        activeIncidentCount++;
        refreshStatus();
    }

    public void releaseIncident() {
        if (activeIncidentCount > 0) activeIncidentCount--;
        refreshStatus();
    }

    // OFFLINE hanya diubah lewat setStatus, tidak ikut berubah otomatis
    private void refreshStatus() {
        if (status == AnalystStatus.OFFLINE) return;
        status = hasCapacity() ? AnalystStatus.AVAILABLE : AnalystStatus.BUSY;
    }

    public void setStatus(AnalystStatus status) {
        this.status = status;
        refreshStatus();
    }

    public String getAnalystId() { return analystId; }
    public String getName() { return name; }
    public ThreatCategory getSpecialization() { return specialization; }
    public AnalystLevel getLevel() { return level; }
    public AnalystStatus getStatus() { return status; }
    public int getActiveIncidentCount() { return activeIncidentCount; }

    @Override
    public String toString() {
        return name + " (" + specialization + ", " + level + ", " + status + ", " + activeIncidentCount + "/" + MAX_ACTIVE_INCIDENTS + ")";
    }
}