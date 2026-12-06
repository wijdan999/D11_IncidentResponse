package gui;

import exception.BusinessRuleException;
import java.awt.*;
import java.util.List;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import model.ThreatCategory;
import service.AppContext;

// KF-02: Auditor/Admin mengelola kategori ancaman dan bobot dasarnya (wireframe halaman 9)
public class CategoryPanel extends JPanel implements Refreshable {
    private static final Locale ID = Locale.forLanguageTag("id-ID");

    private final AppContext ctx;
    private final Navigator nav;
    private final DefaultTableModel model = Theme.readOnlyModel("ID", "Nama", "Deskripsi", "Bobot Dasar");
    private final JTable table = new JTable(model);
    private final JLabel formTitle = Theme.subheading("Tambah Kategori Baru");
    private final JTextField nameField = Theme.textField();
    private final JTextArea descArea = Theme.textArea(3);
    private final JSpinner weightSpinner = new JSpinner(new SpinnerNumberModel(1.0, ThreatCategory.MIN_WEIGHT, ThreatCategory.MAX_WEIGHT, 0.1));
    private List<ThreatCategory> rows;
    private ThreatCategory editing;
    private boolean loading = false;

    public CategoryPanel(AppContext ctx, Navigator nav) {
        this.ctx = ctx;
        this.nav = nav;
        setBackground(Theme.BG);
        setLayout(new BorderLayout(0, 14));
        setBorder(new EmptyBorder(24, 28, 24, 28));
        add(Theme.heading("Kelola Kategori Ancaman"), BorderLayout.NORTH);

        Theme.styleTable(table);
        table.setDefaultRenderer(Object.class, new Theme.TextCell(-1));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        int[] widths = {80, 160, 290, 90};
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !loading && table.getSelectedRow() >= 0) edit(rows.get(table.getSelectedRow()));
        });

        JPanel form = Theme.card();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        JScrollPane descScroll = Theme.framed(descArea);
        JButton save = Theme.primary("Simpan");
        JButton cancel = Theme.secondary("Batal");
        JButton add = Theme.secondary("Tambah Kategori Baru");
        save.addActionListener(e -> save());
        cancel.addActionListener(e -> { if (editing != null) edit(editing); else startNew(); });
        add.addActionListener(e -> startNew());
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        row.add(save);
        row.add(Box.createHorizontalStrut(10));
        row.add(cancel);
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row2.setOpaque(false);
        row2.add(add);
        Component[] parts = {formTitle, Box.createVerticalStrut(12), Theme.bold("Nama *"), Box.createVerticalStrut(4), nameField,
                Box.createVerticalStrut(10), Theme.bold("Deskripsi"), Box.createVerticalStrut(4), descScroll, Box.createVerticalStrut(10),
                Theme.bold("Bobot Dasar * (0,5 - 2,0, step 0,1)"), Box.createVerticalStrut(4), weightSpinner, Box.createVerticalStrut(14), row,
                Box.createVerticalStrut(10), row2};
        for (Component c : parts) {
            ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
            form.add(c);
        }
        nameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        descScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        weightSpinner.setMaximumSize(new Dimension(110, 34));
        weightSpinner.setEditor(new JSpinner.NumberEditor(weightSpinner, "0.0"));

        JPanel center = new JPanel(new BorderLayout(16, 0));
        center.setOpaque(false);
        center.add(Theme.framed(table), BorderLayout.CENTER);
        JPanel formHolder = new JPanel(new BorderLayout());
        formHolder.setOpaque(false);
        formHolder.add(form, BorderLayout.NORTH);
        formHolder.setPreferredSize(new Dimension(380, 0));
        center.add(formHolder, BorderLayout.EAST);
        add(center, BorderLayout.CENTER);
        startNew();
    }

    private void edit(ThreatCategory c) {
        editing = c;
        formTitle.setText("Ubah Kategori");
        nameField.setText(c.getName());
        descArea.setText(c.getDescription());
        weightSpinner.setValue(c.getBaseWeight());
        nameField.setBorder(Theme.fieldBorder(false));
    }

    private void startNew() {
        editing = null;
        loading = true;
        table.clearSelection();
        loading = false;
        formTitle.setText("Tambah Kategori Baru");
        nameField.setText("");
        descArea.setText("");
        weightSpinner.setValue(1.0);
        nameField.setBorder(Theme.fieldBorder(false));
    }

    private void save() {
        double weight = Math.round(((Number) weightSpinner.getValue()).doubleValue() * 10) / 10.0;
        try {
            ThreatCategory saved = editing == null
                    ? ctx.getCategoryService().createCategory(nameField.getText(), descArea.getText(), weight)
                    : ctx.getCategoryService().updateCategory(editing.getCategoryId(), nameField.getText(), descArea.getText(), weight);
            nav.status("Kategori " + saved.getName() + (editing == null ? " ditambahkan." : " diperbarui."), false);
            editing = saved;
            refresh();
        } catch (BusinessRuleException e) {
            nameField.setBorder(Theme.fieldBorder(e.getMessage().toLowerCase().contains("nama")));
            nav.reportError(e, "Kategori Ditolak");
        }
    }

    @Override
    public void refresh() {
        loading = true;
        rows = ctx.getCategoryService().getAll();
        model.setRowCount(0);
        int select = -1;
        for (int i = 0; i < rows.size(); i++) {
            ThreatCategory c = rows.get(i);
            if (c == editing) select = i;
            model.addRow(new Object[]{c.getCategoryId(), c.getName(), c.getDescription(), String.format(ID, "%.1f", c.getBaseWeight())});
        }
        if (select >= 0) table.setRowSelectionInterval(select, select);
        loading = false;
        if (select >= 0) edit(rows.get(select));
    }
}
