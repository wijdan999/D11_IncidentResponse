package gui;

import exception.BusinessRuleException;
import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import model.IncidentReport;
import model.RiskAssessment;
import model.ThreatCategory;
import service.AppContext;

// UC-01: Lapor / simulasi insiden baru (wireframe halaman 4 sampai 6)
public class ReportPanel extends JPanel implements Refreshable {
    private static final String REPORTER_NAME = "Pelapor / SIEM";

    private final AppContext ctx;
    private final Navigator nav;
    private final JTextField titleField = Theme.textField();
    private final JTextArea descArea = Theme.textArea(4);
    private final JScrollPane descScroll = Theme.framed(descArea);
    private final JComboBox<ThreatCategory> categoryBox = new JComboBox<>();
    private final JSpinner impactSpinner = new JSpinner(new SpinnerNumberModel(3, 0, 99, 1));
    private final JSpinner likelihoodSpinner = new JSpinner(new SpinnerNumberModel(3, 0, 99, 1));
    private final JLabel titleErr = Theme.error(" ");
    private final JLabel descErr = Theme.error(" ");
    private final JLabel impactErr = Theme.error(" ");
    private final JLabel likelihoodErr = Theme.error(" ");
    private final JLabel scoreLabel = new JLabel("Skor: -");
    private final Theme.Badge levelBadge = new Theme.Badge("-", Theme.MUTED);
    private boolean loading = false;

    public ReportPanel(AppContext ctx, Navigator nav) {
        this.ctx = ctx;
        this.nav = nav;
        setBackground(Theme.BG);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(24, 28, 24, 28));
        add(Theme.heading("Lapor / Simulasi Insiden Baru"), BorderLayout.NORTH);

        JPanel form = Theme.card();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(label("Judul Insiden *"));
        form.add(titleField);
        form.add(titleErr);
        form.add(Box.createVerticalStrut(6));
        form.add(label("Deskripsi *"));
        form.add(descScroll);
        form.add(descErr);
        form.add(Box.createVerticalStrut(6));

        JPanel row = new JPanel(new GridLayout(1, 3, 16, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(column("Kategori Ancaman *", categoryBox, new JLabel(" ")));
        row.add(column("Impact (1-5) *", impactSpinner, impactErr));
        row.add(column("Likelihood (1-5) *", likelihoodSpinner, likelihoodErr));
        form.add(row);
        form.add(Box.createVerticalStrut(8));
        form.add(buildPreview());
        form.add(Box.createVerticalStrut(14));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttons.setOpaque(false);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton send = Theme.primary("Kirim Laporan");
        JButton reset = Theme.secondary("Reset");
        JButton generate = Theme.secondary("Generate Simulasi Insiden");
        send.addActionListener(e -> submit());
        reset.addActionListener(e -> resetForm());
        generate.addActionListener(e -> generate());
        buttons.add(send);
        buttons.add(Box.createHorizontalStrut(10));
        buttons.add(reset);
        buttons.add(Box.createHorizontalStrut(10));
        buttons.add(generate);
        form.add(buttons);

        for (Component c : form.getComponents()) ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
        titleField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        descScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        categoryBox.setPreferredSize(new Dimension(180, 34));

        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.setBorder(new EmptyBorder(16, 0, 0, 0));
        JPanel left = new JPanel(new BorderLayout());
        left.setOpaque(false);
        left.setPreferredSize(new Dimension(820, 0));
        left.add(form, BorderLayout.NORTH);
        holder.add(left, BorderLayout.WEST);
        add(holder, BorderLayout.CENTER);

        impactErr.setPreferredSize(new Dimension(180, 18));
        likelihoodErr.setPreferredSize(new Dimension(180, 18));
        categoryBox.addActionListener(e -> updatePreview());
        impactSpinner.addChangeListener(e -> updatePreview());
        likelihoodSpinner.addChangeListener(e -> updatePreview());
    }

    private JLabel label(String text) {
        JLabel l = Theme.bold(text);
        l.setBorder(new EmptyBorder(0, 0, 4, 0));
        return l;
    }

    private JPanel column(String caption, JComponent field, JLabel err) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel l = label(caption);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        err.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(l);
        p.add(field);
        p.add(err);
        return p;
    }

    private JPanel buildPreview() {
        JPanel box = new JPanel();
        box.setBackground(Theme.BG);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBorder(BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(Theme.BORDER, 1, true), new EmptyBorder(10, 14, 10, 14)));
        JPanel line = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        line.setOpaque(false);
        line.setAlignmentX(Component.LEFT_ALIGNMENT);
        scoreLabel.setFont(scoreLabel.getFont().deriveFont(Font.BOLD, 18f));
        line.add(Theme.bold("Pratinjau Risiko:"));
        line.add(scoreLabel);
        line.add(levelBadge);
        JLabel formula = Theme.muted("Skor = Impact x Likelihood x Bobot kategori");
        formula.setAlignmentX(Component.LEFT_ALIGNMENT);
        box.add(line);
        box.add(Box.createVerticalStrut(4));
        box.add(formula);
        return box;
    }

    private void updatePreview() {
        if (loading) return;
        ThreatCategory category = (ThreatCategory) categoryBox.getSelectedItem();
        try {
            if (category == null) throw new BusinessRuleException("VALIDASI", "Kategori belum dipilih");
            RiskAssessment ra = ctx.getIncidentService().previewRisk(category,
                    (Integer) impactSpinner.getValue(), (Integer) likelihoodSpinner.getValue());
            Color c = Theme.riskColor(ra.getLevel());
            scoreLabel.setText("Skor: " + ra.getInitialScore());
            scoreLabel.setForeground(c.equals(Theme.YELLOW) ? Theme.ORANGE : c);
            levelBadge.setText(ra.getLevel().name());
            levelBadge.setFill(c);
            levelBadge.setVisible(true);
        } catch (BusinessRuleException e) {
            scoreLabel.setText("Skor: -");
            scoreLabel.setForeground(Theme.MUTED);
            levelBadge.setVisible(false);
        }
    }

    private boolean validateForm() {
        boolean titleBad = titleField.getText().isBlank();
        titleErr.setText(titleBad ? "Judul wajib diisi" : " ");
        titleField.setBorder(Theme.fieldBorder(titleBad));
        boolean descBad = descArea.getText().isBlank();
        descErr.setText(descBad ? "Deskripsi wajib diisi" : " ");
        descScroll.setBorder(new javax.swing.border.LineBorder(descBad ? Theme.RED : Theme.BORDER, 1, true));
        boolean impactBad = outOfRange(impactSpinner);
        impactErr.setText(impactBad ? "Skor harus 1 sampai 5" : " ");
        boolean likelihoodBad = outOfRange(likelihoodSpinner);
        likelihoodErr.setText(likelihoodBad ? "Skor harus 1 sampai 5" : " ");
        return !(titleBad || descBad || impactBad || likelihoodBad);
    }

    private boolean outOfRange(JSpinner s) {
        int v = (Integer) s.getValue();
        return v < 1 || v > 5;
    }

    private void submit() {
        if (!validateForm()) {
            nav.status("Gagal: periksa kembali isian Anda.", true);
            return;
        }
        ThreatCategory category = (ThreatCategory) categoryBox.getSelectedItem();
        try {
            IncidentReport r = ctx.getIncidentService().createIncident(titleField.getText(), descArea.getText(),
                    category == null ? null : category.getCategoryId(),
                    (Integer) impactSpinner.getValue(), (Integer) likelihoodSpinner.getValue(), REPORTER_NAME);
            showSuccess(r);
            nav.status("Laporan " + r.getIncidentId() + " berhasil dikirim.", false);
            resetForm();
        } catch (BusinessRuleException e) {
            nav.reportError(e, "Laporan Ditolak");
        }
    }

    private void generate() {
        try {
            IncidentReport r = ctx.getScenarioGenerator().generateRandomIncident();
            showSuccess(r);
            nav.status("Insiden simulasi " + r.getIncidentId() + " dibangkitkan: " + r.getTitle() + ".", false);
        } catch (BusinessRuleException e) {
            nav.reportError(e, "Simulasi Gagal");
        }
    }

    private void showSuccess(IncidentReport r) {
        JPanel p = new JPanel(new GridLayout(0, 1, 0, 6));
        JLabel head = new JLabel("Laporan Berhasil Dikirim");
        head.setForeground(Theme.GREEN);
        head.setFont(head.getFont().deriveFont(Font.BOLD, 15f));
        JPanel risk = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        risk.add(new JLabel("Tingkat Risiko:"));
        risk.add(Theme.riskBadge(r.getRiskAssessment().getLevel()));
        JPanel status = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        status.add(new JLabel("Status:"));
        status.add(Theme.statusBadge(r.getStatus()));
        p.add(head);
        p.add(Theme.bold("ID Insiden: " + r.getIncidentId()));
        p.add(new JLabel(r.getTitle() + " (skor " + r.getRiskAssessment().getInitialScore() + ")"));
        p.add(risk);
        p.add(status);
        JOptionPane.showMessageDialog(this, p, "Laporan Berhasil Dikirim", JOptionPane.PLAIN_MESSAGE);
    }

    private void resetForm() {
        titleField.setText("");
        descArea.setText("");
        impactSpinner.setValue(3);
        likelihoodSpinner.setValue(3);
        titleField.setBorder(Theme.fieldBorder(false));
        descScroll.setBorder(new javax.swing.border.LineBorder(Theme.BORDER, 1, true));
        for (JLabel l : new JLabel[]{titleErr, descErr, impactErr, likelihoodErr}) l.setText(" ");
        updatePreview();
    }

    @Override
    public void refresh() {
        loading = true;
        ThreatCategory keep = (ThreatCategory) categoryBox.getSelectedItem();
        categoryBox.removeAllItems();
        for (ThreatCategory c : ctx.getCategoryService().getAll()) categoryBox.addItem(c);
        if (keep != null) categoryBox.setSelectedItem(keep);
        loading = false;
        updatePreview();
    }
}
