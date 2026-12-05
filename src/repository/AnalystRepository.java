package repository;

import java.util.List;
import java.util.stream.Collectors;
import model.SecurityAnalyst;

public class AnalystRepository extends MemoryRepository<SecurityAnalyst> {
    @Override
    protected String idOf(SecurityAnalyst a) { return a.getAnalystId(); }

    @Override
    protected String label() { return "Analis"; }

    public String nextId() { return String.format("ANL-%03d", count() + 1); }

    public List<SecurityAnalyst> findAvailable() {
        return findAll().stream().filter(SecurityAnalyst::isAvailable).collect(Collectors.toList());
    }
}
