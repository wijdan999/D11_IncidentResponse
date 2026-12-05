import exception.BusinessRuleException;
import model.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Main {
    interface Langkah { void run() throws BusinessRuleException; }

    static void coba(String judul, Langkah l) {
        try { l.run(); System.out.println(judul + " -> (seharusnya gagal!)"); }
        catch (BusinessRuleException e) { System.out.println(judul + " -> ditolak [" + e.getRuleCode() + "] " + e.getMessage()); }
    }

    static IncidentReport buat(String id, String judul, ThreatCategory kat, int impact, int likelihood) throws BusinessRuleException {
        return new IncidentReport(id, judul, "-", "Pelapor", kat, new RiskAssessment(impact, likelihood, kat.getBaseWeight()));
    }

    public static void main(String[] args) throws Exception {
        ThreatCategory malware = new ThreatCategory("CAT-001", "Malware", "Perangkat lunak berbahaya", 1.2);
        ThreatCategory phishing = new ThreatCategory("CAT-002", "Phishing", "Penipuan lewat email", 1.0);
        ThreatCategory akses = new ThreatCategory("CAT-004", "Unauthorized Access", "Akses tanpa izin", 1.2);

        SecurityAnalyst andi = new SecurityAnalyst("ANL-001", "Andi", malware, AnalystLevel.MIDDLE);
        SecurityAnalyst rina = new SecurityAnalyst("ANL-002", "Rina", phishing, AnalystLevel.SENIOR);
        SecurityAnalyst budi = new SecurityAnalyst("ANL-003", "Budi", akses, AnalystLevel.JUNIOR);

        System.out.println("=== 1. Contoh di Bab III: Malware impact 4, likelihood 4 ===");
        IncidentReport a = buat("INC-2026-001", "Ransomware di server file", malware, 4, 4);
        System.out.println(a);
        a.changeStatus(IncidentStatus.TRIAGED, "Manajer");
        a.assignAnalyst(andi, "Manajer");
        a.changeStatus(IncidentStatus.IN_PROGRESS, andi.getName());
        ResponseAction t1 = new ContainmentAction("ACT-0001", "Isolasi server", andi, "SRV-FILE-01");
        System.out.println("Containment turun " + t1.execute(a) + " -> skor " + a.getRiskAssessment().getCurrentScore());
        a.addAction(t1);
        ResponseAction t2 = new EradicationAction("ACT-0002", "Hapus payload", andi, "payload.exe");
        System.out.println("Eradication turun " + t2.execute(a) + " -> skor " + a.getRiskAssessment().getCurrentScore());
        a.addAction(t2);
        System.out.println("Aman? " + a.getRiskAssessment().isSafe());
        a.changeStatus(IncidentStatus.RESOLVED, andi.getName());
        andi.releaseIncident();
        a.changeStatus(IncidentStatus.CLOSED, "Manajer");
        System.out.println(a + " | " + andi);
        for (ResolutionHistory h : a.getHistories()) System.out.println("  " + h.formatEntry());

        System.out.println("\n=== 2. Aturan penugasan ===");
        IncidentReport kritis = buat("INC-2026-002", "Akses admin ilegal", akses, 5, 4);
        System.out.println(kritis);
        kritis.changeStatus(IncidentStatus.TRIAGED, "Manajer");
        coba("Critical ke Andi (middle, bukan spesialis)", () -> kritis.assignAnalyst(andi, "Manajer"));
        kritis.assignAnalyst(budi, "Manajer");
        System.out.println("Critical ke Budi (junior tapi spesialis) -> " + kritis);

        System.out.println("\n=== 3. Kapasitas dan status analis ===");
        for (int i = 1; i <= 3; i++) {
            IncidentReport r = buat("INC-2026-01" + i, "Email mencurigakan " + i, phishing, 1, 2);
            r.changeStatus(IncidentStatus.TRIAGED, "Manajer");
            r.assignAnalyst(rina, "Manajer");
        }
        System.out.println(rina);
        IncidentReport ke4 = buat("INC-2026-014", "Email mencurigakan 4", phishing, 1, 2);
        ke4.changeStatus(IncidentStatus.TRIAGED, "Manajer");
        coba("Insiden ke-4 ke Rina", () -> ke4.assignAnalyst(rina, "Manajer"));

        System.out.println("\n=== 4. Aturan status ===");
        IncidentReport baru = buat("INC-2026-020", "Scan port", malware, 1, 1);
        coba("Tugaskan langsung dari REPORTED", () -> baru.assignAnalyst(andi, "Manajer"));
        coba("Lompat REPORTED ke IN_PROGRESS", () -> baru.changeStatus(IncidentStatus.IN_PROGRESS, "Manajer"));

        System.out.println("\n=== 5. Validasi ===");
        coba("Impact 9", () -> new RiskAssessment(9, 2, 1.0));
        coba("Judul kosong", () -> buat("INC-2026-021", " ", malware, 1, 1));

        System.out.println("\n=== 6. Urutan antrean (compareTo) ===");
        List<IncidentReport> antrean = new ArrayList<>(List.of(
                buat("INC-A", "Rendah", phishing, 1, 1), buat("INC-B", "Kritis", akses, 5, 5), buat("INC-C", "Sedang", malware, 2, 3)));
        Collections.sort(antrean);
        for (IncidentReport r : antrean) System.out.println("  " + r);
    }
}