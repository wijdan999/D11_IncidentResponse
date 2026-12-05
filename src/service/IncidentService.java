package service;

import exception.BusinessRuleException;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import model.IncidentReport;
import model.IncidentStatus;
import model.ResolutionHistory;
import model.RiskAssessment;
import model.RiskLevel;
import model.ThreatCategory;
import repository.CategoryRepository;
import repository.IncidentRepository;

// UC-01 (lapor), antrean prioritas (KF-04), triase, dan penutupan insiden
public class IncidentService {
    private final IncidentRepository incidents;
    private final CategoryRepository categories;

    public IncidentService(IncidentRepository incidents, CategoryRepository categories) {
        this.incidents = incidents;
        this.categories = categories;
    }

    public IncidentReport createIncident(String title, String description, String categoryId,
                                         int impact, int likelihood, String reporter) throws BusinessRuleException {
        ThreatCategory category = categories.requireById(categoryId);
        IncidentReport report = new IncidentReport(incidents.nextId(), title, description, reporter, category, impact, likelihood);
        incidents.save(report);
        return report;
    }

    // Untuk "Pratinjau Risiko" di form lapor; tidak menyimpan apa pun
    public RiskAssessment previewRisk(ThreatCategory category, int impact, int likelihood) throws BusinessRuleException {
        return new RiskAssessment(impact, likelihood, category.getBaseWeight());
    }

    public List<IncidentReport> getPriorityQueue() {
        List<IncidentReport> queue = incidents.findAll();
        Collections.sort(queue);
        return queue;
    }

    // Parameter yang null berarti "Semua"
    public List<IncidentReport> search(String keyword, IncidentStatus status, RiskLevel level, ThreatCategory category) {
        String key = keyword == null ? "" : keyword.trim().toLowerCase();
        return getPriorityQueue().stream()
                .filter(i -> key.isEmpty() || i.getIncidentId().toLowerCase().contains(key) || i.getTitle().toLowerCase().contains(key))
                .filter(i -> status == null || i.getStatus() == status)
                .filter(i -> level == null || i.getRiskAssessment().getLevel() == level)
                .filter(i -> category == null || i.getCategory().equals(category))
                .collect(Collectors.toList());
    }

    public IncidentReport getIncident(String incidentId) throws BusinessRuleException {
        return incidents.requireById(incidentId);
    }

    public void triageIncident(String incidentId, String actor) throws BusinessRuleException {
        IncidentReport report = incidents.requireById(incidentId);
        report.changeStatus(IncidentStatus.TRIAGED, actor);
        incidents.save(report);
    }

    public void closeIncident(String incidentId, String actor) throws BusinessRuleException {
        IncidentReport report = incidents.requireById(incidentId);
        report.changeStatus(IncidentStatus.CLOSED, actor);
        incidents.save(report);
    }

    public List<ResolutionHistory> getHistory(String incidentId) throws BusinessRuleException {
        return incidents.requireById(incidentId).getHistories();
    }
}
