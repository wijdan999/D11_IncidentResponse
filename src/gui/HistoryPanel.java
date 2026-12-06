package gui;

import exception.BusinessRuleException;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import model.IncidentReport;
import model.IncidentStatus;
import model.ResolutionHistory;
import service.AppContext;

// KF-07: riwayat penyelesaian dan penutupan insiden (wireframe halaman 12 dan 13)
public class HistoryPanel extends JPanel implements Refreshable {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final AppContext ctx;
    private final Session session;
    private final Navigator nav;
    private final JComboBox<IncidentReport> picker = new JComboBox<>();
    private final JPanel header = Theme.card();
    private final JPanel stepper = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final DefaultTableModel model = Theme.readOnlyModel("Waktu", "Aktor", "Jenis Peristiwa", "Catatan", "Skor Risiko");
    private final JTable table = new JTable(model);
    private final JButton closeButton = Theme.primary("Tutup Insiden");
    private boolean loading = false;
    private IncidentReport current;

    public HistoryPanel(AppContext ctx, Session session, Navigator nav) {
        this.ctx = ctx;
        this.session = session;
        this.nav = nav;
        setBackground(Theme.BG);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(24, 28, 24, 28));

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        titleRow.add(Theme.heading("Riwayat Insiden"), BorderLayout.WEST);
        JPanel pick = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pick.setOpaque(false);
        picker.setPreferredSize(new Dimension(380, 34));
        picker.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean foc) {
                String text = v instanceof IncidentReport ? ((IncidentReport) v).getIncidentId() + " \u2014 " + ((IncidentReport) v).getTitle() : "";
                return super.getListCellRendererComponent(l, text, i, sel, foc);
            }
        });
        pick.add(Theme.bold("Pilih insiden:"));
        pick.add(picker);
        titleRow.add(pick, BorderLayout.EAST);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        stepper.setOpaque(false);
        top.add(titleRow, BorderLayout.NORTH);
        top.add(header, BorderLayout.CENTER);
        top.add(stepper, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        Theme.styleTable(table);
        table.setDefaultRenderer(Object.class, new Theme.TextCell(-1));
        int[] widths = {90, 150, 170, 420, 90};
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setOpaque(false);
        center.add(Theme.subheading("Riwayat Penyelesaian"), BorderLayout.NORTH);
        center.add(Theme.framed(table), BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        JButton back = Theme.secondary(session.getRole() == Role.MANAGER ? "Kembali ke Antrean" : "Kembali");
        back.addActionListener(e -> nav.navigate(nav.backScreen()));
        closeButton.addActionListener(e -> closeIncident());
        buttons.add(back);
        if (session.getRole() == Role.MANAGER) buttons.add(closeButton);
        add(buttons, BorderLayout.SOUTH);

        picker.addActionListener(e -> {
            if (!loading && picker.getSelectedItem() != null) {
                IncidentReport r = (IncidentReport) picker.getSelectedItem();
                session.setSelectedIncidentId(r.getIncidentId());
                show(r);
            }
        });
    }

    private void closeIncident() {
        if (current == null) return;
        try {
            ctx.getIncidentService().closeIncident(current.getIncidentId(), Role.MANAGER.getLabel());
            nav.status("Insiden " + current.getIncidentId() + " ditutup.", false);
        } catch (BusinessRuleException e) {
            nav.reportError(e, "Penutupan Ditolak");
        }
        show(current);
    }

    private void show(IncidentReport r) {
        current = r;
        header.removeAll();
        JPanel line = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        line.setOpaque(false);
        JLabel title = new JLabel(r.getIncidentId() + " \u2014 " + r.getTitle());
        title.setForeground(Theme.NAVY);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        line.add(title);
        line.add(Theme.riskBadge(r.getRiskAssessment().getLevel()));
        line.add(Theme.statusBadge(r.getStatus()));
        JLabel info = Theme.muted("Kategori: " + r.getCategory().getName() + "  |  Skor awal: " + r.getRiskAssessment().getInitialScore()
                + "  |  Skor saat ini: " + r.getRiskAssessment().getCurrentScore()
                + "  |  Analis: " + (r.getAssignedAnalyst() == null ? "-" : r.getAssignedAnalyst().getName()));
        info.setBorder(new EmptyBorder(4, 10, 0, 0));
        line.setAlignmentX(Component.LEFT_ALIGNMENT);
        info.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(line);
        header.add(info);
        header.revalidate();
        header.repaint();

        stepper.removeAll();
        IncidentStatus[] all = IncidentStatus.values();
        for (int i = 0; i < all.length; i++) {
            boolean reached = all[i].ordinal() <= r.getStatus().ordinal();
            JLabel pill = new JLabel(all[i].name(), SwingConstants.CENTER);
            pill.setOpaque(true);
            pill.setFont(pill.getFont().deriveFont(12f));
            pill.setBorder(BorderFactory.createCompoundBorder(new LineBorder(reached ? Theme.NAVY : Theme.BORDER, 1, true), new EmptyBorder(5, 12, 5, 12)));
            if (reached) {
                pill.setBackground(all[i] == IncidentStatus.RESOLVED && r.getStatus() == IncidentStatus.RESOLVED ? Theme.GREEN : Theme.NAVY);
                pill.setForeground(Color.WHITE);
            } else {
                pill.setBackground(Color.WHITE);
                pill.setForeground(Theme.MUTED);
            }
            stepper.add(pill);
            if (i < all.length - 1) stepper.add(Theme.muted(">"));
        }
        stepper.revalidate();
        stepper.repaint();

        model.setRowCount(0);
        for (ResolutionHistory h : r.getHistories()) {
            model.addRow(new Object[]{h.getTimestamp().format(TIME), h.getActor(), h.getEventType().name(), h.getNote(), h.getRiskScoreSnapshot()});
        }
    }

    @Override
    public void refresh() {
        loading = true;
        picker.removeAllItems();
        List<IncidentReport> all = ctx.getIncidents().findAll();
        all.sort(Comparator.comparing(IncidentReport::getIncidentId));
        for (IncidentReport i : all) picker.addItem(i);
        IncidentReport pick = null;
        for (IncidentReport i : all) if (i.getIncidentId().equals(session.getSelectedIncidentId())) pick = i;
        if (pick == null && !all.isEmpty()) pick = all.get(0);
        if (pick != null) picker.setSelectedItem(pick);
        loading = false;
        if (pick != null) show(pick);
    }
}
