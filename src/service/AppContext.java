package service;

import exception.BusinessRuleException;
import exception.StorageException;
import java.nio.file.Path;
import repository.CsvStorage;
import model.AnalystLevel;
import model.IncidentReport;
import model.IncidentStatus;
import model.SecurityAnalyst;
import model.ThreatCategory;
import repository.AnalystRepository;
import repository.CategoryRepository;
import repository.IncidentRepository;

// Merangkai repository dan service di satu tempat; antarmuka (GUI) cukup memegang satu objek ini
public class AppContext {
    private static final String MANAGER = "SOC Manager";

    private final CategoryRepository categories = new CategoryRepository();
    private final AnalystRepository analysts = new AnalystRepository();
    private final IncidentRepository incidents = new IncidentRepository();
    private final IncidentService incidentService = new IncidentService(incidents, categories);
    private final AssignmentService assignmentService = new AssignmentService(incidents, analysts);
    private final ResponseService responseService = new ResponseService(incidents, analysts);
    private final CategoryService categoryService = new CategoryService(categories);
    private final ReportService reportService = new ReportService(incidents, categories);
    private final ScenarioGenerator scenarioGenerator = new ScenarioGenerator(incidentService, categories);

    private CsvStorage storage;
    private String storageError;

    public AppContext() throws BusinessRuleException {
        categories.seedDefaultCategories();
    }

    public CategoryRepository getCategories() { return categories; }
    public AnalystRepository getAnalysts() { return analysts; }
    public IncidentRepository getIncidents() { return incidents; }
    public IncidentService getIncidentService() { return incidentService; }
    public AssignmentService getAssignmentService() { return assignmentService; }
    public ResponseService getResponseService() { return responseService; }
    public CategoryService getCategoryService() { return categoryService; }
    public ReportService getReportService() { return reportService; }
    public ScenarioGenerator getScenarioGenerator() { return scenarioGenerator; }

    // Mengaktifkan penyimpanan CSV di folder dir: data lama dimuat bila ada, kalau belum ada dipakai data contoh.
    // Setelah itu setiap perubahan tersimpan otomatis. Mengembalikan pesan untuk pengguna bila data lama rusak, selain itu null.
    public String enablePersistence(Path dir) throws StorageException {
        storage = new CsvStorage(dir);
        String notice = null;
        try {
            if (storage.hasData()) {
                storage.load(categories, analysts, incidents);
            } else {
                loadSampleData();
                storage.save(categories, analysts, incidents);
            }
        } catch (StorageException | BusinessRuleException e) {
            if (e instanceof StorageException && !storage.hasData()) throw (StorageException) e;
            // Data lama tidak bisa dibaca: simpan sebagai cadangan, lalu mulai lagi dari data contoh
            String backup = storage.backupCorrupted();
            resetData();
            storage.save(categories, analysts, incidents);
            notice = "Data tersimpan tidak bisa dibaca (" + e.getMessage() + "). Berkas lama dipindahkan ke "
                    + dir.resolve(backup) + " dan aplikasi dimulai dengan data contoh.";
        }
        Runnable autosave = this::autosave;
        categories.setOnChange(autosave);
        analysts.setOnChange(autosave);
        incidents.setOnChange(autosave);
        return notice;
    }

    private void resetData() throws StorageException {
        try {
            categories.clear();
            analysts.clear();
            incidents.clear();
            categories.seedDefaultCategories();
            loadSampleData();
        } catch (BusinessRuleException e) {
            throw new StorageException("Gagal menyiapkan data contoh: " + e.getMessage(), e);
        }
    }

    private void autosave() {
        try {
            storage.save(categories, analysts, incidents);
        } catch (StorageException e) {
            storageError = e.getMessage();
        }
    }

    // Pesan kegagalan simpan terakhir (sekali baca); null jika semua penyimpanan berhasil
    public String takeStorageError() {
        String e = storageError;
        storageError = null;
        return e;
    }

    // Data contoh mengikuti wireframe: 5 analis dan 10 insiden dengan status beragam
    public void loadSampleData() throws BusinessRuleException {
        addAnalyst("Andi Pratama", "Phishing", AnalystLevel.SENIOR);
        addAnalyst("Budi Hartono", "Unauthorized Access", AnalystLevel.SENIOR);
        addAnalyst("Siti Rahma", "DDoS", AnalystLevel.MIDDLE);
        addAnalyst("Dodi Saputra", "Malware", AnalystLevel.SENIOR);
        addAnalyst("Rina Wulandari", "Unauthorized Access", AnalystLevel.JUNIOR);

        seed("Serangan Phishing Email", "Phishing", 4, 5, null, IncidentStatus.REPORTED);
        seed("Lonjakan trafik website", "DDoS", 3, 4, "Siti Rahma", IncidentStatus.IN_PROGRESS);
        seed("Login mencurigakan akun admin", "Unauthorized Access", 3, 4, null, IncidentStatus.TRIAGED);
        seed("Ransomware server keuangan", "Malware", 4, 5, null, IncidentStatus.REPORTED);
        seed("Email spam internal", "Phishing", 2, 4, "Dodi Saputra", IncidentStatus.ASSIGNED);
        seed("Port scanning terdeteksi", "Unauthorized Access", 1, 3, null, IncidentStatus.REPORTED);
        // Tambahan agar beban analis seperti di wireframe: Dodi 3/3 (BUSY), Siti 2/3, Andi 1/3
        seed("Adware pada laptop karyawan", "Malware", 1, 2, "Dodi Saputra", IncidentStatus.ASSIGNED);
        seed("File mencurigakan terdeteksi antivirus", "Malware", 2, 2, "Dodi Saputra", IncidentStatus.ASSIGNED);
        seed("Permintaan DNS abnormal", "DDoS", 2, 3, "Siti Rahma", IncidentStatus.ASSIGNED);
        seed("Email spoofing domain internal", "Phishing", 2, 3, "Andi Pratama", IncidentStatus.ASSIGNED);
    }

    private void addAnalyst(String name, String categoryName, AnalystLevel level) throws BusinessRuleException {
        ThreatCategory category = categories.findByName(categoryName)
                .orElseThrow(() -> new BusinessRuleException("VALIDASI", "Kategori tidak ada: " + categoryName));
        analysts.save(new SecurityAnalyst(analysts.nextId(), name, category, level));
    }

    private void seed(String title, String categoryName, int impact, int likelihood, String analystName, IncidentStatus target)
            throws BusinessRuleException {
        ThreatCategory category = categories.findByName(categoryName).orElseThrow();
        IncidentReport report = incidentService.createIncident(title, "Data contoh: " + title,
                category.getCategoryId(), impact, likelihood, "SIEM (simulasi)");
        if (target == IncidentStatus.REPORTED) return;
        if (target == IncidentStatus.TRIAGED) {
            incidentService.triageIncident(report.getIncidentId(), MANAGER);
            return;
        }
        SecurityAnalyst analyst = analysts.findAll().stream().filter(a -> a.getName().equals(analystName)).findFirst().orElseThrow();
        assignmentService.assignAnalyst(report.getIncidentId(), analyst.getAnalystId(), MANAGER);
        if (target == IncidentStatus.IN_PROGRESS) responseService.startHandling(report.getIncidentId(), analyst.getAnalystId());
    }
}
