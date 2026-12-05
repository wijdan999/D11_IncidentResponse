package model;

import exception.AnalystUnavailableException;
import exception.InvalidIncidentException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class IncidentReport {
    private final String id;
    private final String title;
    private final String description;
    private final String reporter;
    private final LocalDateTime reportedAt = LocalDateTime.now();
    private Status status = Status.REPORTED;
    private SecurityAnalyst assignee;
    private final RiskAssessment risk;
    private final List<ResponseAction> actions = new ArrayList<>();
    private final List<ResolutionHistory> history = new ArrayList<>();

    public IncidentReport(String id, String title, String description, String reporter, RiskAssessment risk)
            throws InvalidIncidentException {
        if (id == null || id.isBlank()) throw new InvalidIncidentException("ID laporan wajib diisi");
        if (title == null || title.isBlank()) throw new InvalidIncidentException("Judul insiden wajib diisi");
        if (reporter == null || reporter.isBlank()) throw new InvalidIncidentException("Nama pelapor wajib diisi");
        if (risk == null) throw new InvalidIncidentException("Penilaian risiko wajib ada");
        this.id = id;
        this.title = title.trim();
        this.description = description == null ? "" : description.trim();
        this.reporter = reporter.trim();
        this.risk = risk;
        log(HistoryType.REPORTED, this.reporter,
                "Insiden dilaporkan, skor risiko " + risk.getInitialScore() + " (" + risk.getSeverity() + ")");
    }

    // semua riwayat lewat sini (BR-05)
    private void log(HistoryType type, String actor, String note) {
        history.add(new ResolutionHistory(type, actor, note));
    }

    private void changeStatus(Status next, String actor) {
        Status old = status;
        status = next;
        log(HistoryType.STATUS_CHANGE, actor, old + " -> " + next);
    }

    private String assigneeName() {
        return assignee == null ? "-" : assignee.getName();
    }

    public void triage(String actor) throws InvalidIncidentException {
        if (status != Status.REPORTED) throw new InvalidIncidentException("Triase hanya untuk insiden REPORTED");
        changeStatus(Status.TRIAGED, actor);
    }

    public void assign(SecurityAnalyst analyst, String actor)
            throws InvalidIncidentException, AnalystUnavailableException {
        if (status != Status.TRIAGED) throw new InvalidIncidentException("Penugasan hanya untuk insiden TRIAGED");
        if (analyst == null) throw new InvalidIncidentException("Analis wajib dipilih");
        analyst.checkCanTake(this);
        analyst.take(this);
        assignee = analyst;
        log(HistoryType.ASSIGNMENT, actor, "Ditugaskan ke " + analyst.getName());
        changeStatus(Status.ASSIGNED, actor);
    }

    public void reassign(SecurityAnalyst newAnalyst, String actor)
            throws InvalidIncidentException, AnalystUnavailableException {
        if (status != Status.ASSIGNED && status != Status.IN_PROGRESS) {
            throw new InvalidIncidentException("Pengalihan hanya untuk insiden ASSIGNED atau IN_PROGRESS");
        }
        if (newAnalyst == null) throw new InvalidIncidentException("Analis tujuan wajib dipilih");
        if (newAnalyst == assignee) throw new InvalidIncidentException("Analis tujuan sama dengan analis saat ini");
        newAnalyst.checkCanTake(this);
        SecurityAnalyst old = assignee;
        old.release(this);
        newAnalyst.take(this);
        assignee = newAnalyst;
        log(HistoryType.ASSIGNMENT, actor, "Dialihkan dari " + old.getName() + " ke " + newAnalyst.getName());
    }

    public void startHandling() throws InvalidIncidentException {
        if (status != Status.ASSIGNED) throw new InvalidIncidentException("Penanganan hanya bisa dimulai dari ASSIGNED");
        changeStatus(Status.IN_PROGRESS, assigneeName());
    }

    public int addAction(ResponseAction action) throws InvalidIncidentException {
        if (status != Status.IN_PROGRESS) {
            throw new InvalidIncidentException("Tindakan hanya boleh dicatat saat status IN_PROGRESS");
        }
        int before = risk.getCurrentScore();
        int reduction = action.execute(risk);
        actions.add(action);
        log(HistoryType.ACTION, assigneeName(), action + " (skor " + before + " -> " + risk.getCurrentScore() + ")");
        return reduction;
    }

    public void resolve(String summary) throws InvalidIncidentException {
        if (status != Status.IN_PROGRESS) throw new InvalidIncidentException("Hanya insiden IN_PROGRESS yang bisa diselesaikan");
        if (actions.isEmpty()) throw new InvalidIncidentException("Catat minimal satu tindakan sebelum menyelesaikan");
        if (!risk.isSafe()) throw new InvalidIncidentException("Risiko belum aman (skor " + risk.getCurrentScore() + ")");
        if (summary == null || summary.isBlank()) throw new InvalidIncidentException("Ringkasan penyelesaian wajib diisi");
        changeStatus(Status.RESOLVED, assigneeName());
        log(HistoryType.STATUS_CHANGE, assigneeName(), "Ringkasan: " + summary.trim());
        assignee.release(this);
    }

    public void close(String actor) throws InvalidIncidentException {
        if (status != Status.RESOLVED) throw new InvalidIncidentException("Hanya insiden RESOLVED yang bisa ditutup");
        if (actions.isEmpty()) throw new InvalidIncidentException("Insiden tanpa tindakan tidak bisa ditutup");
        changeStatus(Status.CLOSED, actor);
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getReporter() { return reporter; }
    public LocalDateTime getReportedAt() { return reportedAt; }
    public Status getStatus() { return status; }
    public SecurityAnalyst getAssignee() { return assignee; }
    public RiskAssessment getRisk() { return risk; }
    public List<ResponseAction> getActions() { return Collections.unmodifiableList(actions); }
    public List<ResolutionHistory> getHistory() { return Collections.unmodifiableList(history); }

    @Override
    public String toString() {
        return id + " | " + title + " | " + risk.getSeverity() + " (" + risk.getCurrentScore() + ") | "
                + status + " | " + assigneeName();
    }
}