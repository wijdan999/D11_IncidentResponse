package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Satu catatan jejak audit pada sebuah insiden: kapan, siapa, apa. Tidak bisa diubah setelah dibuat. */
public class ResolutionHistory {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final LocalDateTime timestamp = LocalDateTime.now();
    private final HistoryType type;
    private final String actor;
    private final String note;

    public ResolutionHistory(HistoryType type, String actor, String note) {
        this.type = type;
        this.actor = actor;
        this.note = note;
    }

    public LocalDateTime getTimestamp() { return timestamp; }
    public HistoryType getType() { return type; }
    public String getActor() { return actor; }
    public String getNote() { return note; }

    @Override public String toString() {
        return timestamp.format(FMT) + " | " + type + " | " + actor + " | " + note;
    }
}