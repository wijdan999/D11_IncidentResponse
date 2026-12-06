package service;

import exception.BusinessRuleException;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import model.ActionType;
import model.ContainmentAction;
import model.EradicationAction;
import model.IncidentReport;
import model.IncidentStatus;
import model.RecoveryAction;
import model.ResponseAction;
import model.RiskLevel;
import model.SecurityAnalyst;
import repository.AnalystRepository;
import repository.IncidentRepository;

// UC-03: simulasi penanganan insiden oleh analis (KF-06, BR-06)
public class ResponseService {
    private final IncidentRepository incidents;
    private final AnalystRepository analysts;

    public ResponseService(IncidentRepository incidents, AnalystRepository analysts) {
        this.incidents = incidents;
        this.analysts = analysts;
    }

    public List<IncidentReport> getActiveIncidents(String analystId) throws BusinessRuleException {
        SecurityAnalyst analyst = analysts.requireById(analystId);
        return incidents.findByAnalyst(analyst).stream()
                .filter(i -> i.getStatus() == IncidentStatus.ASSIGNED || i.getStatus() == IncidentStatus.IN_PROGRESS)
                .collect(Collectors.toList());
    }

    // Semua insiden yang dipegang analis (aktif lebih dulu, lalu yang sudah selesai), untuk panel "Insiden Saya"
    public List<IncidentReport> getIncidentsOf(String analystId) throws BusinessRuleException {
        SecurityAnalyst analyst = analysts.requireById(analystId);
        List<IncidentReport> mine = incidents.findByAnalyst(analyst);
        mine.sort(Comparator.comparing((IncidentReport i) -> i.getStatus() == IncidentStatus.RESOLVED || i.getStatus() == IncidentStatus.CLOSED)
                .thenComparing(Comparator.naturalOrder()));
        return mine;
    }

    // Langkah b UC-03: ASSIGNED -> IN_PROGRESS saat analis mulai menangani
    public void startHandling(String incidentId, String analystId) throws BusinessRuleException {
        IncidentReport incident = incidents.requireById(incidentId);
        SecurityAnalyst analyst = analysts.requireById(analystId);
        if (incident.getAssignedAnalyst() != analyst) {
            throw new BusinessRuleException("VALIDASI", "Insiden ini tidak ditugaskan kepada " + analyst.getName());
        }
        incident.changeStatus(IncidentStatus.IN_PROGRESS, analyst.getName());
        incidents.save(incident);
    }

    public ActionResult executeAction(String incidentId, String analystId, ActionType type,
                                      String description, String detail) throws BusinessRuleException {
        IncidentReport incident = incidents.requireById(incidentId);
        SecurityAnalyst analyst = analysts.requireById(analystId);
        int scoreBefore = incident.getRiskAssessment().getCurrentScore();
        RiskLevel levelBefore = incident.getRiskAssessment().getLevel();

        ResponseAction action = createAction(type, description, analyst, detail);
        // Polimorfisme: rumus efektivitas ditentukan subkelas tindakan, service tidak perlu tahu jenisnya
        int points = incident.performAction(action);

        incidents.save(incident);
        analysts.save(analyst);
        return new ActionResult(type, points, scoreBefore, incident.getRiskAssessment().getCurrentScore(),
                levelBefore, incident.getRiskAssessment().getLevel(), incident.getStatus());
    }

    // Nomor berikutnya dihitung dari tindakan yang sudah tercatat, sehingga tetap benar setelah data dimuat dari file
    private String nextActionId() {
        int max = 0;
        for (IncidentReport i : incidents.findAll()) {
            for (ResponseAction a : i.getActions()) {
                try {
                    max = Math.max(max, Integer.parseInt(a.getActionId().substring(a.getActionId().lastIndexOf('-') + 1)));
                } catch (NumberFormatException | IndexOutOfBoundsException ignored) {
                    // ID tindakan tidak berpola ACT-nnnn: dilewati
                }
            }
        }
        return String.format("ACT-%04d", max + 1);
    }

    // Factory method: membentuk objek turunan ResponseAction sesuai ActionType
    private ResponseAction createAction(ActionType type, String description, SecurityAnalyst analyst, String detail)
            throws BusinessRuleException {
        if (type == null) throw new BusinessRuleException("VALIDASI", "Jenis tindakan wajib dipilih");
        String id = nextActionId();
        switch (type) {
            case CONTAINMENT: return new ContainmentAction(id, description, analyst, detail);
            case ERADICATION: return new EradicationAction(id, description, analyst, detail);
            case RECOVERY: return new RecoveryAction(id, description, analyst, detail);
            default: throw new BusinessRuleException("VALIDASI", "Jenis tindakan tidak dikenal: " + type);
        }
    }
}
