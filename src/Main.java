import exception.InvalidIncidentException;
import model.*;

public class Main {
    public static void main(String[] args) {
        try {
            RiskAssessment risk = new RiskAssessment(new ThreatCategory("Phishing", 1), 4, 4);
            IncidentReport r = new IncidentReport("INC-001", "Email palsu HRD", "Minta login ulang", "Andi", risk);
            System.out.println(r);

            coba(() -> r.addAction(new ContainmentAction("Isolasi PC")));   // status belum IN_PROGRESS

            r.advance(); r.advance(); r.advance();
            System.out.println("Setelah advance x3: " + r.getStatus());

            r.addAction(new ContainmentAction("Isolasi PC"));
            coba(() -> r.resolve("Sudah beres"));                            // tindakan ada, tapi belum aman

            r.addAction(new EradicationAction("Hapus email dan reset password"));
            r.addAction(new RecoveryAction("Pulihkan akun"));
            r.addAction(new EradicationAction("Patch gateway"));
            System.out.println(r);

            r.resolve("Ancaman dinetralkan");
            r.close();
            System.out.println(r);
            System.out.println("Riwayat: " + r.getHistory());
            coba(() -> r.advance());                                         // sudah CLOSED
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