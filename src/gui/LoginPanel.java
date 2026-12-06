package gui;

import java.awt.*;
import java.util.function.BiConsumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import model.SecurityAnalyst;
import repository.AnalystRepository;

// Layar pemilihan peran (wireframe halaman 1)
public class LoginPanel extends JPanel implements Refreshable {
    private final AnalystRepository analysts;
    private final JToggleButton[] cards = new JToggleButton[Role.values().length];
    private final JComboBox<SecurityAnalyst> analystCombo = new JComboBox<>();
    private final JLabel analystLabel = Theme.bold("Pilih nama analis:");
    private Role selected = Role.REPORTER;

    public LoginPanel(AnalystRepository analysts, BiConsumer<Role, SecurityAnalyst> onEnter) {
        this.analysts = analysts;
        setBackground(Theme.BG);
        setLayout(new GridBagLayout());

        JPanel box = Theme.card();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBorder(BorderFactory.createCompoundBorder(new LineBorder(Theme.BORDER, 1, true), new EmptyBorder(32, 36, 28, 36)));

        JLabel title = Theme.heading("Cybersecurity Incident Response Simulator");
        title.setForeground(Theme.NAVY);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 26f));
        JLabel sub = Theme.muted("Aplikasi simulasi penanganan insiden keamanan siber");
        JLabel pick = Theme.subheading("Pilih peran untuk memulai simulasi");
        for (JComponent c : new JComponent[]{title, sub, pick}) c.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel row = new JPanel(new GridLayout(1, 4, 14, 0));
        row.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        Role[] roles = Role.values();
        for (int i = 0; i < roles.length; i++) {
            Role r = roles[i];
            JToggleButton b = new JToggleButton();
            b.setLayout(new BoxLayout(b, BoxLayout.Y_AXIS));
            JLabel name = new JLabel(r.getLabel());
            name.setFont(name.getFont().deriveFont(Font.BOLD, 13f));
            JLabel desc = new JLabel(r.getDescription());
            desc.setFont(desc.getFont().deriveFont(11f));
            desc.setForeground(Theme.MUTED);
            name.setAlignmentX(Component.CENTER_ALIGNMENT);
            desc.setAlignmentX(Component.CENTER_ALIGNMENT);
            b.add(name);
            b.add(Box.createVerticalStrut(5));
            b.add(desc);
            b.setFocusPainted(false);
            b.setBackground(Color.WHITE);
            b.setOpaque(true);
            b.setBorder(BorderFactory.createCompoundBorder(new LineBorder(Theme.BORDER, 1, true), new EmptyBorder(22, 10, 22, 10)));
            b.addActionListener(e -> select(r));
            group.add(b);
            row.add(b);
            cards[i] = b;
        }

        JPanel analystRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        analystRow.setOpaque(false);
        analystCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean sel, boolean foc) {
                return super.getListCellRendererComponent(list, value instanceof SecurityAnalyst ? ((SecurityAnalyst) value).getName() : value, index, sel, foc);
            }
        });
        analystCombo.setPreferredSize(new Dimension(220, 34));
        JButton enter = Theme.primary("Masuk");
        enter.addActionListener(e -> onEnter.accept(selected, (SecurityAnalyst) analystCombo.getSelectedItem()));
        analystRow.add(analystLabel);
        analystRow.add(analystCombo);
        analystRow.add(enter);
        JLabel note = Theme.muted("Mode simulasi - tidak terhubung ke sistem produksi");
        note.setAlignmentX(Component.CENTER_ALIGNMENT);

        box.add(title);
        box.add(Box.createVerticalStrut(4));
        box.add(sub);
        box.add(Box.createVerticalStrut(26));
        box.add(pick);
        box.add(Box.createVerticalStrut(16));
        box.add(row);
        box.add(Box.createVerticalStrut(22));
        box.add(analystRow);
        box.add(Box.createVerticalStrut(18));
        box.add(note);
        add(box);
        select(Role.REPORTER);
    }

    private void select(Role role) {
        selected = role;
        for (int i = 0; i < cards.length; i++) {
            boolean on = Role.values()[i] == role;
            cards[i].setSelected(on);
            cards[i].setBackground(on ? Theme.BG : Color.WHITE);
            cards[i].setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(on ? Theme.NAVY : Theme.BORDER, on ? 2 : 1, true), new EmptyBorder(22, 10, 22, 10)));
        }
        boolean analyst = role == Role.ANALYST;
        analystLabel.setVisible(analyst);
        analystCombo.setVisible(analyst);
    }

    @Override
    public void refresh() {
        analystCombo.removeAllItems();
        for (SecurityAnalyst a : analysts.findAll()) analystCombo.addItem(a);
        select(selected);
    }
}
