package gui;

import exception.BusinessRuleException;
import java.awt.*;
import java.util.HashMap;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import model.ActionType;
import model.IncidentReport;
import model.IncidentStatus;
import model.ResponseAction;
import model.RiskLevel;
import model.SecurityAnalyst;
import service.ActionResult;
import service.AppContext;

// UC-03: analis menangani insiden yang ditugaskan (wireframe halaman 10 dan 11)
public class HandlingPanel extends JPanel implements Refreshable {
    private static final String EMPTY = "empty";
    private static final String DETAIL = "detail";

    private final AppContext ctx;
    private final Session session;
    private final Navigator nav;
    private final DefaultListModel<IncidentReport> listModel = new DefaultListModel<>();
    private final JList<IncidentReport> list = new JList<>(listModel);
    private final JLabel loadLabel = Theme.muted("Beban: 0/3");
    private final CardLayout detailCards = new CardLayout();
    private final JPanel detailHolder = new JPanel(detailCards);

    private final JLabel detailTitle = Theme.subheading(" ");
    private final Theme.Badge detailStatus = new Theme.Badge("-", Theme.MUTED);
    private final RiskBar riskBar = new RiskBar();
    private final JLabel banner = new JLabel("Insiden berhasil diselesaikan");
    private final JRadioButton[] radios = new JRadioButton[ActionType.values().length];
    private final JTextArea descArea = Theme.textArea(3);
    private final JScrollPane descScroll = Theme.framed(descArea);
    private final JLabel detailCaption = Theme.muted("Detail Tindakan");
    private final JTextField detailField = Theme.textField();
    private final JButton runButton = Theme.primary("Jalankan Tindakan");
    private final JLabel resultLine = new JLabel(" ");
    private final JLabel resultHint = new JLabel(" ");
    private final Map<String, ActionResult> lastResults = new HashMap<>();
    private boolean loading = false;
    private IncidentReport current;

    public HandlingPanel(AppContext ctx, Session session, Navigator nav) {
        this.ctx = ctx;
        this.session = session;
        this.nav = nav;
        setBackground(Theme.BG);
        setLayout(new BorderLayout(16, 0));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        add(buildList(), BorderLayout.WEST);

        JPanel empty = Theme.card();
        empty.setLayout(new GridBagLayout());
        empty.add(Theme.muted("Belum ada insiden yang ditugaskan kepada Anda."));
        detailHolder.setOpaque(false);
        detailHolder.add(empty, EMPTY);
        detailHolder.add(buildDetail(), DETAIL);
        add(detailHolder, BorderLayout.CENTER);
    }

    private JPanel buildList() {
        JPanel p = Theme.card();
        p.setLayout(new BorderLayout(0, 10));
        p.setPreferredSize(new Dimension(300, 0));
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(Theme.subheading("Insiden Saya"), BorderLayout.WEST);
        head.add(loadLabel, BorderLayout.EAST);
        p.add(head, BorderLayout.NORTH);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFixedCellHeight(86);
        list.setCellRenderer((l, inc, idx, sel, foc) -> {
            JPanel c = new JPanel();
            c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
            c.setBackground(sel ? Theme.BG : Color.WHITE);
            c.setBorder(BorderFactory.createCompoundBorder(new EmptyBorder(3, 0, 3, 0),
                    BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(sel ? Theme.NAVY : Theme.BORDER, sel ? 2 : 1, true), new EmptyBorder(8, 12, 8, 12))));
            JLabel id = new JLabel(inc.getIncidentId());
            id.setForeground(Theme.NAVY);
            id.setFont(id.getFont().deriveFont(Font.BOLD, 13f));
            JLabel title = new JLabel(inc.getTitle());
            JPanel badges = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            badges.setOpaque(false);
            badges.add(Theme.riskBadge(inc.getRiskAssessment().getLevel()));
            badges.add(Theme.statusBadge(inc.getStatus()));
            for (JComponent x : new JComponent[]{id, title, badges}) x.setAlignmentX(Component.LEFT_ALIGNMENT);
            c.add(id);
            c.add(title);
            c.add(Box.createVerticalStrut(4));
            c.add(badges);
            Theme.layoutTree(c, Math.max(l.getWidth(), 260), l.getFixedCellHeight());
            return c;
        });
        list.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !loading && list.getSelectedValue() != null) {
                session.setSelectedIncidentId(list.getSelectedValue().getIncidentId());
                show(list.getSelectedValue());
            }
        });
        p.add(Theme.framed(list), BorderLayout.CENTER);
        return p;
    }

    private JPanel buildDetail() {
        JPanel p = Theme.card();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(detailTitle, BorderLayout.WEST);
        JPanel st = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        st.setOpaque(false);
        st.add(detailStatus);
        head.add(st, BorderLayout.EAST);

        banner.setOpaque(true);
        banner.setBackground(Theme.GREEN);
        banner.setForeground(Color.WHITE);
        banner.setFont(banner.getFont().deriveFont(Font.BOLD, 13f));
        banner.setBorder(new EmptyBorder(9, 14, 9, 14));

        JPanel radioRow = new JPanel(new GridLayout(1, 3, 12, 0));
        radioRow.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        String[] captions = {"Membatasi penyebaran ancaman", "Menghapus akar penyebab", "Memulihkan layanan"};
        String[] names = {"Containment", "Eradication", "Recovery"};
        for (int i = 0; i < radios.length; i++) {
            radios[i] = new JRadioButton(names[i]);
            radios[i].setFont(radios[i].getFont().deriveFont(Font.BOLD, 13f));
            radios[i].setOpaque(false);
            radios[i].setFocusPainted(false);
            final int idx = i;
            radios[i].addActionListener(e -> updateCaption(idx));
            group.add(radios[i]);
            JPanel col = new JPanel();
            col.setOpaque(false);
            col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
            JLabel cap = Theme.muted(captions[i]);
            cap.setBorder(new EmptyBorder(0, 24, 0, 0));
            radios[i].setAlignmentX(Component.LEFT_ALIGNMENT);
            cap.setAlignmentX(Component.LEFT_ALIGNMENT);
            col.add(radios[i]);
            col.add(cap);
            radioRow.add(col);
        }
        radios[0].setSelected(true);

        runButton.addActionListener(e -> execute());

        JPanel result = new JPanel(new GridLayout(3, 1, 0, 2));
        result.setBackground(Theme.BG);
        result.setBorder(BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(Theme.BORDER, 1, true), new EmptyBorder(10, 14, 10, 14)));
        resultLine.setFont(resultLine.getFont().deriveFont(11.5f));
        resultHint.setFont(resultHint.getFont().deriveFont(12f));
        result.add(Theme.bold("Hasil Tindakan Terakhir"));
        result.add(resultLine);
        result.add(resultHint);

        JLabel typeCaption = Theme.bold("Jenis Tindakan");
        JLabel descCaption = Theme.bold("Deskripsi Langkah Mitigasi *");
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        btnRow.setOpaque(false);
        btnRow.add(runButton);

        Component[] parts = {head, Box.createVerticalStrut(10), riskBar, Box.createVerticalStrut(10), banner, Box.createVerticalStrut(10),
                typeCaption, Box.createVerticalStrut(6), radioRow, Box.createVerticalStrut(12), descCaption, Box.createVerticalStrut(4),
                descScroll, Box.createVerticalStrut(10), detailCaption, Box.createVerticalStrut(4), detailField, Box.createVerticalStrut(12),
                btnRow, Box.createVerticalStrut(14), result};
        for (Component c : parts) {
            JComponent jc = (JComponent) c;
            jc.setAlignmentX(Component.LEFT_ALIGNMENT);
            // Tinggi dibatasi sebesar tinggi aslinya agar komponen tidak meregang mengisi sisa ruang kartu
            if (!(c instanceof Box.Filler)) jc.setMaximumSize(new Dimension(Integer.MAX_VALUE, jc.getPreferredSize().height));
            p.add(c);
        }
        result.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
        p.add(Box.createVerticalGlue());
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        riskBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        descScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        detailField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        return p;
    }

    private void updateCaption(int idx) {
        String[] c = {"Detail Tindakan (Target isolasi)", "Detail Tindakan (Artefak yang dihapus)", "Detail Tindakan (Sumber pemulihan)"};
        detailCaption.setText(c[idx]);
    }

    private ActionType selectedType() {
        for (int i = 0; i < radios.length; i++) if (radios[i].isSelected()) return ActionType.values()[i];
        return ActionType.CONTAINMENT;
    }

    private void execute() {
        if (current == null) return;
        if (descArea.getText().isBlank()) {
            descScroll.setBorder(new javax.swing.border.LineBorder(Theme.RED, 1, true));
            nav.reportError(new BusinessRuleException("VALIDASI", "Deskripsi langkah mitigasi wajib diisi"), "");
            return;
        }
        String incidentId = current.getIncidentId();
        String analystId = session.getAnalyst().getAnalystId();
        try {
            // Langkah b UC-03: insiden ASSIGNED otomatis menjadi IN_PROGRESS saat tindakan pertama dijalankan
            if (current.getStatus() == IncidentStatus.ASSIGNED) ctx.getResponseService().startHandling(incidentId, analystId);
            ActionResult res = ctx.getResponseService().executeAction(incidentId, analystId, selectedType(), descArea.getText(), detailField.getText());
            lastResults.put(incidentId, res);
            descArea.setText("");
            detailField.setText("");
            nav.status(res.isResolved() ? "Insiden " + incidentId + " diselesaikan." : "Tindakan " + res.getActionType() + " dijalankan pada " + incidentId + ".", false);
        } catch (BusinessRuleException e) {
            nav.reportError(e, "Tindakan Ditolak");
        }
        refresh();
    }

    private void show(IncidentReport r) {
        current = r;
        detailTitle.setText(r.getIncidentId() + " \u2014 " + r.getTitle() + " (" + r.getCategory().getName() + ")");
        detailStatus.setText(r.getStatus().name());
        detailStatus.setFill(Theme.statusColor(r.getStatus()));
        riskBar.set(r);
        boolean open = r.getStatus() == IncidentStatus.ASSIGNED || r.getStatus() == IncidentStatus.IN_PROGRESS;
        banner.setVisible(!open);
        banner.setText(r.getStatus() == IncidentStatus.CLOSED ? "Insiden sudah ditutup" : "Insiden berhasil diselesaikan");
        for (JRadioButton b : radios) b.setEnabled(open);
        descArea.setEnabled(open);
        descArea.setBackground(open ? Color.WHITE : Theme.BG);
        detailField.setEnabled(open);
        runButton.setEnabled(open);
        descScroll.setBorder(new javax.swing.border.LineBorder(Theme.BORDER, 1, true));

        ActionResult res = lastResults.get(r.getIncidentId());
        if (res != null) {
            resultLine.setText(res.toString());
            resultLine.setForeground(res.isResolved() ? Theme.GREEN : Theme.TEXT);
            resultHint.setText(res.getMessage());
            resultHint.setForeground(res.isResolved() ? Theme.GREEN : Theme.ORANGE);
        } else if (!r.getActions().isEmpty()) {
            ResponseAction last = r.getActions().get(r.getActions().size() - 1);
            resultLine.setText("Tindakan: " + last.getActionType() + " | Poin penurunan: " + last.getReductionPoints());
            resultLine.setForeground(Theme.TEXT);
            resultHint.setText(" ");
        } else {
            resultLine.setText("Belum ada tindakan yang dijalankan.");
            resultLine.setForeground(Theme.MUTED);
            resultHint.setText(" ");
        }
        detailCards.show(detailHolder, DETAIL);
    }

    @Override
    public void refresh() {
        SecurityAnalyst me = session.getAnalyst();
        loading = true;
        listModel.clear();
        try {
            for (IncidentReport i : ctx.getResponseService().getIncidentsOf(me.getAnalystId())) listModel.addElement(i);
        } catch (BusinessRuleException e) {
            nav.reportError(e, "Gagal Memuat");
        }
        loadLabel.setText("Beban: " + me.getActiveIncidentCount() + "/" + SecurityAnalyst.MAX_ACTIVE_INCIDENTS);
        int select = -1;
        for (int i = 0; i < listModel.size(); i++) {
            if (listModel.get(i).getIncidentId().equals(session.getSelectedIncidentId())) select = i;
        }
        if (select < 0 && !listModel.isEmpty()) select = 0;
        loading = false;
        if (select >= 0) {
            list.setSelectedIndex(select);
            session.setSelectedIncidentId(listModel.get(select).getIncidentId());
            show(listModel.get(select));
        } else {
            current = null;
            detailCards.show(detailHolder, EMPTY);
        }
    }

    // Bilah progres: skor saat ini dibanding skor awal, dengan penanda ambang aman
    private static class RiskBar extends JComponent {
        private int initial = 1, now = 0;
        private RiskLevel level = RiskLevel.LOW;

        void set(IncidentReport r) {
            initial = Math.max(1, r.getRiskAssessment().getInitialScore());
            now = r.getRiskAssessment().getCurrentScore();
            level = r.getRiskAssessment().getLevel();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() { return new Dimension(400, 62); }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setColor(Theme.BG);
            g2.fillRoundRect(0, 0, w, h, 10, 10);
            int pad = 14, bw = w - pad * 2;
            g2.setFont(getFont().deriveFont(Font.PLAIN, 12f));
            g2.setColor(Theme.MUTED);
            g2.drawString("Progres Risiko (Skor awal: " + initial + " | Ambang aman: " + model.RiskAssessment.SAFE_THRESHOLD + ")", pad, 20);
            Color c = Theme.riskColor(level);
            Color text = c.equals(Theme.YELLOW) ? Theme.ORANGE : c;
            g2.setFont(getFont().deriveFont(Font.BOLD, 13f));
            g2.setColor(text);
            String s = "Skor saat ini: " + now + " (" + level + ")";
            g2.drawString(s, w - pad - g2.getFontMetrics().stringWidth(s), 20);
            g2.setColor(new Color(0xDDE0E4));
            g2.fillRoundRect(pad, 32, bw, 12, 12, 12);
            g2.setColor(c);
            g2.fillRoundRect(pad, 32, Math.max(now == 0 ? 0 : 12, Math.min(bw, bw * now / initial)), 12, 12, 12);
            int mx = pad + Math.min(bw, bw * model.RiskAssessment.SAFE_THRESHOLD / initial);
            g2.setColor(new Color(0x1B5E20));
            g2.fillRect(mx - 1, 29, 3, 18);
            g2.dispose();
        }
    }
}
