package service;

import exception.BusinessRuleException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import model.IncidentReport;
import model.IncidentStatus;
import model.SecurityAnalyst;
import repository.AnalystRepository;
import repository.IncidentRepository;

// UC-02: penugasan dan pengalihan analis (KF-05, BR-02, BR-03)
public class AssignmentService {
    private final IncidentRepository incidents;
    private final AnalystRepository analysts;

    public AssignmentService(IncidentRepository incidents, AnalystRepository analysts) {
        this.incidents = incidents;
        this.analysts = analysts;
    }

    // Untuk tabel "Daftar Analis": nilai null = memenuhi syarat, selain itu berisi alasan penolakan
    public Map<SecurityAnalyst, String> evaluateAnalysts(IncidentReport incident) {
        Map<SecurityAnalyst, String> result = new LinkedHashMap<>();
        for (SecurityAnalyst a : analysts.findAll()) result.put(a, a.getIneligibilityReason(incident));
        return result;
    }

    public List<SecurityAnalyst> getEligibleAnalysts(IncidentReport incident) {
        return analysts.findAll().stream().filter(a -> a.getIneligibilityReason(incident) == null).collect(Collectors.toList());
    }

    public void assignAnalyst(String incidentId, String analystId, String actor) throws BusinessRuleException {
        IncidentReport incident = incidents.requireById(incidentId);
        SecurityAnalyst analyst = analysts.requireById(analystId);
        // Alur sequence diagram 2: insiden REPORTED dinaikkan dulu ke TRIAGED agar urutan status tetap valid
        if (incident.getStatus() == IncidentStatus.REPORTED) incident.changeStatus(IncidentStatus.TRIAGED, actor);
        try {
            incident.assignAnalyst(analyst, actor);
        } catch (BusinessRuleException e) {
            throw withSuggestion(e, incident, analyst);
        }
        incidents.save(incident);
        analysts.save(analyst);
    }

    public void reassignAnalyst(String incidentId, String analystId, String actor) throws BusinessRuleException {
        IncidentReport incident = incidents.requireById(incidentId);
        SecurityAnalyst target = analysts.requireById(analystId);
        SecurityAnalyst previous = incident.getAssignedAnalyst();
        try {
            incident.reassignAnalyst(target, actor);
        } catch (BusinessRuleException e) {
            throw withSuggestion(e, incident, target);
        }
        incidents.save(incident);
        analysts.save(target);
        if (previous != null) analysts.save(previous);
    }

    // Penolakan BR-02/BR-03 disertai saran analis lain yang memenuhi syarat (alur eksepsi 5a UC-02)
    private BusinessRuleException withSuggestion(BusinessRuleException e, IncidentReport incident, SecurityAnalyst rejected) {
        if (!e.getRuleCode().equals("BR-02") && !e.getRuleCode().equals("BR-03")) return e;
        String names = getEligibleAnalysts(incident).stream()
                .filter(a -> a != rejected)
                .map(SecurityAnalyst::getName)
                .collect(Collectors.joining(", "));
        String message = e.getRuleCode().equals("BR-03") ? e.getMessage() + ". Pilih analis lain yang tersedia." : e.getMessage();
        return new BusinessRuleException(e.getRuleCode(), message,
                names.isEmpty() ? "Tidak ada analis lain yang memenuhi syarat" : names);
    }
}
