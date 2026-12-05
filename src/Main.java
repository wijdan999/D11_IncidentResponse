import exception.InvalidIncidentException;
import model.*;

public class Main {
    public static void main(String[] args) {
        try {
            RiskAssessment risk = new RiskAssessment(new ThreatCategory("Phishing", 1), 4, 4);
            IncidentReport r = new IncidentReport("INC-001", "Email palsu HRD", "Minta login ulang", "Andi", risk);
            System.out.println(r);

            coba(() -> r.addAction(new ContainmentAction("Isolasi PC"), "Rina"));   // belum IN_PROGRESS

            r.advance("Rina"); r.advance("Rina"); r.advance("Rina");
            System.out.println("Setelah advance x3: " + r.getStatus());

            r.addAction(new ContainmentAction("Isolasi PC"), "Rina");
            coba(() -> r.resolve("Sudah beres", "Rina"));                           // belum aman

            r.addAction(new EradicationAction("Hapus email dan reset password"), "Rina");
            r.addAction(new RecoveryAction("Pulihkan akun"), "Rina");
            r.addAction(new EradicationAction("Patch gateway"), "Rina");
            System.out.println(r);

            r.resolve("Ancaman dinetralkan", "Rina");
            r.close("Rina");
            System.out.println(r);
            coba(() -> r.advance("Rina"));                                           // sudah CLOSED

            System.out.println("\n=== Riwayat " + r.getId() + " ===");
            for (ResolutionHistory h : r.getHistory()) System.out.println(h);
        } catch (InvalidIncidentException e) {
            System.out.println("Error tak terduga: " + e.getMessage());
        }
    }

    interface Langkah { void run() throws InvalidIncidentException; }

    /** Menjalankan langkah yang DIHARAPKAN gagal, lalu mencetak alasannya. */
    static void coba(Langkah l) {
        try { l.run(); System.out.println("  (seharusnya gagal!)"); }
        catch (InvalidIncidentException e) { System.out.println("  Ditolak: " + e.getMessage()); }
    }
}