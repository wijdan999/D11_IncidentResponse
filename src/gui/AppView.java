package gui;

import exception.BusinessRuleException;
import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import model.SecurityAnalyst;
import service.AppContext;

// Kerangka aplikasi: layar login, lalu header + sidebar per peran + isi layar + status bar
public class AppView extends JPanel implements Navigator {
    private static final String LOGIN = "login";
    private static final String SHELL = "shell";

    private final AppContext ctx;
    private final Session session = new Session();
    private final CardLayout rootCards = new CardLayout();
    private final LoginPanel login;

    private final JLabel roleLabel = new JLabel();
    private final JPanel sidebar = new JPanel();
    private final CardLayout contentCards = new CardLayout();
    private final JPanel content = new JPanel(contentCards);
    private final JLabel statusBar = new JLabel("Siap.");
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final Map<String, Refreshable> screens = new LinkedHashMap<>();

    public AppView(AppContext ctx) {
        this.ctx = ctx;
        setLayout(rootCards);
        login = new LoginPanel(ctx.getAnalysts(), this::enter);
        add(login, LOGIN);
        add(buildShell(), SHELL);
        showLogin();
    }

    private JPanel buildShell() {
        JPanel shell = new JPanel(new BorderLayout());

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.NAVY);
        header.setBorder(new EmptyBorder(12, 20, 12, 20));
        JLabel app = new JLabel("Cyber IR Simulator");
        app.setForeground(Color.WHITE);
        app.setFont(app.getFont().deriveFont(Font.BOLD, 16f));
        roleLabel.setForeground(Color.WHITE);
        JButton switchRole = Theme.secondary("Ganti Peran");
        switchRole.setBackground(Theme.NAVY);
        switchRole.setForeground(Color.WHITE);
        switchRole.setBorder(BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(Color.WHITE, 1, true), new EmptyBorder(5, 14, 5, 14)));
        switchRole.addActionListener(e -> showLogin());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        right.setOpaque(false);
        right.add(roleLabel);
        right.add(switchRole);
        header.add(app, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);

        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(Color.WHITE);
        sidebar.setBorder(new EmptyBorder(14, 12, 14, 12));
        sidebar.setPreferredSize(new Dimension(210, 0));
        JPanel sideWrap = new JPanel(new BorderLayout());
        sideWrap.add(sidebar, BorderLayout.CENTER);
        sideWrap.add(new JSeparator(SwingConstants.VERTICAL), BorderLayout.EAST);

        content.setBackground(Theme.BG);
        statusBar.setBorder(new EmptyBorder(8, 20, 8, 20));
        statusBar.setOpaque(true);
        statusBar.setBackground(Color.WHITE);
        JPanel south = new JPanel(new BorderLayout());
        south.add(new JSeparator(), BorderLayout.NORTH);
        south.add(statusBar, BorderLayout.CENTER);

        shell.add(header, BorderLayout.NORTH);
        shell.add(sideWrap, BorderLayout.WEST);
        shell.add(content, BorderLayout.CENTER);
        shell.add(south, BorderLayout.SOUTH);
        return shell;
    }

    private void showLogin() {
        login.refresh();
        rootCards.show(this, LOGIN);
    }

    // Menyusun sidebar dan layar sesuai peran (wireframe: tiap peran punya menu berbeda)
    private void enter(Role role, SecurityAnalyst analyst) {
        session.start(role, analyst);
        roleLabel.setText("Peran aktif: " + session.roleDisplay());
        sidebar.removeAll();
        navButtons.clear();
        content.removeAll();
        screens.clear();

        switch (role) {
            case REPORTER:
                addScreen("report", "Lapor Insiden", new ReportPanel(ctx, this));
                break;
            case MANAGER:
                addScreen("dashboard", "Dashboard", new DashboardPanel(ctx, session, this));
                addScreen("queue", "Antrean Insiden", new QueuePanel(ctx, session, this));
                addScreen("assign", "Penugasan Analis", new AssignmentPanel(ctx, session, this));
                addScreen("history", "Riwayat Insiden", new HistoryPanel(ctx, session, this));
                break;
            case ANALYST:
                addScreen("handling", "Penanganan Insiden", new HandlingPanel(ctx, session, this));
                addScreen("history", "Riwayat Insiden", new HistoryPanel(ctx, session, this));
                break;
            default:
                addScreen("dashboard", "Dashboard", new DashboardPanel(ctx, session, this));
                addScreen("category", "Kelola Kategori", new CategoryPanel(ctx, this));
                addScreen("history", "Riwayat Insiden", new HistoryPanel(ctx, session, this));
                break;
        }
        sidebar.add(Box.createVerticalGlue());
        status("Siap.", false);
        rootCards.show(this, SHELL);
        navigate(screens.keySet().iterator().next());
        sidebar.revalidate();
        sidebar.repaint();
    }

    private void addScreen(String key, String label, JPanel panel) {
        screens.put(key, (Refreshable) panel);
        content.add(panel, key);
        JButton b = new JButton(label);
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(8, 14, 8, 14));
        b.setOpaque(true);
        b.addActionListener(e -> navigate(key));
        navButtons.put(key, b);
        sidebar.add(b);
        sidebar.add(Box.createVerticalStrut(4));
    }

    @Override
    public void navigate(String screen) {
        Refreshable target = screens.get(screen);
        if (target == null) return;
        target.refresh();
        contentCards.show(content, screen);
        String storageError = ctx.takeStorageError();
        if (storageError != null) status("Peringatan: perubahan belum tersimpan ke berkas. " + storageError, true);
        for (Map.Entry<String, JButton> e : navButtons.entrySet()) {
            boolean on = e.getKey().equals(screen);
            e.getValue().setBackground(on ? Theme.NAVY : Color.WHITE);
            e.getValue().setForeground(on ? Color.WHITE : Theme.TEXT);
            e.getValue().setFont(e.getValue().getFont().deriveFont(on ? Font.BOLD : Font.PLAIN, 13f));
        }
    }

    @Override
    public void status(String message, boolean error) {
        statusBar.setText(message);
        statusBar.setForeground(error ? Theme.RED : Theme.GREEN);
    }

    @Override
    public void reportError(BusinessRuleException e, String dialogTitle) {
        status("Gagal: " + e.getMessage(), true);
        if (e.getRuleCode().equals("VALIDASI")) return;
        JPanel msg = new JPanel();
        msg.setLayout(new BoxLayout(msg, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(dialogTitle);
        title.setForeground(Theme.RED);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 15f));
        msg.add(title);
        msg.add(Box.createVerticalStrut(8));
        for (String line : wrap(e.getRuleCode() + ": " + e.getMessage(), 54)) msg.add(new JLabel(line));
        if (e.getSuggestion() != null) {
            msg.add(Box.createVerticalStrut(8));
            for (String line : wrap("Saran: " + e.getSuggestion(), 54)) {
                JLabel hint = new JLabel(line);
                hint.setForeground(Theme.NAVY);
                hint.setFont(hint.getFont().deriveFont(Font.BOLD));
                msg.add(hint);
            }
        }
        JOptionPane.showMessageDialog(this, msg, dialogTitle, JOptionPane.PLAIN_MESSAGE);
    }

    // Memecah teks per kata menjadi beberapa baris selebar width karakter
    private static List<String> wrap(String text, int width) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (line.length() > 0 && line.length() + 1 + word.length() > width) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (line.length() > 0) line.append(' ');
            line.append(word);
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines;
    }

    @Override
    public String backScreen() {
        switch (session.getRole()) {
            case MANAGER: return "queue";
            case ANALYST: return "handling";
            case AUDITOR: return "dashboard";
            default: return "report";
        }
    }
}
