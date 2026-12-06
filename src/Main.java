import gui.AppView;
import gui.Theme;
import java.awt.Dimension;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import service.AppContext;

// Pintu masuk aplikasi (GUI). Pengujian logika ada di TestRunner.
public class Main {
    public static void main(String[] args) throws Exception {
        AppContext ctx = new AppContext();
        ctx.loadSampleData();
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            JFrame frame = new JFrame("Cybersecurity Incident Response Simulator");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(new AppView(ctx));
            frame.setMinimumSize(new Dimension(1100, 700));
            frame.setSize(1280, 760);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
