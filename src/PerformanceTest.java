import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Random;
import repository.CsvStorage;
import service.AppContext;
import service.IncidentService;
import service.ReportService;
import service.ScenarioGenerator;

public class PerformanceTest {
    public static void main(String[] args) throws Exception {
        // Skenario target total insiden: 20, 110, 1.010, dan 5.010
        int[] targetCounts = {20, 110, 1010, 5010};

        System.out.println("===================================================================================");
        System.out.printf("%-10s | %-16s | %-16s | %-17s | %-16s%n",
                "Insiden", "Urut Antrean", "Stat Dashboard", "Simpan (5 CSV)", "Muat dari CSV");
        System.out.println("===================================================================================");

        for (int target : targetCounts) {
            double[] sortTimes = new double[2];
            double[] statTimes = new double[2];
            double[] saveTimes = new double[2];
            double[] loadTimes = new double[2];

            // Pengukuran dilakukan dua kali per skenario untuk mendapatkan rentang (min - max)
            for (int run = 0; run < 2; run++) {
                Path tempDir = Files.createTempDirectory("perf_test_" + target + "_" + run);

                // Inisialisasi konteks dan muat 10 data contoh awal (seed)
                AppContext ctx = new AppContext();
                ctx.loadSampleData();

                IncidentService incidentService = ctx.getIncidentService();
                ReportService reportService = ctx.getReportService();

                // Hitung sisa insiden acak yang perlu dibangkitkan
                int existing = reportService.countTotal();
                int toGenerate = Math.max(0, target - existing);

                ScenarioGenerator generator = new ScenarioGenerator(
                        incidentService,
                        ctx.getCategories(),
                        new Random(42 + run)
                );
                generator.generateScenario(toGenerate);

                // 1. Ukur waktu mengurutkan antrean
                long t1 = System.nanoTime();
                incidentService.getPriorityQueue();
                long t2 = System.nanoTime();
                sortTimes[run] = (t2 - t1) / 1_000_000.0;

                // 2. Ukur waktu menghitung statistik dashboard (seluruh metrik di ReportService)
                long t3 = System.nanoTime();
                reportService.countTotal();
                reportService.countActive();
                reportService.countCritical();
                reportService.countByCategory();
                reportService.countByRiskLevel();
                reportService.calculateSuccessRate();
                long t4 = System.nanoTime();
                statTimes[run] = (t4 - t3) / 1_000_000.0;

                // 3. Ukur waktu menulis ulang kelima berkas CSV secara penuh
                CsvStorage storage = new CsvStorage(tempDir);
                long t5 = System.nanoTime();
                storage.save(ctx.getCategories(), ctx.getAnalysts(), ctx.getIncidents());
                long t6 = System.nanoTime();
                saveTimes[run] = (t6 - t5) / 1_000_000.0;

                // 4. Ukur waktu memuat kembali dari berkas CSV
                AppContext reloadCtx = new AppContext();
                long t7 = System.nanoTime();
                reloadCtx.enablePersistence(tempDir);
                long t8 = System.nanoTime();
                loadTimes[run] = (t8 - t7) / 1_000_000.0;

                // Hapus folder sementara setelah selesai
                Files.walk(tempDir)
                        .sorted(Comparator.reverseOrder())
                        .map(Path::toFile)
                        .forEach(File::delete);
            }

            System.out.printf("%-10d | %5.1f - %5.1f ms | %5.1f - %5.1f ms | %6.1f - %5.1f ms | %5.1f - %5.1f ms%n",
                    target,
                    Math.min(sortTimes[0], sortTimes[1]), Math.max(sortTimes[0], sortTimes[1]),
                    Math.min(statTimes[0], statTimes[1]), Math.max(statTimes[0], statTimes[1]),
                    Math.min(saveTimes[0], saveTimes[1]), Math.max(saveTimes[0], saveTimes[1]),
                    Math.min(loadTimes[0], loadTimes[1]), Math.max(loadTimes[0], loadTimes[1])
            );
        }
        System.out.println("===================================================================================");
    }
}