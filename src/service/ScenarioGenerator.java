package service;

import exception.BusinessRuleException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import model.IncidentReport;
import model.ThreatCategory;
import repository.CategoryRepository;

// KF-01: pembangkit insiden acak untuk mode simulasi
public class ScenarioGenerator {
    private final IncidentService incidentService;
    private final CategoryRepository categories;
    private final Random random;

    public ScenarioGenerator(IncidentService incidentService, CategoryRepository categories) {
        this(incidentService, categories, new Random());
    }

    // Seed tetap memudahkan pengujian yang hasilnya bisa diulang
    public ScenarioGenerator(IncidentService incidentService, CategoryRepository categories, Random random) {
        this.incidentService = incidentService;
        this.categories = categories;
        this.random = random;
    }

    public IncidentReport generateRandomIncident() throws BusinessRuleException {
        List<ThreatCategory> all = categories.findAll();
        if (all.isEmpty()) throw new BusinessRuleException("VALIDASI", "Belum ada kategori ancaman");
        ThreatCategory category = all.get(random.nextInt(all.size()));
        String[] titles = titlesFor(category.getName());
        String title = titles[random.nextInt(titles.length)];
        return incidentService.createIncident(title, "Insiden simulasi dibangkitkan otomatis oleh SIEM",
                category.getCategoryId(), 1 + random.nextInt(5), 1 + random.nextInt(5), "SIEM (simulasi)");
    }

    public List<IncidentReport> generateScenario(int count) throws BusinessRuleException {
        List<IncidentReport> result = new ArrayList<>();
        for (int i = 0; i < count; i++) result.add(generateRandomIncident());
        return result;
    }

    private String[] titlesFor(String categoryName) {
        switch (categoryName) {
            case "Malware":
                return new String[]{"Ransomware terdeteksi di server", "Malware ditemukan pada workstation", "Trojan pada perangkat karyawan"};
            case "Phishing":
                return new String[]{"Email phishing menyasar divisi keuangan", "Tautan login palsu beredar", "Spear phishing ke jajaran manajemen"};
            case "DDoS":
                return new String[]{"Lonjakan trafik abnormal pada website", "Layanan API tidak responsif akibat banjir permintaan"};
            case "Unauthorized Access":
                return new String[]{"Login mencurigakan pada akun admin", "Percobaan akses database tanpa izin", "Port scanning terdeteksi"};
            default:
                return new String[]{"Aktivitas mencurigakan terdeteksi"};
        }
    }
}
