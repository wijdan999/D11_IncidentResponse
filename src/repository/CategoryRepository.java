package repository;

import exception.BusinessRuleException;
import java.util.Optional;
import model.ThreatCategory;

public class CategoryRepository extends MemoryRepository<ThreatCategory> {
    @Override
    protected String idOf(ThreatCategory c) { return c.getCategoryId(); }

    @Override
    protected String label() { return "Kategori"; }

    public String nextId() { return String.format("CAT-%03d", count() + 1); }

    public Optional<ThreatCategory> findByName(String name) {
        return findAll().stream().filter(c -> c.getName().equalsIgnoreCase(name)).findFirst();
    }

    public void seedDefaultCategories() throws BusinessRuleException {
        if (count() > 0) return;
        save(new ThreatCategory(nextId(), "Malware", "Perangkat lunak berbahaya", 1.2));
        save(new ThreatCategory(nextId(), "Phishing", "Penipuan via email/pesan", 1.0));
        save(new ThreatCategory(nextId(), "DDoS", "Banjir trafik untuk melumpuhkan layanan", 1.1));
        save(new ThreatCategory(nextId(), "Unauthorized Access", "Akses tanpa izin ke sistem", 1.2));
    }
}
