package model;

import exception.InvalidIncidentException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Laporan insiden. Memiliki RiskAssessment, daftar ResponseAction, dan ResolutionHistory (composition). */
public class IncidentReport {
    private final String id;
    private String title;
    private String description;
    private final String reporter;
    private final LocalDateTime reportedAt = LocalDateTime.now();
    private Status status = Status.REPORTED;
    private final RiskAssessment risk;
    private final List<ResponseAction> actions = new ArrayList<>();
    private ResolutionHistory history; // baru terisi setelah RESOLVED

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
    }

    /** Maju satu langkah: REPORTED -> TRIAGED -> ASSIGNED -> IN_PROGRESS. */
    public void advance() throws InvalidIncidentException {
        if (status.ordinal() >= Status.IN_PROGRESS.ordinal())
            throw new InvalidIncidentException("Dari status " + status + " gunakan resolve() atau close()");
        status = status.next();
    }

    public int addAction(ResponseAction action) throws InvalidIncidentException {
        if (status != Status.IN_PROGRESS)
            throw new InvalidIncidentException("Tindakan hanya boleh dicatat saat status IN_PROGRESS");
        int reduction = action.execute(risk);
        actions.add(action);
        return reduction;
    }

    public void resolve(String summary) throws InvalidIncidentException {
        if (status != Status.IN_PROGRESS)
            throw new InvalidIncidentException("Hanya insiden IN_PROGRESS yang bisa diselesaikan");
        if (actions.isEmpty())
            throw new InvalidIncidentException("Catat minimal satu tindakan sebelum menyelesaikan");
        if (!risk.isSafe())
            throw new InvalidIncidentException("Risiko belum aman (skor " + risk.getCurrentScore() + ")");
        if (summary == null || summary.isBlank())
            throw new InvalidIncidentException("Ringkasan penyelesaian wajib diisi");
        status = Status.RESOLVED;
        history = new ResolutionHistory(id, summary.trim(), risk.getInitialScore(), risk.getCurrentScore(), actions.size());
    }

    public void close() throws InvalidIncidentException {
        if (status != Status.RESOLVED) throw new InvalidIncidentException("Hanya insiden RESOLVED yang bisa ditutup");
        status = Status.CLOSED;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getReporter() { return reporter; }
    public LocalDateTime getReportedAt() { return reportedAt; }
    public Status getStatus() { return status; }
    public RiskAssessment getRisk() { return risk; }
    public ResolutionHistory getHistory() { return history; }
    public List<ResponseAction> getActions() { return Collections.unmodifiableList(actions); }

    @Override public String toString() {
        return id + " | " + title + " | " + risk.getSeverity() + " (" + risk.getCurrentScore() + ") | " + status;
    }
}