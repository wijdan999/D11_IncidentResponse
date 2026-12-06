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
    private final LocalDateTime reportedAt;
    private IncidentStatus status = IncidentStatus.REPORTED;
    private final ThreatCategory category;
    private final RiskAssessment riskAssessment;
    private SecurityAnalyst assignedAnalyst;
    private final List<ResponseAction> actions = new ArrayList<>();
    private final List<ResolutionHistory> histories = new ArrayList<>();

    public IncidentReport(String incidentId, String title, String description, String reporter,
                          ThreatCategory category, int impact, int likelihood) throws BusinessRuleException {
        if (incidentId == null || incidentId.isBlank()) throw new BusinessRuleException("VALIDASI", "ID insiden wajib diisi");
        if (title == null || title.isBlank()) throw new BusinessRuleException("VALIDASI", "Judul insiden wajib diisi");
        if (description == null || description.isBlank()) throw new BusinessRuleException("VALIDASI", "Deskripsi insiden wajib diisi");
        if (reporter == null || reporter.isBlank()) throw new BusinessRuleException("VALIDASI", "Nama pelapor wajib diisi");
        if (category == null) throw new BusinessRuleException("VALIDASI", "Kategori ancaman wajib dipilih");
        this.incidentId = incidentId.trim();
        this.title = title.trim();
        this.description = description.trim();
        this.category = category;
        this.reportedAt = LocalDateTime.now();
        // Komposisi: RiskAssessment dibuat dan dimiliki penuh oleh IncidentReport, bobot diambil dari kategori (BR-01)
        this.riskAssessment = new RiskAssessment(impact, likelihood, category.getBaseWeight());
        record(HistoryEventType.INCIDENT_REPORTED, reporter.trim(), "Insiden dilaporkan");
    }

    private IncidentReport(String incidentId, String title, String description, ThreatCategory category, RiskAssessment riskAssessment,
                           LocalDateTime reportedAt, IncidentStatus status, SecurityAnalyst assignedAnalyst,
                           List<ResponseAction> actions, List<ResolutionHistory> histories) {
        this.incidentId = incidentId.trim();
        this.title = title.trim();
        this.description = description.trim();
        this.category = category;
        this.riskAssessment = riskAssessment;
        this.reportedAt = reportedAt;
        this.status = status;
        this.assignedAnalyst = assignedAnalyst;
        this.actions.addAll(actions);
        this.histories.addAll(histories);
    }

    // Memulihkan insiden dari penyimpanan tanpa membuat catatan riwayat baru.
    // Beban analis dihitung ulang dari insiden aktif, jadi tidak perlu disimpan terpisah.
    public static IncidentReport restore(String incidentId, String title, String description, ThreatCategory category,
                                         RiskAssessment riskAssessment, LocalDateTime reportedAt, IncidentStatus status,
                                         SecurityAnalyst assignedAnalyst, List<ResponseAction> actions,
                                         List<ResolutionHistory> histories) throws BusinessRuleException {
        if (incidentId == null || incidentId.isBlank() || title == null || title.isBlank() || description == null || description.isBlank()
                || category == null || riskAssessment == null || reportedAt == null || status == null) {
            throw new BusinessRuleException("VALIDASI", "Data insiden tersimpan tidak lengkap");
        }
        boolean active = status == IncidentStatus.ASSIGNED || status == IncidentStatus.IN_PROGRESS;
        if (active && assignedAnalyst == null) {
            throw new BusinessRuleException("VALIDASI", "Insiden " + incidentId + " berstatus " + status + " tetapi tidak punya analis");
        }
        IncidentReport report = new IncidentReport(incidentId, title, description, category, riskAssessment, reportedAt, status,
                assignedAnalyst, actions, histories);
        if (active) assignedAnalyst.takeIncident();
        return report;
    }

    // BR-04: status hanya maju satu langkah, CLOSED butuh minimal satu tindakan
    // BR-06: RESOLVED hanya boleh jika skor risiko sudah aman; saat RESOLVED beban analis dilepas otomatis
    public void changeStatus(IncidentStatus newStatus, String actor) throws BusinessRuleException {
        if (!status.canTransitionTo(newStatus)) {
            throw new BusinessRuleException("BR-04", "Status tidak boleh berubah dari " + status + " ke " + newStatus);
        }
        if (newStatus == IncidentStatus.CLOSED && !canBeClosed()) {
            throw new BusinessRuleException("BR-04", "Insiden tidak dapat ditutup karena belum ada tindakan penanganan yang dijalankan.");
        }
        if (newStatus == IncidentStatus.RESOLVED && !riskAssessment.isSafe()) {
            throw new BusinessRuleException("BR-06", "Skor risiko masih " + riskAssessment.getCurrentScore()
                    + ", belum mencapai ambang aman (" + RiskAssessment.SAFE_THRESHOLD + ")");
        }
        IncidentStatus old = status;
        status = newStatus;
        record(HistoryEventType.STATUS_CHANGED, actor, old + " -> " + newStatus);
        if (newStatus == IncidentStatus.RESOLVED && assignedAnalyst != null) {
            assignedAnalyst.releaseIncident();
        }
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
        analyst.checkEligibility(this);
    }

    // Satu pintu untuk menjalankan tindakan penanganan (KF-06, BR-05, BR-06):
    // cek status dan pelaksana, jalankan (polimorfik), catat riwayat, lalu RESOLVED otomatis jika sudah aman.
    public int performAction(ResponseAction action) throws BusinessRuleException {
        if (action == null) throw new BusinessRuleException("VALIDASI", "Tindakan wajib ada");
        if (status != IncidentStatus.IN_PROGRESS) {
            throw new BusinessRuleException("BR-04", "Tindakan hanya bisa dijalankan pada insiden IN_PROGRESS (status saat ini " + status + ")");
        }
        if (action.getExecutedBy() != assignedAnalyst) {
            throw new BusinessRuleException("VALIDASI", "Tindakan hanya boleh dijalankan oleh analis yang ditugaskan");
        }
        int points = action.execute(this);
        actions.add(action);
        record(HistoryEventType.ACTION_EXECUTED, action.getExecutedBy().getName(),
                action.getActionType() + ": " + action.getDescription() + " (turun " + points + " poin)");
        if (riskAssessment.isSafe()) {
            changeStatus(IncidentStatus.RESOLVED, action.getExecutedBy().getName());
        }
        return points;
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