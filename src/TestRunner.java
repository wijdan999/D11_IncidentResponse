import exception.BusinessRuleException;
import model.*;
import service.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Random;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TestRunner {
    interface Langkah { void run() throws BusinessRuleException; }

    static int lulus = 0, gagal = 0;

    // Skenario negatif: harus ditolak dengan kode aturan yang diharapkan
    static void tolak(String judul, String kodeDiharapkan, Langkah l) {
        try {
            l.run();
            gagal++;
            System.out.println("[GAGAL] " + judul + " -> seharusnya ditolak");
        } catch (BusinessRuleException e) {
            boolean ok = e.getRuleCode().equals(kodeDiharapkan);
            if (ok) lulus++; else gagal++;
            System.out.println((ok ? "[LULUS] " : "[GAGAL] ") + judul + " -> ditolak [" + e.getRuleCode() + "] " + e.getMessage());
        }
    }

    static void cek(String judul, boolean kondisi, String hasil) {
        if (kondisi) lulus++; else gagal++;
        System.out.println((kondisi ? "[LULUS] " : "[GAGAL] ") + judul + " -> " + hasil);
    }

    static IncidentReport buat(String id, String judul, ThreatCategory kat, int impact, int likelihood) throws BusinessRuleException {
        return new IncidentReport(id, judul, "-", "Pelapor", kat, impact, likelihood);
    }

    static IncidentReport sampaiInProgress(IncidentReport r, SecurityAnalyst a) throws BusinessRuleException {
        r.changeStatus(IncidentStatus.TRIAGED, "Manajer");
        r.assignAnalyst(a, "Manajer");
        r.changeStatus(IncidentStatus.IN_PROGRESS, a.getName());
        return r;
    }

    public static void main(String[] args) throws Exception {
        ThreatCategory malware = new ThreatCategory("CAT-001", "Malware", "Perangkat lunak berbahaya", 1.2);
        ThreatCategory phishing = new ThreatCategory("CAT-002", "Phishing", "Penipuan lewat email", 1.0);
        ThreatCategory akses = new ThreatCategory("CAT-004", "Unauthorized Access", "Akses tanpa izin", 1.2);

        SecurityAnalyst andi = new SecurityAnalyst("ANL-001", "Andi", malware, AnalystLevel.MIDDLE);
        SecurityAnalyst rina = new SecurityAnalyst("ANL-002", "Rina", phishing, AnalystLevel.SENIOR);
        SecurityAnalyst budi = new SecurityAnalyst("ANL-003", "Budi", akses, AnalystLevel.JUNIOR);

        System.out.println("=== 1. Alur normal (contoh Bab III: Malware 4x4) ===");
        IncidentReport a = buat("INC-2026-001", "Ransomware di server file", malware, 4, 4);
        cek("Skor awal Malware 4x4x1,2", a.getRiskAssessment().getInitialScore() == 19, a.toString());
        sampaiInProgress(a, andi);
        int p1 = a.performAction(new ContainmentAction("ACT-0001", "Isolasi server", andi, "SRV-FILE-01"));
        cek("Containment spesialis (30% + 10%)", p1 == 8 && a.getRiskAssessment().getCurrentScore() == 11, "turun " + p1 + ", skor " + a.getRiskAssessment().getCurrentScore());
        cek("Belum aman, status tetap IN_PROGRESS", a.getStatus() == IncidentStatus.IN_PROGRESS, a.getStatus().toString());
        int p2 = a.performAction(new EradicationAction("ACT-0002", "Hapus payload", andi, "payload.exe"));
        cek("Eradication spesialis (40% + 10%) lalu RESOLVED otomatis", p2 == 10 && a.getStatus() == IncidentStatus.RESOLVED, "turun " + p2 + ", status " + a.getStatus());
        cek("Beban analis dilepas otomatis saat RESOLVED", andi.getActiveIncidentCount() == 0, andi.toString());
        a.changeStatus(IncidentStatus.CLOSED, "Manajer");
        for (ResolutionHistory h : a.getHistories()) System.out.println("    " + h.formatEntry());
        cek("Riwayat lengkap (BR-05)", a.getHistories().size() == 9, a.getHistories().size() + " catatan");

        System.out.println("\n=== 2. Aturan penugasan (BR-02, BR-03) ===");
        IncidentReport kritis = buat("INC-2026-002", "Akses admin ilegal", akses, 5, 4);
        kritis.changeStatus(IncidentStatus.TRIAGED, "Manajer");
        tolak("Critical ke Andi (middle, bukan spesialis)", "BR-02", () -> kritis.assignAnalyst(andi, "Manajer"));
        kritis.assignAnalyst(budi, "Manajer");
        cek("Critical ke Budi (junior tapi spesialis)", kritis.getAssignedAnalyst() == budi, kritis.toString());
        for (int i = 1; i <= 3; i++) {
            IncidentReport r = buat("INC-2026-01" + i, "Email mencurigakan " + i, phishing, 1, 2);
            r.changeStatus(IncidentStatus.TRIAGED, "Manajer");
            r.assignAnalyst(rina, "Manajer");
        }
        IncidentReport ke4 = buat("INC-2026-014", "Email mencurigakan 4", phishing, 1, 2);
        ke4.changeStatus(IncidentStatus.TRIAGED, "Manajer");
        tolak("Insiden ke-4 ke Rina (kapasitas 3/3)", "BR-03", () -> ke4.assignAnalyst(rina, "Manajer"));

        System.out.println("\n=== 3. Aturan status (BR-04) ===");
        IncidentReport baru = buat("INC-2026-020", "Scan port", malware, 1, 1);
        tolak("Tugaskan langsung dari REPORTED", "BR-04", () -> baru.assignAnalyst(andi, "Manajer"));
        tolak("Lompat REPORTED ke IN_PROGRESS", "BR-04", () -> baru.changeStatus(IncidentStatus.IN_PROGRESS, "Manajer"));
        IncidentReport tanpaTindakan = buat("INC-2026-021", "Port scanning", malware, 1, 1);
        sampaiInProgress(tanpaTindakan, andi);
        tanpaTindakan.changeStatus(IncidentStatus.RESOLVED, "Andi");
        tolak("Tutup insiden tanpa tindakan penanganan", "BR-04", () -> tanpaTindakan.changeStatus(IncidentStatus.CLOSED, "Manajer"));

        System.out.println("\n=== 4. Aturan tindakan (BR-04, BR-06) ===");
        IncidentReport bahaya = buat("INC-2026-022", "Ransomware keuangan", malware, 5, 5);
        sampaiInProgress(bahaya, andi);
        tolak("RESOLVED saat skor masih di atas ambang aman", "BR-06", () -> bahaya.changeStatus(IncidentStatus.RESOLVED, "Andi"));
        tolak("Tindakan oleh analis yang tidak ditugaskan", "VALIDASI",
                () -> bahaya.performAction(new ContainmentAction("ACT-0010", "Isolasi", rina, "SRV-01")));
        IncidentReport belumMulai = buat("INC-2026-023", "Phishing divisi HR", phishing, 3, 3);
        tolak("Tindakan pada insiden yang belum IN_PROGRESS", "BR-04",
                () -> belumMulai.performAction(new ContainmentAction("ACT-0011", "Blokir", rina, "gateway")));

        System.out.println("\n=== 5. Validasi input (BR-01) ===");
        tolak("Impact 9", "BR-01", () -> buat("INC-2026-024", "Uji", malware, 9, 2));
        tolak("Judul kosong", "VALIDASI", () -> buat("INC-2026-025", " ", malware, 1, 1));

        System.out.println("\n=== 6. Urutan antrean (KF-04) ===");
        List<IncidentReport> antrean = new ArrayList<>(List.of(
                buat("INC-A", "Rendah", phishing, 1, 1), buat("INC-B", "Kritis", akses, 5, 5), buat("INC-C", "Sedang", malware, 2, 3)));
        Collections.sort(antrean);
        for (IncidentReport r : antrean) System.out.println("    " + r);
        cek("Urutan CRITICAL, MEDIUM, LOW", antrean.get(0).getIncidentId().equals("INC-B") && antrean.get(2).getIncidentId().equals("INC-A"), "INC-B, INC-C, INC-A");

        System.out.println("\n=== 7. Lapisan service dengan data contoh ===");
        AppContext ctx = new AppContext();
        ctx.loadSampleData();
        IncidentService is = ctx.getIncidentService();
        AssignmentService as = ctx.getAssignmentService();
        ResponseService rs = ctx.getResponseService();
        ReportService rp = ctx.getReportService();
        cek("Data contoh termuat (4 kategori, 5 analis, 10 insiden)",
                ctx.getCategories().findAll().size() == 4 && ctx.getAnalysts().findAll().size() == 5 && rp.countTotal() == 10,
                rp.countTotal() + " insiden");
        List<IncidentReport> queue = is.getPriorityQueue();
        cek("Antrean: dua CRITICAL teratas, yang lebih awal dulu",
                queue.get(0).getIncidentId().endsWith("-001") && queue.get(1).getIncidentId().endsWith("-004"),
                queue.get(0).getIncidentId() + ", " + queue.get(1).getIncidentId());
        tolak("Lapor dengan deskripsi kosong", "VALIDASI", () -> is.createIncident("Judul", " ", "CAT-002", 3, 3, "Pelapor"));
        tolak("Lapor dengan kategori yang tidak ada", "VALIDASI", () -> is.createIncident("Judul", "Isi", "CAT-999", 3, 3, "Pelapor"));
        tolak("Bobot kategori di luar 0,5 sampai 2,0", "BR-01", () -> new ThreatCategory("CAT-009", "Uji", "-", 2.5));
        IncidentReport baruLapor = is.createIncident("Uji lapor", "Isi", "CAT-002", 1, 1, "Pelapor");
        cek("Lapor valid mendapat ID berurutan dan status REPORTED", baruLapor.getIncidentId().endsWith("-011") && baruLapor.getStatus() == IncidentStatus.REPORTED, baruLapor.getIncidentId());

        System.out.println("\n=== 8. Penugasan lewat service (wireframe Penugasan Analis) ===");
        IncidentReport phishingKritis = is.getIncident("INC-" + java.time.LocalDate.now().getYear() + "-001");
        Map<SecurityAnalyst, String> nilai = as.evaluateAnalysts(phishingKritis);
        StringBuilder layak = new StringBuilder();
        for (Map.Entry<SecurityAnalyst, String> e : nilai.entrySet()) {
            if (e.getValue() == null) layak.append(e.getKey().getName()).append("; ");
            System.out.println("    " + e.getKey().getName() + " -> " + (e.getValue() == null ? "Memenuhi syarat" : e.getValue()));
        }
        cek("Hanya Andi dan Budi memenuhi syarat untuk Phishing CRITICAL", layak.toString().equals("Andi Pratama; Budi Hartono; "), layak.toString());
        try {
            as.assignAnalyst(phishingKritis.getIncidentId(), "ANL-004", "SOC Manager");
            cek("Tugaskan ke Dodi (kapasitas penuh)", false, "seharusnya ditolak");
        } catch (BusinessRuleException e) {
            String saran = e.getSuggestion() == null ? "" : e.getSuggestion();
            cek("Tugaskan ke Dodi ditolak BR-03 disertai saran Andi dan Budi",
                    e.getRuleCode().equals("BR-03") && saran.contains("Andi Pratama") && saran.contains("Budi Hartono"), e.getMessage() + " | Saran: " + saran);
        }
        as.assignAnalyst(phishingKritis.getIncidentId(), "ANL-001", "SOC Manager");
        cek("Tugaskan ke Andi dari REPORTED (otomatis TRIAGED lalu ASSIGNED), beban 2/3",
                phishingKritis.getStatus() == IncidentStatus.ASSIGNED && ctx.getAnalysts().requireById("ANL-001").getActiveIncidentCount() == 2,
                phishingKritis.toString());

        System.out.println("\n=== 9. Penanganan lewat service (angka wireframe: 20 -> 12 -> 2) ===");
        rs.startHandling(phishingKritis.getIncidentId(), "ANL-001");
        ActionResult r1 = rs.executeAction(phishingKritis.getIncidentId(), "ANL-001", ActionType.CONTAINMENT, "Blokir email pengirim di gateway", "mail-gateway-01");
        System.out.println("    " + r1);
        cek("Containment 20 -> 12, level CRITICAL -> HIGH, belum aman", r1.getScoreAfter() == 12 && r1.getLevelAfter() == RiskLevel.HIGH && !r1.isResolved(), r1.getMessage());
        ActionResult r2 = rs.executeAction(phishingKritis.getIncidentId(), "ANL-001", ActionType.ERADICATION, "Hapus email dari semua kotak masuk", "payload_phishing.eml");
        System.out.println("    " + r2);
        cek("Eradication 12 -> 2, RESOLVED, beban Andi kembali 1/3", r2.getScoreAfter() == 2 && r2.isResolved()
                && ctx.getAnalysts().requireById("ANL-001").getActiveIncidentCount() == 1, r2.getMessage());
        tolak("Tindakan tambahan pada insiden yang sudah RESOLVED", "BR-04",
                () -> rs.executeAction(phishingKritis.getIncidentId(), "ANL-001", ActionType.RECOVERY, "Pulihkan", "backup"));
        tolak("Analis lain menjalankan tindakan pada insiden orang lain", "VALIDASI",
                () -> rs.executeAction("INC-" + java.time.LocalDate.now().getYear() + "-002", "ANL-002", ActionType.CONTAINMENT, "Isolasi", "srv"));
        tolak("Tindakan tanpa deskripsi", "VALIDASI",
                () -> rs.executeAction("INC-" + java.time.LocalDate.now().getYear() + "-002", "ANL-003", ActionType.CONTAINMENT, " ", "srv"));
        is.closeIncident(phishingKritis.getIncidentId(), "SOC Manager");
        cek("Penutupan insiden yang sudah ditangani", phishingKritis.getStatus() == IncidentStatus.CLOSED, phishingKritis.getStatus().toString());

        System.out.println("\n=== 10. Pengalihan, simulasi, dan statistik ===");
        String inc2 = "INC-" + java.time.LocalDate.now().getYear() + "-002";
        as.reassignAnalyst(inc2, "ANL-002", "SOC Manager");
        cek("Pengalihan INC-002 dari Siti ke Budi, beban Siti 1/3 dan Budi 1/3",
                ctx.getAnalysts().requireById("ANL-003").getActiveIncidentCount() == 1 && ctx.getAnalysts().requireById("ANL-002").getActiveIncidentCount() == 1,
                is.getIncident(inc2).toString());
        tolak("Pengalihan ke analis yang sama", "VALIDASI", () -> as.reassignAnalyst(inc2, "ANL-002", "SOC Manager"));
        tolak("Pengalihan ke analis yang kapasitasnya penuh", "BR-03", () -> as.reassignAnalyst(inc2, "ANL-004", "SOC Manager"));
        int sebelum = rp.countTotal();
        ScenarioGenerator gen = new ScenarioGenerator(is, ctx.getCategories(), new Random(7));
        List<IncidentReport> hasilGen = gen.generateScenario(5);
        cek("Generate 5 insiden simulasi, semua valid dan REPORTED", rp.countTotal() == sebelum + 5
                && hasilGen.stream().allMatch(i -> i.getStatus() == IncidentStatus.REPORTED), rp.countTotal() + " insiden");
        int jumlahLevel = 0;
        for (int n : rp.countByRiskLevel().values()) jumlahLevel += n;
        int jumlahKategori = 0;
        for (int n : rp.countByCategory().values()) jumlahKategori += n;
        cek("Statistik konsisten (per level dan per kategori = total)", jumlahLevel == rp.countTotal() && jumlahKategori == rp.countTotal(),
                jumlahLevel + " / " + jumlahKategori + " / " + rp.countTotal());
        cek("Tingkat keberhasilan = 1 selesai dari 2 yang pernah ditangani (50%)", Math.abs(rp.calculateSuccessRate() - 50.0) < 0.001, rp.calculateSuccessRate() + "%");
        cek("Filter antrean: REPORTED + CRITICAL memuat Ransomware server keuangan",
                is.search(null, IncidentStatus.REPORTED, RiskLevel.CRITICAL, null).stream().anyMatch(i -> i.getTitle().contains("Ransomware")),
                is.search(null, IncidentStatus.REPORTED, RiskLevel.CRITICAL, null).size() + " hasil");

        System.out.println("\n=== 11. Penyimpanan CSV ===");
        int tahun = java.time.LocalDate.now().getYear();
        String i1 = "INC-" + tahun + "-001";
        Path dir = Files.createTempDirectory("d11-uji");
        AppContext c1 = new AppContext();
        cek("Folder kosong: data contoh dipakai dan langsung ditulis ke CSV", c1.enablePersistence(dir) == null
                && Files.exists(dir.resolve("incidents.csv")) && Files.exists(dir.resolve("histories.csv")) && c1.getReportService().countTotal() == 10, dir.toString());
        c1.getAssignmentService().assignAnalyst(i1, "ANL-001", "SOC Manager");
        c1.getResponseService().startHandling(i1, "ANL-001");
        String deskripsiSulit = "Blokir, \"email\" pengirim\nbaris kedua";
        c1.getResponseService().executeAction(i1, "ANL-001", ActionType.CONTAINMENT, deskripsiSulit, "mail-gateway-01");
        c1.getCategoryService().createCategory("Insider Threat", "Ancaman dari dalam, bukan luar", 1.4);
        SecurityAnalyst analisOffline = c1.getAnalysts().requireById("ANL-005");
        analisOffline.setStatus(AnalystStatus.OFFLINE);
        c1.getAnalysts().save(analisOffline);
        IncidentReport asli = c1.getIncidents().requireById(i1);

        AppContext c2 = new AppContext();
        cek("Muat ulang dari CSV tanpa pesan kesalahan", c2.enablePersistence(dir) == null, "");
        IncidentReport muat = c2.getIncidents().requireById(i1);
        cek("Insiden pulih utuh (status, skor, analis, jumlah riwayat dan tindakan)",
                muat.getStatus() == IncidentStatus.IN_PROGRESS && muat.getRiskAssessment().getCurrentScore() == 12
                        && muat.getRiskAssessment().getInitialScore() == 20 && muat.getAssignedAnalyst().getName().equals("Andi Pratama")
                        && muat.getHistories().size() == asli.getHistories().size() && muat.getActions().size() == 1, muat.toString());
        cek("Teks berisi koma, tanda kutip, dan baris baru tidak berubah", muat.getActions().get(0).getDescription().equals(deskripsiSulit),
                muat.getActions().get(0).getDescription().replace("\n", "\\n"));
        cek("Beban analis dihitung ulang dari insiden aktif (Andi 2/3, Dodi 3/3 BUSY)",
                c2.getAnalysts().requireById("ANL-001").getActiveIncidentCount() == 2
                        && c2.getAnalysts().requireById("ANL-004").getStatus() == AnalystStatus.BUSY, "");
        cek("Status OFFLINE analis dan kategori baru ikut tersimpan",
                c2.getAnalysts().requireById("ANL-005").getStatus() == AnalystStatus.OFFLINE
                        && c2.getCategories().findByName("Insider Threat").get().getBaseWeight() == 1.4
                        && c2.getCategories().findByName("Insider Threat").get().getDescription().equals("Ancaman dari dalam, bukan luar"), "");
        IncidentReport insidenLanjut = c2.getIncidentService().createIncident("Uji lanjut", "Isi", "CAT-002", 1, 1, "Pelapor");
        c2.getResponseService().executeAction(i1, "ANL-001", ActionType.ERADICATION, "Hapus payload", "payload.eml");
        cek("ID insiden dan tindakan berlanjut setelah muat ulang (INC-011, ACT-0002)",
                insidenLanjut.getIncidentId().endsWith("-011") && muat.getActions().get(1).getActionId().equals("ACT-0002"),
                insidenLanjut.getIncidentId() + ", " + muat.getActions().get(1).getActionId());
        Set<String> idRiwayat = new HashSet<>();
        int jumlahRiwayat = 0;
        for (IncidentReport x : c2.getIncidents().findAll()) {
            for (ResolutionHistory h : x.getHistories()) { idRiwayat.add(h.getHistoryId()); jumlahRiwayat++; }
        }
        cek("ID riwayat tidak ada yang kembar", idRiwayat.size() == jumlahRiwayat, jumlahRiwayat + " catatan");

        Files.writeString(dir.resolve("incidents.csv"), "id,judul\nINC-1,\"tidak ditutup");
        AppContext c3 = new AppContext();
        String pesan = c3.enablePersistence(dir);
        boolean adaCadangan;
        try (java.util.stream.Stream<Path> s = Files.list(dir)) { adaCadangan = s.anyMatch(p -> p.getFileName().toString().startsWith("rusak-")); }
        cek("Berkas rusak: dicadangkan, aplikasi mulai dari data contoh, pengguna diberi pesan",
                pesan != null && adaCadangan && c3.getReportService().countTotal() == 10, pesan == null ? "tanpa pesan" : "pesan ditampilkan");
        AppContext c4 = new AppContext();
        cek("Setelah pemulihan, data valid lagi dan bisa dimuat tanpa pesan", c4.enablePersistence(dir) == null && c4.getReportService().countTotal() == 10, "");

        System.out.println("\n=== Ringkasan: " + lulus + " lulus, " + gagal + " gagal ===");
    }
}
