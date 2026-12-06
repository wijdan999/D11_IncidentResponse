package gui;

import java.awt.*;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import model.RiskLevel;
import model.ThreatCategory;
import service.AppContext;
import service.ReportService;

// KF-09: ringkasan statistik (wireframe halaman 2)
public class DashboardPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final Navigator nav;
    private final JLabel total = value(Theme.NAVY);
    private final JLabel active = value(Theme.NAVY);
    private final JLabel critical = value(Theme.RED);
    private final JLabel success = value(Theme.GREEN);
    private final BarChart bars = new BarChart();
    private final Donut donut = new Donut();

    public DashboardPanel(AppContext ctx, Session session, Navigator nav) {
        this.ctx = ctx;
        this.nav = nav;
        setBackground(Theme.BG);
        setLayout(new BorderLayout(0, 16));
        setBorder(new EmptyBorder(24, 28, 24, 28));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(Theme.heading("Dashboard Statistik"), BorderLayout.WEST);
        if (session.getRole() == Role.MANAGER) {
            JButton gen = Theme.primary("Bangkitkan Skenario Simulasi");
            gen.addActionListener(e -> generateScenario());
            top.add(gen, BorderLayout.EAST);
        }

        JPanel cards = new JPanel(new GridLayout(1, 4, 16, 0));
        cards.setOpaque(false);
        cards.add(statCard("Total Insiden", total));
        cards.add(statCard("Insiden Aktif", active));
        cards.add(statCard("Insiden Critical", critical));
        cards.add(statCard("Tingkat Keberhasilan", success));

        JPanel charts = new JPanel(new GridLayout(1, 2, 16, 0));
        charts.setOpaque(false);
        charts.add(chartCard("Insiden per Kategori Ancaman", bars));
        charts.add(chartCard("Distribusi Tingkat Risiko", donut));

        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.add(cards, BorderLayout.NORTH);
        body.add(charts, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    private static JLabel value(Color color) {
        JLabel l = new JLabel("0");
        l.setFont(l.getFont().deriveFont(Font.BOLD, 30f));
        l.setForeground(color);
        return l;
    }

    private JPanel statCard(String caption, JLabel value) {
        JPanel c = Theme.card();
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        JLabel cap = Theme.muted(caption);
        cap.setAlignmentX(Component.LEFT_ALIGNMENT);
        value.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.add(cap);
        c.add(Box.createVerticalStrut(4));
        c.add(value);
        return c;
    }

    private JPanel chartCard(String title, JComponent chart) {
        JPanel c = Theme.card();
        c.setLayout(new BorderLayout(0, 12));
        c.add(Theme.subheading(title), BorderLayout.NORTH);
        c.add(chart, BorderLayout.CENTER);
        return c;
    }

    private void generateScenario() {
        try {
            int n = ctx.getScenarioGenerator().generateScenario(3).size();
            nav.status(n + " insiden simulasi dibangkitkan dan masuk antrean.", false);
            refresh();
        } catch (exception.BusinessRuleException e) {
            nav.reportError(e, "Simulasi Gagal");
        }
    }

    @Override
    public void refresh() {
        ReportService rp = ctx.getReportService();
        total.setText(String.valueOf(rp.countTotal()));
        active.setText(String.valueOf(rp.countActive()));
        critical.setText(String.valueOf(rp.countCritical()));
        success.setText(String.format("%.0f%%", rp.calculateSuccessRate()));
        Map<String, Integer> byCategory = new LinkedHashMap<>();
        for (Map.Entry<ThreatCategory, Integer> e : rp.countByCategory().entrySet()) byCategory.put(e.getKey().getName(), e.getValue());
        bars.setData(byCategory);
        donut.setData(rp.countByRiskLevel());
    }

    // Diagram batang horizontal sederhana
    private static class BarChart extends JComponent {
        private Map<String, Integer> data = new LinkedHashMap<>();

        void setData(Map<String, Integer> data) {
            this.data = data;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int max = 1;
            for (int v : data.values()) max = Math.max(max, v);
            int y = 4, w = getWidth();
            for (Map.Entry<String, Integer> e : data.entrySet()) {
                g2.setColor(Theme.TEXT);
                g2.setFont(getFont().deriveFont(Font.PLAIN, 13f));
                g2.drawString(e.getKey(), 0, y + 14);
                g2.setFont(getFont().deriveFont(Font.BOLD, 13f));
                g2.setColor(Theme.NAVY);
                String v = String.valueOf(e.getValue());
                g2.drawString(v, w - g2.getFontMetrics().stringWidth(v), y + 14);
                g2.setColor(Theme.BG);
                g2.fillRoundRect(0, y + 22, w, 14, 14, 14);
                g2.setColor(Theme.NAVY);
                g2.fillRoundRect(0, y + 22, Math.max(e.getValue() == 0 ? 0 : 14, w * e.getValue() / max), 14, 14, 14);
                y += 56;
            }
            g2.dispose();
        }
    }

    // Diagram donat tingkat risiko beserta legenda
    private static class Donut extends JComponent {
        private Map<RiskLevel, Integer> data = new LinkedHashMap<>();

        void setData(Map<RiskLevel, Integer> data) {
            this.data = data;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int total = 0;
            for (int v : data.values()) total += v;
            int d = Math.min(getHeight() - 10, getWidth() / 2 + 20);
            int x = 10, y = (getHeight() - d) / 2;
            if (total == 0) {
                g2.setColor(Theme.BORDER);
                g2.fill(new Ellipse2D.Double(x, y, d, d));
            } else {
                double start = 90;
                for (RiskLevel level : RiskLevel.values()) {
                    int n = data.getOrDefault(level, 0);
                    if (n == 0) continue;
                    double extent = 360.0 * n / total;
                    g2.setColor(Theme.riskColor(level));
                    g2.fill(new Arc2D.Double(x, y, d, d, start, -extent, Arc2D.PIE));
                    start -= extent;
                }
            }
            int hole = (int) (d * 0.56);
            g2.setColor(Color.WHITE);
            g2.fill(new Ellipse2D.Double(x + (d - hole) / 2.0, y + (d - hole) / 2.0, hole, hole));
            g2.setColor(Theme.TEXT);
            g2.setFont(getFont().deriveFont(Font.BOLD, 15f));
            String n = String.valueOf(total);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(n, x + (d - fm.stringWidth(n)) / 2, y + d / 2);
            String s = "Insiden";
            g2.drawString(s, x + (d - fm.stringWidth(s)) / 2, y + d / 2 + fm.getHeight() - 2);

            int lx = x + d + 28, ly = y + d / 2 - 44;
            g2.setFont(getFont().deriveFont(Font.PLAIN, 13f));
            for (RiskLevel level : RiskLevel.values()) {
                g2.setColor(Theme.riskColor(level));
                g2.fillRoundRect(lx, ly, 14, 14, 4, 4);
                g2.setColor(Theme.TEXT);
                String name = level.name().charAt(0) + level.name().substring(1).toLowerCase();
                g2.drawString(name + ": " + data.getOrDefault(level, 0), lx + 22, ly + 12);
                ly += 26;
            }
            g2.dispose();
        }
    }
}
