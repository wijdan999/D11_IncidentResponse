package service;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.IncidentReport;
import model.IncidentStatus;
import model.RiskLevel;
import model.ThreatCategory;
import repository.CategoryRepository;
import repository.IncidentRepository;

// KF-09: statistik untuk dashboard
public class ReportService {
    private final IncidentRepository incidents;
    private final CategoryRepository categories;

    public ReportService(IncidentRepository incidents, CategoryRepository categories) {
        this.incidents = incidents;
        this.categories = categories;
    }

    public int countTotal() { return incidents.findAll().size(); }

    // Aktif = belum RESOLVED/CLOSED
    public int countActive() {
        int n = 0;
        for (IncidentReport i : incidents.findAll()) {
            if (i.getStatus() != IncidentStatus.RESOLVED && i.getStatus() != IncidentStatus.CLOSED) n++;
        }
        return n;
    }

    public int countCritical() { return countByRiskLevel().get(RiskLevel.CRITICAL); }

    public Map<ThreatCategory, Integer> countByCategory() {
        Map<ThreatCategory, Integer> result = new LinkedHashMap<>();
        for (ThreatCategory c : categories.findAll()) result.put(c, 0);
        for (IncidentReport i : incidents.findAll()) result.merge(i.getCategory(), 1, Integer::sum);
        return result;
    }

    // Berdasarkan tingkat risiko saat ini (setelah penurunan oleh tindakan)
    public Map<RiskLevel, Integer> countByRiskLevel() {
        Map<RiskLevel, Integer> result = new EnumMap<>(RiskLevel.class);
        for (RiskLevel level : RiskLevel.values()) result.put(level, 0);
        for (IncidentReport i : incidents.findAll()) result.merge(i.getRiskAssessment().getLevel(), 1, Integer::sum);
        return result;
    }

    // Tingkat keberhasilan = insiden RESOLVED/CLOSED dibanding semua insiden yang sudah mulai ditangani (IN_PROGRESS ke atas)
    public double calculateSuccessRate() {
        int handled = 0, done = 0;
        List<IncidentReport> all = incidents.findAll();
        for (IncidentReport i : all) {
            IncidentStatus s = i.getStatus();
            if (s == IncidentStatus.IN_PROGRESS || s == IncidentStatus.RESOLVED || s == IncidentStatus.CLOSED) handled++;
            if (s == IncidentStatus.RESOLVED || s == IncidentStatus.CLOSED) done++;
        }
        return handled == 0 ? 0.0 : done * 100.0 / handled;
    }
}
