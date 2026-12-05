import exception.BusinessRuleException;
import model.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Main {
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

        System.out.println("\n=== Ringkasan: " + lulus + " lulus, " + gagal + " gagal ===");
    }
}
