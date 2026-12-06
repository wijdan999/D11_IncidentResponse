package model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ResolutionHistory {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static int sequence = 0;

    private final String historyId;
    private final String incidentId;
    private final LocalDateTime timestamp;
    private final String actor;
    private final HistoryEventType eventType;
    private final String note;
    private final int riskScoreSnapshot;

    public ResolutionHistory(String historyId, String incidentId, String actor,
                             HistoryEventType eventType, String note, int riskScoreSnapshot) {
        this(historyId, incidentId, LocalDateTime.now(), actor, eventType, note, riskScoreSnapshot);
    }

    private ResolutionHistory(String historyId, String incidentId, LocalDateTime timestamp, String actor,
                              HistoryEventType eventType, String note, int riskScoreSnapshot) {
        this.timestamp = timestamp;
        this.historyId = historyId;
        this.incidentId = incidentId;
        this.actor = actor;
        this.eventType = eventType;
        this.note = note;
        this.riskScoreSnapshot = riskScoreSnapshot;
    }

    // Memulihkan catatan dari penyimpanan; penghitung ID disesuaikan agar ID baru tidak bentrok dengan yang sudah ada
    public static ResolutionHistory restore(String historyId, String incidentId, LocalDateTime timestamp, String actor,
                                            HistoryEventType eventType, String note, int riskScoreSnapshot) {
        try {
            int n = Integer.parseInt(historyId.substring(historyId.lastIndexOf('-') + 1));
            if (n > sequence) sequence = n;
        } catch (NumberFormatException | IndexOutOfBoundsException ignored) {
            // ID tidak berpola HIS-nnnnn: catatan tetap dipulihkan, penghitung tidak berubah
        }
        return new ResolutionHistory(historyId, incidentId, timestamp, actor, eventType, note, riskScoreSnapshot);
    }

    public static String nextId() { return String.format("HIS-%05d", ++sequence); }

    public String formatEntry() {
        return timestamp.format(FORMAT) + " | " + eventType + " | " + actor + " | " + note + " | skor " + riskScoreSnapshot;
    }

    public String getHistoryId() { return historyId; }
    public String getIncidentId() { return incidentId; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public String getActor() { return actor; }
    public HistoryEventType getEventType() { return eventType; }
    public String getNote() { return note; }
    public int getRiskScoreSnapshot() { return riskScoreSnapshot; }
}