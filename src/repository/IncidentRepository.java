package repository;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;
import model.IncidentReport;
import model.IncidentStatus;
import model.SecurityAnalyst;

public class IncidentRepository extends MemoryRepository<IncidentReport> {
    @Override
    protected String idOf(IncidentReport i) { return i.getIncidentId(); }

    @Override
    protected String label() { return "Insiden"; }

    public String nextId() { return String.format("INC-%d-%03d", LocalDate.now().getYear(), count() + 1); }

    public List<IncidentReport> findByStatus(IncidentStatus status) {
        return findAll().stream().filter(i -> i.getStatus() == status).collect(Collectors.toList());
    }

    public List<IncidentReport> findByAnalyst(SecurityAnalyst analyst) {
        return findAll().stream().filter(i -> i.getAssignedAnalyst() == analyst).collect(Collectors.toList());
    }
}
