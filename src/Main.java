import gui.AppView;
import gui.Theme;
import java.awt.Dimension;
import java.nio.file.Path;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import service.AppContext;

// Pintu masuk aplikasi (GUI). Pengujian logika ada di TestRunner.
public class Main {
    public static void main(String[] args) throws Exception {
        // Harus diatur sebelum komponen Swing pertama dibuat
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        AppContext ctx = new AppContext();
        // Data tersimpan di folder "data" (dibuat otomatis); hapus folder itu untuk mengembalikan data contoh
        String notice = ctx.enablePersistence(Path.of("data"));
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            JFrame frame = new JFrame("Cybersecurity Incident Response Simulator");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(new AppView(ctx));
            frame.setMinimumSize(new Dimension(1100, 700));
            frame.setSize(1280, 760);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            if (notice != null) JOptionPane.showMessageDialog(frame, notice, "Data Tersimpan Rusak", JOptionPane.WARNING_MESSAGE);
        });
    }
}
