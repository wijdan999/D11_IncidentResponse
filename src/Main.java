import exception.AnalystUnavailableException;
import exception.InvalidIncidentException;
import model.*;

public class Main {
    public static void main(String[] args) throws Exception {
        ThreatCategory phishing = new ThreatCategory("Phishing", 1);
        ThreatCategory malware = new ThreatCategory("Malware", 2);

        SecurityAnalyst rina = new SecurityAnalyst("A01", "Rina", "Phishing", AnalystLevel.SENIOR, 3);
        SecurityAnalyst budi = new SecurityAnalyst("A02", "Budi", "Malware", AnalystLevel.JUNIOR, 3);
        SecurityAnalyst sari = new SecurityAnalyst("A03", "Sari", "DDoS", AnalystLevel.JUNIOR, 1);

        // Insiden CRITICAL (skor 17)
        IncidentReport a = new IncidentReport("INC-001", "Email palsu HRD", "-", "Andi",
                new RiskAssessment(phishing, 4, 4));
        a.triage("Manajer");
        System.out.println("1) Critical ke Budi (junior, bukan spesialis phishing):");
        coba(() -> a.assign(budi, "Manajer"));
        System.out.println("2) Critical ke Rina (spesialis + senior):");
        a.assign(rina, "Manajer");
        System.out.println("   " + a + "  | " + rina);

        System.out.println("3) Alihkan ke Budi (masih ditolak karena CRITICAL):");
        coba(() -> a.reassign(budi, "Manajer"));

        a.startHandling();
        a.addAction(new ContainmentAction("Isolasi PC"));
        a.addAction(new EradicationAction("Hapus email, reset password"));
        a.addAction(new RecoveryAction("Pulihkan akun"));
        a.addAction(new EradicationAction("Patch gateway"));
        a.resolve("Ancaman dinetralkan");
        a.close("Manajer");
        System.out.println("4) Selesai: " + a + "  | " + rina);

        // Insiden berisiko rendah boleh ke analis non-spesialis
        IncidentReport b = new IncidentReport("INC-002", "Malware ringan", "-", "Citra",
                new RiskAssessment(malware, 1, 2));
        b.triage("Manajer");
        b.assign(budi, "Manajer");
        System.out.println("5) Non-critical ke Budi: " + b);

        // Kapasitas penuh (Sari kapasitas 1)
        IncidentReport c = new IncidentReport("INC-003", "Scan mencurigakan", "-", "Eko",
                new RiskAssessment(malware, 1, 1));
        IncidentReport d = new IncidentReport("INC-004", "Scan lagi", "-", "Eko",
                new RiskAssessment(malware, 1, 1));
        c.triage("Manajer"); d.triage("Manajer");
        c.assign(sari, "Manajer");
        System.out.println("6) Sari penuh:");
        coba(() -> d.assign(sari, "Manajer"));

        System.out.println("7) Analis UNAVAILABLE:");
        sari.setStatus(AnalystStatus.UNAVAILABLE);
        coba(() -> d.assign(sari, "Manajer"));

        System.out.println("8) Alihkan INC-004? belum ASSIGNED:");
        coba(() -> d.reassign(budi, "Manajer"));
        d.assign(budi, "Manajer");
        d.reassign(rina, "Manajer");
        System.out.println("   Setelah dialihkan: " + d + "\n   " + budi + "\n   " + rina);

        System.out.println("\n=== Riwayat INC-004 ===");
        for (ResolutionHistory h : d.getHistory()) System.out.println(h);
    }

    interface Langkah { void run() throws InvalidIncidentException, AnalystUnavailableException; }

    static void coba(Langkah l) {
        try { l.run(); System.out.println("   (seharusnya gagal!)"); }
        catch (InvalidIncidentException | AnalystUnavailableException e) { System.out.println("   Ditolak: " + e.getMessage()); }
    }
}