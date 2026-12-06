package gui;

import java.awt.*;
import java.util.function.Function;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import model.IncidentStatus;
import model.RiskLevel;

// Warna, font, dan komponen kecil yang dipakai bersama semua layar (mengikuti wireframe)
public final class Theme {
    public static final Color NAVY = new Color(0x1E3A5F);
    public static final Color BG = new Color(0xF4F6F8);
    public static final Color BORDER = new Color(0xD9DDE3);
    public static final Color TEXT = new Color(0x1B1F24);
    public static final Color MUTED = new Color(0x6B7280);
    public static final Color GREEN = new Color(0x2E7D32);
    public static final Color RED = new Color(0xD32F2F);
    public static final Color ORANGE = new Color(0xF57C00);
    public static final Color YELLOW = new Color(0xFBC02D);
    public static final Color SELECTED = new Color(0xE3EAF3);
    public static final Color CRITICAL_ROW = new Color(0xFFF1F1);

    private Theme() { }

    public static void install() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) { }
        Font base = new Font("SansSerif", Font.PLAIN, 13);
        for (Object key : UIManager.getLookAndFeelDefaults().keySet().toArray()) {
            if (key.toString().endsWith(".font")) UIManager.put(key, base);
        }
        UIManager.put("ToggleButton.select", BG);
        UIManager.put("OptionPane.messageFont", base);
        UIManager.put("OptionPane.buttonFont", base);
    }

    public static Color riskColor(RiskLevel level) {
        switch (level) {
            case LOW: return GREEN;
            case MEDIUM: return YELLOW;
            case HIGH: return ORANGE;
            default: return RED;
        }
    }

    public static Color statusColor(IncidentStatus status) {
        switch (status) {
            case REPORTED: return new Color(0x757575);
            case TRIAGED: return new Color(0x1976D2);
            case ASSIGNED: return new Color(0x7B1FA2);
            case IN_PROGRESS: return new Color(0x00838F);
            case RESOLVED: return GREEN;
            default: return new Color(0x424242);
        }
    }

    // Renderer sel tidak selalu di-layout oleh Swing sebelum digambar; atur ukuran dan susunannya sendiri
    public static void layoutTree(Component c, int width, int height) {
        c.setSize(width, height);
        relayout(c);
    }

    private static void relayout(Component c) {
        if (c instanceof Container) {
            Container ct = (Container) c;
            ct.doLayout();
            for (Component k : ct.getComponents()) relayout(k);
        }
    }

    // ---------- komponen ----------

    public static JButton primary(String text) { return button(text, NAVY, Color.WHITE, NAVY); }

    public static JButton secondary(String text) { return button(text, Color.WHITE, TEXT, BORDER); }

    private static JButton button(String text, Color bg, Color fg, Color border) {
        JButton b = new JButton(text);
        b.setFont(b.getFont().deriveFont(Font.BOLD, 13f));
        b.setBackground(bg);
        b.setForeground(fg);
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(new LineBorder(border, 1, true), new EmptyBorder(8, 18, 8, 18)));
        return b;
    }

    public static JLabel heading(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 22f));
        l.setForeground(TEXT);
        return l;
    }

    public static JLabel subheading(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 15f));
        l.setForeground(TEXT);
        return l;
    }

    public static JLabel bold(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 13f));
        l.setForeground(TEXT);
        return l;
    }

    public static JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(12f));
        l.setForeground(MUTED);
        return l;
    }

    public static JLabel error(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(12f));
        l.setForeground(RED);
        return l;
    }

    public static JPanel card() {
        JPanel p = new JPanel();
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(new LineBorder(BORDER, 1, true), new EmptyBorder(16, 18, 16, 18)));
        return p;
    }

    public static Border fieldBorder(boolean invalid) {
        return BorderFactory.createCompoundBorder(new LineBorder(invalid ? RED : BORDER, 1, true), new EmptyBorder(6, 8, 6, 8));
    }

    public static JTextField textField() {
        JTextField f = new JTextField();
        f.setBorder(fieldBorder(false));
        return f;
    }

    public static JTextArea textArea(int rows) {
        JTextArea a = new JTextArea(rows, 20);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setBorder(new EmptyBorder(6, 8, 6, 8));
        return a;
    }

    public static JScrollPane framed(Component c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(new LineBorder(BORDER, 1, true));
        sp.getViewport().setBackground(Color.WHITE);
        return sp;
    }

    // Lencana warna berbentuk pil, untuk tingkat risiko dan status
    public static class Badge extends JLabel {
        private Color fill;

        public Badge(String text, Color fill) {
            super(text, SwingConstants.CENTER);
            setFont(getFont().deriveFont(Font.BOLD, 11f));
            setOpaque(false);
            setBorder(new EmptyBorder(3, 10, 3, 10));
            setFill(fill);
        }

        public void setFill(Color fill) {
            this.fill = fill;
            setForeground(fill.equals(YELLOW) ? TEXT : Color.WHITE);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static Badge riskBadge(RiskLevel level) { return new Badge(level.name(), riskColor(level)); }

    public static Badge statusBadge(IncidentStatus status) { return new Badge(status.name(), statusColor(status)); }

    // ---------- tabel ----------

    public static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    public static void styleTable(JTable t) {
        t.setRowHeight(36);
        t.setShowVerticalLines(false);
        t.setGridColor(BORDER);
        t.setSelectionBackground(SELECTED);
        t.setSelectionForeground(TEXT);
        t.setFillsViewportHeight(true);
        t.setIntercellSpacing(new Dimension(0, 1));
        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(h.getPreferredSize().width, 36));
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean sel, boolean foc, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, false, false, row, col);
                l.setBackground(BG);
                l.setForeground(MUTED);
                l.setFont(l.getFont().deriveFont(Font.BOLD, 12f));
                l.setBorder(new EmptyBorder(0, 8, 0, 8));
                return l;
            }
        });
    }

    // Latar baris: terpilih, atau merah muda untuk insiden CRITICAL (kolom risiko), atau putih
    public static Color rowColor(JTable t, int row, boolean selected, int riskColumn) {
        if (selected) return SELECTED;
        if (riskColumn >= 0 && "CRITICAL".equals(String.valueOf(t.getValueAt(row, riskColumn)))) return CRITICAL_ROW;
        return Color.WHITE;
    }

    public static class TextCell extends DefaultTableCellRenderer {
        private final int riskColumn;

        public TextCell(int riskColumn) { this.riskColumn = riskColumn; }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean sel, boolean foc, int row, int col) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, sel, false, row, col);
            l.setBackground(rowColor(table, row, sel, riskColumn));
            l.setForeground(TEXT);
            l.setBorder(new EmptyBorder(0, 8, 0, 8));
            return l;
        }
    }

    // Sel berisi lencana; warna lencana ditentukan fungsi dari teks selnya
    public static class BadgeCell implements TableCellRenderer {
        private final Function<String, Color> colorOf;
        private final int riskColumn;

        public BadgeCell(Function<String, Color> colorOf, int riskColumn) {
            this.colorOf = colorOf;
            this.riskColumn = riskColumn;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean sel, boolean foc, int row, int col) {
            JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
            p.setBackground(rowColor(table, row, sel, riskColumn));
            String text = String.valueOf(value);
            p.add(new Badge(text, colorOf.apply(text)));
            layoutTree(p, table.getColumnModel().getColumn(col).getWidth(), table.getRowHeight(row));
            return p;
        }
    }
}
