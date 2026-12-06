package gui;

import exception.BusinessRuleException;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import model.AnalystStatus;
import model.IncidentReport;
import model.IncidentStatus;
import model.SecurityAnalyst;
import service.AppContext;

// UC-02: penugasan dan pengalihan analis (wireframe halaman 7 dan 8)
public class AssignmentPanel extends JPanel implements Refreshable {
    private static final Color INELIGIBLE_BG = new Color(0xE9EBEE);

    private final AppContext ctx;
    private final Session session;
    private final Navigator nav;
    private final JPanel summary = Theme.card();
    private final DefaultTableModel model = Theme.readOnlyModel("Nama", "Spesialisasi", "Level", "Status", "Beban", "Keterangan");
    private final JTable table = new JTable(model);
    private final JButton assignButton = Theme.primary("Tugaskan");
    private final JLabel modeNote = Theme.muted(" ");
    private final List<SecurityAnalyst> rowAnalysts = new ArrayList<>();
    private final List<String> rowReasons = new ArrayList<>();
    private IncidentReport incident;

    public AssignmentPanel(AppContext ctx, Session session, Navigator nav) {
        this.ctx = ctx;
        this.session = session;
        this.nav = nav;
        setBackground(Theme.BG);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        add(Theme.heading("Penugasan Analis"), BorderLayout.NORTH);

        summary.setLayout(new BoxLayout(summary, BoxLayout.Y_AXIS));
        summary.setPreferredSize(new Dimension(250, 0));

        Theme.styleTable(table);
        table.setRowHeight(46);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setDefaultRenderer(Object.class, new AnalystCell());
        int[] widths = {120, 150, 75, 95, 60, 215};
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        JPanel right = Theme.card();
        right.setLayout(new BorderLayout(0, 10));
        right.add(Theme.subheading("Daftar Analis"), BorderLayout.NORTH);
        right.add(Theme.framed(table), BorderLayout.CENTER);

        JPanel foot = new JPanel(new BorderLayout(0, 8));
        foot.setOpaque(false);
        foot.add(Theme.muted("Insiden Critical hanya dapat ditugaskan ke analis AVAILABLE yang spesialisasinya sesuai atau berlevel SENIOR."), BorderLayout.NORTH);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        JButton cancel = Theme.secondary("Batal");
        cancel.addActionListener(e -> nav.navigate("queue"));
        assignButton.addActionListener(e -> assign());
        buttons.add(modeNote);
        buttons.add(cancel);
        buttons.add(assignButton);
        foot.add(buttons, BorderLayout.SOUTH);
        right.add(foot, BorderLayout.SOUTH);

        JPanel center = new JPanel(new BorderLayout(16, 0));
        center.setOpaque(false);
        center.add(summary, BorderLayout.WEST);
        center.add(right, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);
    }

    private void assign() {
        if (incident == null) return;
        int row = table.getSelectedRow();
        if (row < 0) { nav.status("Pilih analis terlebih dahulu.", true); return; }
        SecurityAnalyst target = rowAnalysts.get(row);
        boolean reassign = incident.getStatus() == IncidentStatus.ASSIGNED || incident.getStatus() == IncidentStatus.IN_PROGRESS;
        try {
            if (reassign) ctx.getAssignmentService().reassignAnalyst(incident.getIncidentId(), target.getAnalystId(), Role.MANAGER.getLabel());
            else ctx.getAssignmentService().assignAnalyst(incident.getIncidentId(), target.getAnalystId(), Role.MANAGER.getLabel());
            nav.status(incident.getIncidentId() + (reassign ? " dialihkan ke " : " ditugaskan ke ") + target.getName() + ".", false);
            nav.navigate("queue");
        } catch (BusinessRuleException e) {
            nav.reportError(e, reassign ? "Pengalihan Ditolak" : "Penugasan Ditolak");
            refresh();
        }
    }

    private void showSummary() {
        summary.removeAll();
        summary.add(Theme.subheading("Ringkasan Insiden"));
        summary.add(Box.createVerticalStrut(12));
        if (incident == null) {
            summary.add(Theme.muted("Belum ada insiden dipilih."));
            summary.add(Theme.muted("Pilih satu insiden dari menu"));
            summary.add(Theme.muted("Antrean Insiden, lalu tekan Tugaskan."));
        } else {
            addPair("ID Insiden", Theme.bold(incident.getIncidentId()));
            addPair("Judul", Theme.bold(incident.getTitle()));
            addPair("Kategori", Theme.bold(incident.getCategory().getName()));
            addPair("Skor Risiko", Theme.bold(String.valueOf(incident.getRiskAssessment().getCurrentScore())));
            addPair("Risiko", Theme.riskBadge(incident.getRiskAssessment().getLevel()));
            addPair("Status", Theme.statusBadge(incident.getStatus()));
            if (incident.getAssignedAnalyst() != null) addPair("Analis saat ini", Theme.bold(incident.getAssignedAnalyst().getName()));
        }
        summary.revalidate();
        summary.repaint();
    }

    private void addPair(String caption, JComponent value) {
        JLabel c = Theme.muted(caption);
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        value.setAlignmentX(Component.LEFT_ALIGNMENT);
        summary.add(c);
        summary.add(Box.createVerticalStrut(2));
        summary.add(value);
        summary.add(Box.createVerticalStrut(10));
    }

    @Override
    public void refresh() {
        incident = null;
        String id = session.getSelectedIncidentId();
        if (id != null) incident = ctx.getIncidents().findById(id).orElse(null);
        showSummary();

        model.setRowCount(0);
        rowAnalysts.clear();
        rowReasons.clear();
        if (incident != null) {
            for (Map.Entry<SecurityAnalyst, String> e : ctx.getAssignmentService().evaluateAnalysts(incident).entrySet()) {
                SecurityAnalyst a = e.getKey();
                rowAnalysts.add(a);
                rowReasons.add(e.getValue());
                model.addRow(new Object[]{a.getName(), a.getSpecialization().getName(), a.getLevel().name(), a.getStatus().name(),
                        a.getActiveIncidentCount() + "/" + SecurityAnalyst.MAX_ACTIVE_INCIDENTS,
                        e.getValue() == null ? "Memenuhi syarat" : e.getValue()});
            }
        }
        IncidentStatus s = incident == null ? null : incident.getStatus();
        boolean reassign = s == IncidentStatus.ASSIGNED || s == IncidentStatus.IN_PROGRESS;
        boolean assignable = s == IncidentStatus.REPORTED || s == IncidentStatus.TRIAGED || reassign;
        assignButton.setText(reassign ? "Alihkan" : "Tugaskan");
        assignButton.setEnabled(assignable);
        modeNote.setText(incident == null ? " " : assignable ? (reassign ? "Insiden sudah punya analis: pilih analis tujuan." : " ")
                : "Insiden " + s + " tidak dapat ditugaskan.");
    }

    // Baris analis yang tidak memenuhi syarat dipudarkan, seperti di wireframe
    private class AnalystCell extends DefaultTableCellRenderer {
        private final JTextArea wrapCell = new JTextArea();

        AnalystCell() {
            wrapCell.setLineWrap(true);
            wrapCell.setWrapStyleWord(true);
            wrapCell.setOpaque(true);
            wrapCell.setBorder(new EmptyBorder(7, 8, 4, 8));
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean sel, boolean foc, int row, int col) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(t, value, sel, false, row, col);
            boolean ok = row < rowReasons.size() && rowReasons.get(row) == null;
            l.setBorder(new EmptyBorder(0, 8, 0, 8));
            l.setBackground(sel ? Theme.SELECTED : ok ? Color.WHITE : INELIGIBLE_BG);
            l.setForeground(ok ? Theme.TEXT : Theme.MUTED);
            l.setFont(l.getFont().deriveFont(col == 0 && ok ? Font.BOLD : Font.PLAIN, 13f));
            if (col == 3) {
                AnalystStatus st = AnalystStatus.valueOf(String.valueOf(value));
                l.setForeground(st == AnalystStatus.AVAILABLE ? (ok ? Theme.GREEN : Theme.MUTED) : st == AnalystStatus.BUSY ? Theme.ORANGE : Theme.MUTED);
            }
            if (col == 5 && ok) l.setForeground(Theme.GREEN);
            if (col == 5) {
                // Keterangan panjang dibungkus per kata tanpa HTML (teks HTML Swing kadang renggang di Windows)
                wrapCell.setText(String.valueOf(value));
                // Teks satu baris diturunkan sedikit agar sejajar vertikal dengan kolom lain
                wrapCell.setBorder(new EmptyBorder(String.valueOf(value).length() <= 22 ? 14 : 7, 8, 4, 8));
                wrapCell.setBackground(l.getBackground());
                wrapCell.setForeground(l.getForeground());
                wrapCell.setFont(l.getFont());
                return wrapCell;
            }
            return l;
        }
    }
}
