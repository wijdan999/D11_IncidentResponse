package repository;

import exception.BusinessRuleException;
import exception.StorageException;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import model.ActionType;
import model.AnalystLevel;
import model.AnalystStatus;
import model.HistoryEventType;
import model.IncidentReport;
import model.IncidentStatus;
import model.ResolutionHistory;
import model.ResponseAction;
import model.RiskAssessment;
import model.SecurityAnalyst;
import model.ThreatCategory;

// Penyimpanan data ke lima berkas CSV: categories, analysts, incidents, actions, histories
public class CsvStorage {
    private static final String CATEGORIES = "categories.csv";
    private static final String ANALYSTS = "analysts.csv";
    private static final String INCIDENTS = "incidents.csv";
    private static final String ACTIONS = "actions.csv";
    private static final String HISTORIES = "histories.csv";

    private final Path dir;

    public CsvStorage(Path dir) { this.dir = dir; }

    public Path getDir() { return dir; }

    public boolean hasData() { return Files.exists(dir.resolve(CATEGORIES)); }

    public void save(CategoryRepository categories, AnalystRepository analysts, IncidentRepository incidents) throws StorageException {
        List<String[]> cat = new ArrayList<>();
        cat.add(new String[]{"id", "nama", "deskripsi", "bobot"});
        for (ThreatCategory c : categories.findAll()) {
            cat.add(new String[]{c.getCategoryId(), c.getName(), c.getDescription(), String.valueOf(c.getBaseWeight())});
        }
        List<String[]> ana = new ArrayList<>();
        ana.add(new String[]{"id", "nama", "kategori", "level", "status"});
        for (SecurityAnalyst a : analysts.findAll()) {
            ana.add(new String[]{a.getAnalystId(), a.getName(), a.getSpecialization().getCategoryId(), a.getLevel().name(), a.getStatus().name()});
        }
        List<String[]> inc = new ArrayList<>();
        inc.add(new String[]{"id", "judul", "deskripsi", "kategori", "impact", "likelihood", "skor_awal", "skor_kini", "waktu_lapor", "status", "analis"});
        List<String[]> act = new ArrayList<>();
        act.add(new String[]{"id", "insiden", "jenis", "deskripsi", "analis", "detail", "poin", "waktu"});
        List<String[]> his = new ArrayList<>();
        his.add(new String[]{"id", "insiden", "waktu", "aktor", "peristiwa", "catatan", "skor"});
        for (IncidentReport i : incidents.findAll()) {
            RiskAssessment r = i.getRiskAssessment();
            inc.add(new String[]{i.getIncidentId(), i.getTitle(), i.getDescription(), i.getCategory().getCategoryId(),
                    String.valueOf(r.getImpact()), String.valueOf(r.getLikelihood()), String.valueOf(r.getInitialScore()),
                    String.valueOf(r.getCurrentScore()), i.getReportedAt().toString(), i.getStatus().name(),
                    i.getAssignedAnalyst() == null ? "" : i.getAssignedAnalyst().getAnalystId()});
            for (ResponseAction a : i.getActions()) {
                act.add(new String[]{a.getActionId(), i.getIncidentId(), a.getActionType().name(), a.getDescription(),
                        a.getExecutedBy().getAnalystId(), a.getDetail(), String.valueOf(a.getReductionPoints()), a.getExecutedAt().toString()});
            }
            for (ResolutionHistory h : i.getHistories()) {
                his.add(new String[]{h.getHistoryId(), i.getIncidentId(), h.getTimestamp().toString(), h.getActor(),
                        h.getEventType().name(), h.getNote(), String.valueOf(h.getRiskScoreSnapshot())});
            }
        }
        CsvFileHandler.write(dir.resolve(CATEGORIES), cat);
        CsvFileHandler.write(dir.resolve(ANALYSTS), ana);
        CsvFileHandler.write(dir.resolve(ACTIONS), act);
        CsvFileHandler.write(dir.resolve(HISTORIES), his);
        CsvFileHandler.write(dir.resolve(INCIDENTS), inc);
    }

    // Urutan muat mengikuti ketergantungan: kategori, analis, lalu insiden beserta tindakan dan riwayatnya
    public void load(CategoryRepository categories, AnalystRepository analysts, IncidentRepository incidents) throws StorageException {
        try {
            categories.clear();
            analysts.clear();
            incidents.clear();
            for (String[] r : body(CATEGORIES)) {
                categories.save(new ThreatCategory(r[0], r[1], r[2], Double.parseDouble(r[3])));
            }
            for (String[] r : body(ANALYSTS)) {
                SecurityAnalyst a = new SecurityAnalyst(r[0], r[1], categories.requireById(r[2]), AnalystLevel.valueOf(r[3]));
                if (AnalystStatus.valueOf(r[4]) == AnalystStatus.OFFLINE) a.setStatus(AnalystStatus.OFFLINE);
                analysts.save(a);
            }
            Map<String, List<ResponseAction>> actionsOf = new HashMap<>();
            for (String[] r : body(ACTIONS)) {
                ResponseAction a = ResponseAction.restore(ActionType.valueOf(r[2]), r[0], r[3], analysts.requireById(r[4]), r[5],
                        Integer.parseInt(r[6]), LocalDateTime.parse(r[7]));
                actionsOf.computeIfAbsent(r[1], k -> new ArrayList<>()).add(a);
            }
            Map<String, List<ResolutionHistory>> historiesOf = new HashMap<>();
            for (String[] r : body(HISTORIES)) {
                ResolutionHistory h = ResolutionHistory.restore(r[0], r[1], LocalDateTime.parse(r[2]), r[3],
                        HistoryEventType.valueOf(r[4]), r[5], Integer.parseInt(r[6]));
                historiesOf.computeIfAbsent(r[1], k -> new ArrayList<>()).add(h);
            }
            for (String[] r : body(INCIDENTS)) {
                RiskAssessment risk = RiskAssessment.restore(Integer.parseInt(r[4]), Integer.parseInt(r[5]),
                        Integer.parseInt(r[6]), Integer.parseInt(r[7]));
                SecurityAnalyst analyst = r[10].isBlank() ? null : analysts.requireById(r[10]);
                incidents.save(IncidentReport.restore(r[0], r[1], r[2], categories.requireById(r[3]), risk, LocalDateTime.parse(r[8]),
                        IncidentStatus.valueOf(r[9]), analyst, actionsOf.getOrDefault(r[0], new ArrayList<>()),
                        historiesOf.getOrDefault(r[0], new ArrayList<>())));
            }
        } catch (IllegalArgumentException | IndexOutOfBoundsException | java.time.DateTimeException | BusinessRuleException e) {
            throw new StorageException("Isi berkas penyimpanan tidak valid: " + e.getMessage(), e);
        }
    }

    // Memindahkan berkas yang tidak bisa dibaca ke folder cadangan; mengembalikan nama folder cadangan
    public String backupCorrupted() throws StorageException {
        String name = "rusak-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path backup = dir.resolve(name);
        try (DirectoryStream<Path> files = Files.newDirectoryStream(dir, "*.csv")) {
            Files.createDirectories(backup);
            for (Path f : files) Files.move(f, backup.resolve(f.getFileName()), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new StorageException("Gagal mencadangkan berkas rusak: " + e.getMessage(), e);
        }
        return name;
    }

    // Baris data tanpa baris judul
    private List<String[]> body(String file) throws StorageException {
        List<String[]> rows = CsvFileHandler.read(dir.resolve(file));
        return rows.isEmpty() ? rows : rows.subList(1, rows.size());
    }
}
