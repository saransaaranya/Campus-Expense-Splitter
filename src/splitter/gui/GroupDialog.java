package splitter.gui;

import java.awt.BorderLayout;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import splitter.gui.widgets.CheckIcon;
import splitter.gui.widgets.ColorPicker;
import splitter.gui.widgets.FlatTextField;
import splitter.gui.widgets.Styles;
import splitter.model.AppData;
import splitter.model.ColorTag;
import splitter.model.Group;

public class GroupDialog {

    public static Group create(final MainGUI gui) {
        final AppData data = gui.getData();
        final FlatTextField name = new FlatTextField("e.g. Hostel Room 214", 24);
        final JComboBox<String> currency = new JComboBox<String>(AppData.CURRENCIES);
        Styles.styleCombo(currency);
        final ColorPicker colour = new ColorPicker(ColorTag.NONE);
        final JCheckBox me = new JCheckBox("Include me in this group");
        me.setSelected(true);
        me.setOpaque(false);
        me.setFont(Theme.medium(13));
        me.setForeground(Theme.TEXT);
        me.setIcon(new CheckIcon(false));
        me.setSelectedIcon(new CheckIcon(true));
        me.setIconTextGap(10);
        me.setFocusPainted(false);

        JPanel body = form(name, currency, colour);
        body.add(Box.createVerticalStrut(16));
        body.add(PersonDialog.left(me));
        final Group[] made = { null };
        boolean ok = Dialogs.edit(gui, "New group", "A room, a trip or a project team that shares expenses.", body,
                "Create group", null, () -> {
                    Group g = new Group(name.getText(), (String) currency.getSelectedItem());
                    g.setColorTag(colour.getSelected());
                    if (me.isSelected()) {
                        g.addMember(data.getSelf().getId());
                    }
                    data.addGroup(g);
                    made[0] = g;
                });
        return ok ? made[0] : null;
    }

    public static boolean edit(final MainGUI gui, final Group g) {
        final FlatTextField name = new FlatTextField("Group name", 24);
        name.setText(g.getName());
        final JComboBox<String> currency = new JComboBox<String>(AppData.CURRENCIES);
        Styles.styleCombo(currency);
        currency.setSelectedItem(g.getCurrency());
        final ColorPicker colour = new ColorPicker(g.getColorTag());
        JPanel body = form(name, currency, colour);
        JLabel note = Theme.label("<html><div style='width:380px'>Changing the currency only relabels the amounts. "
                + "Nothing is converted.</div></html>", Theme.regular(12.5f), Theme.MUTED);
        note.setBorder(BorderFactory.createEmptyBorder(12, 1, 0, 0));
        body.add(PersonDialog.left(note));
        return Dialogs.edit(gui, "Edit group", null, body, "Save", null, () -> {
            for (Group other : gui.getData().getGroups()) {
                if (other != g && other.getName().equalsIgnoreCase(name.getText().trim()) && other.isDemo() == g.isDemo()) {
                    throw new IllegalArgumentException("A group called " + other.getName() + " already exists.");
                }
            }
            g.setName(name.getText());
            g.setCurrency((String) currency.getSelectedItem());
            g.setColorTag(colour.getSelected());
        });
    }

    private static JPanel form(JComponent name, JComponent currency, JComponent colour) {
        JPanel body = PersonDialog.column();
        JPanel row = new JPanel(new GridLayout(1, 2, 16, 0));
        row.setOpaque(false);
        row.add(field("Group name", name));
        row.add(field("Currency", currency));
        body.add(PersonDialog.left(row));
        body.add(Box.createVerticalStrut(16));
        body.add(PersonDialog.left(Theme.fieldLabel("Colour (optional)")));
        body.add(PersonDialog.left(colour));
        return body;
    }

    private static JPanel field(String label, JComponent input) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(Theme.fieldLabel(label), BorderLayout.NORTH);
        p.add(input, BorderLayout.CENTER);
        return p;
    }
}
