package gui;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import model.IncidentReport;
import model.IncidentStatus;
import model.RiskLevel;
import model.ThreatCategory;
import service.AppContext;

// KF-04: antrean insiden berurutan prioritas (wireframe halaman 3)
public class QueuePanel extends JPanel implements Refreshable {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.forLanguageTag("id-ID"));
    private static final int COL_ID = 0, COL_RISK = 4, COL_STATUS = 5;

    private final AppContext ctx;
    private final Session session;
    private final Navigator nav;
    private final JTextField search = new JTextField() {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty() && !isFocusOwner()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(Theme.MUTED);
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString("Cari insiden...", getInsets().left, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        }
    };
    private final JComboBox<String> statusBox = new JComboBox<>();
    private final JComboBox<String> riskBox = new JComboBox<>();
    private final JComboBox<String> categoryBox = new JComboBox<>();
    private final DefaultTableModel model = Theme.readOnlyModel("ID", "Judul", "Kategori", "Skor", "Risiko", "Status", "Waktu Lapor", "Analis");
    private final JTable table = new JTable(model);
    private boolean loading = false;

    public QueuePanel(AppContext ctx, Session session, Navigator nav) {
        this.ctx = ctx;
        this.session = session;
        this.nav = nav;
        setBackground(Theme.BG);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(24, 28, 24, 28));

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(Theme.heading("Antrean Insiden"), BorderLayout.NORTH);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filters.setOpaque(false);
        search.setBorder(Theme.fieldBorder(false));
        search.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent e) { search.repaint(); }
            public void focusLost(java.awt.event.FocusEvent e) { search.repaint(); }
        });
        search.setPreferredSize(new Dimension(230, 34));
        search.setToolTipText("Cari berdasarkan ID atau judul insiden");
        filters.add(search);
        for (JComboBox<String> b : java.util.List.of(statusBox, riskBox, categoryBox)) {
            b.setPreferredSize(new Dimension(170, 34));
            filters.add(b);
        }
        top.add(filters, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        Theme.styleTable(table);
        table.setDefaultRenderer(Object.class, new Theme.TextCell(COL_RISK));
        table.getColumnModel().getColumn(COL_RISK).setCellRenderer(new Theme.BadgeCell(t -> Theme.riskColor(RiskLevel.valueOf(t)), COL_RISK));
        table.getColumnModel().getColumn(COL_STATUS).setCellRenderer(new Theme.BadgeCell(t -> Theme.statusColor(IncidentStatus.valueOf(t)), COL_RISK));
        int[] widths = {115, 240, 175, 50, 100, 125, 155, 115};
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) openDetail();
            }
        });
        add(Theme.framed(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.add(Theme.muted("Urutan: risiko tertinggi, lalu waktu paling awal"), BorderLayout.WEST);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        JButton detail = Theme.secondary("Lihat Detail");
        JButton assign = Theme.primary("Tugaskan");
        detail.addActionListener(e -> openDetail());
        assign.addActionListener(e -> openAssignment());
        buttons.add(detail);
        buttons.add(assign);
        bottom.add(buttons, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);

        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { reload(); }
            public void removeUpdate(DocumentEvent e) { reload(); }
            public void changedUpdate(DocumentEvent e) { reload(); }
        });
        for (JComboBox<String> b : java.util.List.of(statusBox, riskBox, categoryBox)) b.addActionListener(e -> reload());
    }

    private String selectedId() {
        int row = table.getSelectedRow();
        return row < 0 ? null : String.valueOf(model.getValueAt(row, COL_ID));
    }

    private void openDetail() {
        String id = selectedId();
        if (id == null) { nav.status("Pilih insiden terlebih dahulu.", true); return; }
        session.setSelectedIncidentId(id);
        nav.navigate("history");
    }

    private void openAssignment() {
        String id = selectedId();
        if (id == null) { nav.status("Pilih insiden terlebih dahulu.", true); return; }
        session.setSelectedIncidentId(id);
        nav.navigate("assign");
    }

    private static String filterValue(JComboBox<String> box) {
        String sel = (String) box.getSelectedItem();
        if (sel == null) return null;
        String v = sel.substring(sel.indexOf(": ") + 2);
        return v.equals("Semua") ? null : v;
    }

    private void fillFilters() {
        loading = true;
        String keepStatus = (String) statusBox.getSelectedItem();
        String keepRisk = (String) riskBox.getSelectedItem();
        String keepCategory = (String) categoryBox.getSelectedItem();
        statusBox.removeAllItems();
        statusBox.addItem("Status: Semua");
        for (IncidentStatus s : IncidentStatus.values()) statusBox.addItem("Status: " + s);
        riskBox.removeAllItems();
        riskBox.addItem("Risiko: Semua");
        for (RiskLevel l : RiskLevel.values()) riskBox.addItem("Risiko: " + l);
        categoryBox.removeAllItems();
        categoryBox.addItem("Kategori: Semua");
        for (ThreatCategory c : ctx.getCategoryService().getAll()) categoryBox.addItem("Kategori: " + c.getName());
        if (keepStatus != null) statusBox.setSelectedItem(keepStatus);
        if (keepRisk != null) riskBox.setSelectedItem(keepRisk);
        if (keepCategory != null) categoryBox.setSelectedItem(keepCategory);
        loading = false;
    }

    private void reload() {
        if (loading) return;
        String keepId = selectedId() != null ? selectedId() : session.getSelectedIncidentId();
        String st = filterValue(statusBox), rk = filterValue(riskBox), cat = filterValue(categoryBox);
        ThreatCategory category = cat == null ? null : ctx.getCategories().findByName(cat).orElse(null);
        List<IncidentReport> rows = ctx.getIncidentService().search(search.getText(),
                st == null ? null : IncidentStatus.valueOf(st), rk == null ? null : RiskLevel.valueOf(rk), category);
        model.setRowCount(0);
        int select = -1;
        for (IncidentReport i : rows) {
            if (i.getIncidentId().equals(keepId)) select = model.getRowCount();
            model.addRow(new Object[]{i.getIncidentId(), i.getTitle(), i.getCategory().getName(), i.getRiskAssessment().getCurrentScore(),
                    i.getRiskAssessment().getLevel().name(), i.getStatus().name(), i.getReportedAt().format(TIME),
                    i.getAssignedAnalyst() == null ? "-" : i.getAssignedAnalyst().getName()});
        }
        if (select >= 0) table.setRowSelectionInterval(select, select);
    }

    @Override
    public void refresh() {
        fillFilters();
        reload();
    }
}
