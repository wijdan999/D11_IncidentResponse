package model;

import exception.AnalystUnavailableException;
import java.util.ArrayList;
import java.util.List;

public class SecurityAnalyst {
    private final String id;
    private final String name;
    private final String specialization;
    private final AnalystLevel level;
    private final int capacity;
    private AnalystStatus status = AnalystStatus.AVAILABLE;
    private final List<IncidentReport> activeIncidents = new ArrayList<>();

    public SecurityAnalyst(String id, String name, String specialization, AnalystLevel level, int capacity) {
        if (id == null || id.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("ID dan nama analis wajib diisi");
        }
        if (capacity < 1) {
            throw new IllegalArgumentException("Kapasitas minimal 1");
        }
        this.id = id;
        this.name = name.trim();
        this.specialization = specialization == null ? "" : specialization.trim();
        this.level = level;
        this.capacity = capacity;
    }

    public boolean isSpecializedIn(IncidentReport report) {
        return specialization.equalsIgnoreCase(report.getRisk().getCategory().getName());
    }

    public void checkCanTake(IncidentReport report) throws AnalystUnavailableException {
        if (status != AnalystStatus.AVAILABLE) {
            throw new AnalystUnavailableException(name + " sedang tidak tersedia");
        }
        if (activeIncidents.size() >= capacity) {
            throw new AnalystUnavailableException(name + " sudah penuh (" + capacity + " insiden aktif)");
        }
        // BR-02: insiden critical hanya untuk spesialis atau level senior ke atas
        boolean critical = report.getRisk().getSeverity() == Severity.CRITICAL;
        boolean levelCukup = level.compareTo(AnalystLevel.SENIOR) >= 0;
        if (critical && !isSpecializedIn(report) && !levelCukup) {
            throw new AnalystUnavailableException("Insiden CRITICAL butuh analis spesialis "
                    + report.getRisk().getCategory().getName() + " atau level SENIOR ke atas");
        }
    }

    // sengaja tanpa public, supaya cuma IncidentReport yang bisa ubah beban analis
    void take(IncidentReport report) { activeIncidents.add(report); }
    void release(IncidentReport report) { activeIncidents.remove(report); }

    public void setStatus(AnalystStatus status) { this.status = status; }
    public AnalystStatus getStatus() { return status; }
    public int getLoad() { return activeIncidents.size(); }
    public int getCapacity() { return capacity; }
    public String getId() { return id; }
    public String getName() { return name; }
    public String getSpecialization() { return specialization; }
    public AnalystLevel getLevel() { return level; }

    @Override
    public String toString() {
        return name + " (" + specialization + ", " + level + ", beban " + getLoad() + "/" + capacity + ")";
    }
}