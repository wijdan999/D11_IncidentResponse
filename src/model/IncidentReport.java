package model;

import exception.BusinessRuleException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class IncidentReport implements Comparable<IncidentReport> {
    private final String incidentId;
    private final String title;
    private final String description;
    private final LocalDateTime reportedAt = LocalDateTime.now();
    private IncidentStatus status = IncidentStatus.REPORTED;
    private final ThreatCategory category;
    private final RiskAssessment riskAssessment;
    private SecurityAnalyst assignedAnalyst;
    private final List<ResponseAction> actions = new ArrayList<>();
    private final List<ResolutionHistory> histories = new ArrayList<>();

    public IncidentReport(String incidentId, String title, String description, String reporter,
                          ThreatCategory category, RiskAssessment riskAssessment) throws BusinessRuleException {
        if (incidentId == null || incidentId.isBlank()) throw new BusinessRuleException("VALIDASI", "ID insiden wajib diisi");
        if (title == null || title.isBlank()) throw new BusinessRuleException("VALIDASI", "Judul insiden wajib diisi");
        if (reporter == null || reporter.isBlank()) throw new BusinessRuleException("VALIDASI", "Nama pelapor wajib diisi");
        if (category == null || riskAssessment == null) throw new BusinessRuleException("VALIDASI", "Kategori dan penilaian risiko wajib ada");
        this.incidentId = incidentId.trim();
        this.title = title.trim();
        this.description = description == null ? "" : description.trim();
        this.category = category;
        this.riskAssessment = riskAssessment;
        record(HistoryEventType.INCIDENT_REPORTED, reporter.trim(), "Insiden dilaporkan");
    }

    // BR-04: status hanya boleh maju satu langkah, dan CLOSED butuh minimal satu tindakan
    public void changeStatus(IncidentStatus newStatus, String actor) throws BusinessRuleException {
        if (!status.canTransitionTo(newStatus)) {
            throw new BusinessRuleException("BR-04", "Status tidak boleh berubah dari " + status + " ke " + newStatus);
        }
        if (newStatus == IncidentStatus.CLOSED && !canBeClosed()) {
            throw new BusinessRuleException("BR-04", "Insiden belum punya tindakan penanganan, belum bisa ditutup");
        }
        IncidentStatus old = status;
        status = newStatus;
        record(HistoryEventType.STATUS_CHANGED, actor, old + " -> " + newStatus);
    }

    public void assignAnalyst(SecurityAnalyst analyst, String actor) throws BusinessRuleException {
        if (!status.canTransitionTo(IncidentStatus.ASSIGNED)) {
            throw new BusinessRuleException("BR-04", "Penugasan hanya bisa dilakukan pada insiden TRIAGED");
        }
        checkEligible(analyst);
        analyst.takeIncident();
        assignedAnalyst = analyst;
        record(HistoryEventType.ANALYST_ASSIGNED, actor, "Ditugaskan ke " + analyst.getName());
        changeStatus(IncidentStatus.ASSIGNED, actor);
    }

    public void reassignAnalyst(SecurityAnalyst newAnalyst, String actor) throws BusinessRuleException {
        if (status != IncidentStatus.ASSIGNED && status != IncidentStatus.IN_PROGRESS) {
            throw new BusinessRuleException("BR-04", "Pengalihan hanya untuk insiden ASSIGNED atau IN_PROGRESS");
        }
        if (newAnalyst == assignedAnalyst) {
            throw new BusinessRuleException("VALIDASI", "Analis tujuan sama dengan analis saat ini");
        }
        checkEligible(newAnalyst);
        SecurityAnalyst old = assignedAnalyst;
        newAnalyst.takeIncident();
        old.releaseIncident();
        assignedAnalyst = newAnalyst;
        record(HistoryEventType.ANALYST_ASSIGNED, actor, "Dialihkan dari " + old.getName() + " ke " + newAnalyst.getName());
    }

    private void checkEligible(SecurityAnalyst analyst) throws BusinessRuleException {
        if (analyst == null) throw new BusinessRuleException("VALIDASI", "Analis wajib dipilih");
        if (!analyst.hasCapacity()) {
            throw new BusinessRuleException("BR-03", analyst.getName() + " sudah penuh (" + SecurityAnalyst.MAX_ACTIVE_INCIDENTS + " insiden aktif)");
        }
        if (!analyst.isQualifiedFor(this)) {
            throw new BusinessRuleException("BR-02", analyst.getName() + " tidak memenuhi syarat untuk insiden "
                    + riskAssessment.getLevel() + " kategori " + category);
        }
    }

    public void addAction(ResponseAction action) {
        actions.add(action);
        record(HistoryEventType.ACTION_EXECUTED, action.getExecutedBy().getName(),
                action.getActionType() + ": " + action.getDescription() + " (turun " + action.getReductionPoints() + " poin)");
    }

    public void addHistory(ResolutionHistory entry) { histories.add(entry); }

    private void record(HistoryEventType type, String actor, String note) {
        addHistory(new ResolutionHistory(ResolutionHistory.nextId(), incidentId, actor, type, note, riskAssessment.getCurrentScore()));
    }

    public boolean hasExecutedAction() { return !actions.isEmpty(); }

    public boolean canBeClosed() { return hasExecutedAction(); }

    // KF-04: tingkat risiko tertinggi lebih dulu, kalau sama yang lebih awal dilaporkan
    @Override
    public int compareTo(IncidentReport other) {
        int byLevel = other.riskAssessment.getLevel().compareTo(riskAssessment.getLevel());
        return byLevel != 0 ? byLevel : reportedAt.compareTo(other.reportedAt);
    }

    public String getIncidentId() { return incidentId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public LocalDateTime getReportedAt() { return reportedAt; }
    public IncidentStatus getStatus() { return status; }
    public ThreatCategory getCategory() { return category; }
    public RiskAssessment getRiskAssessment() { return riskAssessment; }
    public SecurityAnalyst getAssignedAnalyst() { return assignedAnalyst; }
    public List<ResponseAction> getActions() { return Collections.unmodifiableList(actions); }
    public List<ResolutionHistory> getHistories() { return Collections.unmodifiableList(histories); }

    @Override
    public String toString() {
        return incidentId + " | " + title + " | " + riskAssessment.getLevel() + " (" + riskAssessment.getCurrentScore() + ") | "
                + status + " | " + (assignedAnalyst == null ? "-" : assignedAnalyst.getName());
    }
}