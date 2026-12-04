import exception.InvalidIncidentException;
import model.*;

public class Main {
    public static void main(String[] args) {
        try {
            RiskAssessment risk = new RiskAssessment(new ThreatCategory("Phishing", 1), 4, 4);
            System.out.println("Skor awal: " + risk.getCurrentScore() + " (" + risk.getSeverity() + ")\n");

            // Satu tipe (ResponseAction), banyak bentuk objek: inilah polymorphism
            ResponseAction[] rencana = {
                new ContainmentAction("Isolasi komputer yang terinfeksi"),
                new EradicationAction("Hapus email berbahaya dan reset password"),
                new RecoveryAction("Pulihkan akun dari backup"),
                new EradicationAction("Patch celah di gateway email")
            };

            for (ResponseAction a : rencana) {
                int turun = a.execute(risk);
                System.out.println(a);
                System.out.println("  turun " + turun + " -> skor " + risk.getCurrentScore()
                        + " (" + risk.getSeverity() + ")" + (risk.isSafe() ? "  [AMAN]" : ""));
            }

            // new ResponseAction("x");  // error: kelas abstract tidak boleh dibuat objeknya
            new ContainmentAction(" "); // sengaja salah
        } catch (InvalidIncidentException e) {
            System.out.println("\nDitolak: " + e.getMessage());
        }
    }
}