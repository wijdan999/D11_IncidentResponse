package model;

import exception.InvalidIncidentException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Laporan insiden. Memiliki RiskAssessment, daftar ResponseAction, dan daftar ResolutionHistory (composition). */
public class IncidentReport {
    private final String id;
    private final String title;
    private final String description;
    private final String reporter;
    private final LocalDateTime reportedAt = LocalDateTime.now();
    private Status status = Status.REPORTED;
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

    /** Semua catatan riwayat dibuat lewat sini, jadi tidak ada perubahan yang terlewat (BR-05). */
    private void log(HistoryType type, String actor, String note) {
        history.add(new ResolutionHistory(type, actor, note));
    }

    private void changeStatus(Status next, String actor) {
        Status old = status;
        status = next;
        log(HistoryType.STATUS_CHANGE, actor, old + " -> " + next);
    }

    /** Maju satu langkah: REPORTED -> TRIAGED -> ASSIGNED -> IN_PROGRESS. */
    public void advance(String actor) throws InvalidIncidentException {
        if (status.ordinal() >= Status.IN_PROGRESS.ordinal())
            throw new InvalidIncidentException("Dari status " + status + " gunakan resolve() atau close()");
        changeStatus(status.next(), actor);
    }

    public int addAction(ResponseAction action, String actor) throws InvalidIncidentException {
        if (status != Status.IN_PROGRESS)
            throw new InvalidIncidentException("Tindakan hanya boleh dicatat saat status IN_PROGRESS");
        int before = risk.getCurrentScore();
        int reduction = action.execute(risk);
        actions.add(action);
        log(HistoryType.ACTION, actor, action + " (skor " + before + " -> " + risk.getCurrentScore() + ")");
        return reduction;
    }

    public void resolve(String summary, String actor) throws InvalidIncidentException {
        if (status != Status.IN_PROGRESS)
            throw new InvalidIncidentException("Hanya insiden IN_PROGRESS yang bisa diselesaikan");
        if (actions.isEmpty())
            throw new InvalidIncidentException("Catat minimal satu tindakan sebelum menyelesaikan");
        if (!risk.isSafe())
            throw new InvalidIncidentException("Risiko belum aman (skor " + risk.getCurrentScore() + ")");
        if (summary == null || summary.isBlank())
            throw new InvalidIncidentException("Ringkasan penyelesaian wajib diisi");
        changeStatus(Status.RESOLVED, actor);
        log(HistoryType.STATUS_CHANGE, actor, "Ringkasan: " + summary.trim());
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
    public RiskAssessment getRisk() { return risk; }
    public List<ResponseAction> getActions() { return Collections.unmodifiableList(actions); }
    public List<ResolutionHistory> getHistory() { return Collections.unmodifiableList(history); }

    @Override public String toString() {
        return id + " | " + title + " | " + risk.getSeverity() + " (" + risk.getCurrentScore() + ") | " + status;
    }
}