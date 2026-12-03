package splitter.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import splitter.gui.widgets.AvatarIcon;
import splitter.gui.widgets.ColorPicker;
import splitter.gui.widgets.FlatTextField;
import splitter.gui.widgets.LineIcon;
import splitter.gui.widgets.RoundedButton;
import splitter.gui.widgets.RoundedPanel;
import splitter.model.AppData;
import splitter.model.ColorTag;
import splitter.model.Group;
import splitter.model.Iou;
import splitter.model.Person;
import splitter.model.Summary;

public class PersonDialog {

    public static void create(final MainGUI gui) {
        final FlatTextField name = new FlatTextField("e.g. Rahul", 24);
        final ColorPicker colour = new ColorPicker(ColorTag.NONE);
        JPanel body = column();
        body.add(left(Theme.fieldLabel("Name")));
        body.add(left(name));
        body.add(Box.createVerticalStrut(18));
        body.add(left(Theme.fieldLabel("Colour (optional)")));
        body.add(left(colour));
        final Person[] made = { null };
        boolean ok = Dialogs.edit(gui, "Add a person", "Someone you share expenses or IOUs with.", body, "Add person",
                null, () -> {
                    Person p = PersonField.resolveName(name, gui.getData(), gui.summary(), name.getText(), false);
                    if (gui.getData().findPerson(p.getId()) != null) {
                        made[0] = p;
                        return;
                    }
                    p.setColorTag(colour.getSelected());
                    made[0] = gui.commitPerson(p);
                });
        if (ok) {
            gui.changed();
            gui.setStatus("Added " + made[0].getDisplayName());
        }
    }

    public static void open(final MainGUI gui, final Person p) {
        AppData data = gui.getData();
        Summary s = gui.summary();
        final FlatTextField name = new FlatTextField("Name", 24);
        name.setText(p.getName());
        final ColorPicker colour = new ColorPicker(p.getColorTag());

        JPanel body = column();
        JLabel head = Theme.label(p.getDisplayName(), Theme.semibold(16), Theme.TEXT);
        head.setIcon(new AvatarIcon(p, 46));
        head.setIconTextGap(14);
        body.add(left(head));
        body.add(Box.createVerticalStrut(18));

        RoundedPanel facts = new RoundedPanel(new BorderLayout(), Theme.SURFACE_2, Theme.BORDER, 14);
        facts.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JPanel factList = column();
        factList.add(left(fact("Overall", Format.briefStatus(s, p))));
        factList.add(Box.createVerticalStrut(8));
        factList.add(left(fact("With you", Format.withYouText(s.withMe(p.getId()), p.getName()))));
        int open = 0;
        for (Iou i : data.iousWith(p.getId())) {
            if (!i.isPaid()) {
                open++;
            }
        }
        StringBuilder groups = new StringBuilder();
        for (Group g : data.groupsOf(p.getId())) {
            groups.append(groups.length() == 0 ? "" : ", ").append(g.getLabel());
        }
        factList.add(Box.createVerticalStrut(8));
        factList.add(left(fact("IOUs", open + " open, " + (data.iousWith(p.getId()).size() - open) + " paid")));
        factList.add(Box.createVerticalStrut(8));
        factList.add(left(fact("Groups", groups.length() == 0 ? "None" : groups.toString())));
        facts.add(factList, BorderLayout.CENTER);
        facts.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(facts);
        body.add(Box.createVerticalStrut(18));
        body.add(left(Theme.fieldLabel("Name")));
        body.add(left(name));
        body.add(Box.createVerticalStrut(16));
        body.add(left(Theme.fieldLabel("Colour")));
        body.add(left(colour));

        final List<Person> one = new ArrayList<Person>(Collections.singletonList(p));
        RoundedButton remove = new RoundedButton("Remove", RoundedButton.Kind.QUIET_DANGER, LineIcon.Shape.TRASH).small();
        RoundedButton iou = new RoundedButton("New IOU", RoundedButton.Kind.GHOST, LineIcon.Shape.PLUS).small();
        RoundedButton settle = new RoundedButton("Settle up", RoundedButton.Kind.GHOST, LineIcon.Shape.CHECK).small();
        remove.addActionListener(e -> {
            Dialogs.closeWindowOf(remove);
            gui.deletePeople(one);
        });
        iou.addActionListener(e -> {
            Dialogs.closeWindowOf(iou);
            IouDialog.create(gui, p);
        });
        settle.addActionListener(e -> {
            Dialogs.closeWindowOf(settle);
            gui.settleUp(one);
        });
        JPanel leftFooter = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        leftFooter.setOpaque(false);
        leftFooter.add(remove);
        leftFooter.add(iou);
        leftFooter.add(settle);

        boolean ok = Dialogs.edit(gui, "Person", null, body, "Save", leftFooter, () -> {
            p.setName(name.getText());
            p.setColorTag(colour.getSelected());
        });
        if (ok) {
            gui.changed();
        }
    }

    static JComponent fact(String label, String value) {
        JPanel row = new JPanel(new BorderLayout(14, 0));
        row.setOpaque(false);
        JLabel l = Theme.label(label, Theme.medium(12.5f), Theme.MUTED);
        l.setPreferredSize(new java.awt.Dimension(84, 18));
        row.add(l, BorderLayout.WEST);
        row.add(Theme.label("<html><div style='width:300px'>" + value.replace("&", "&amp;").replace("<", "&lt;")
                + "</div></html>", Theme.regular(13), Theme.TEXT), BorderLayout.CENTER);
        return row;
    }

    static JPanel column() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        return p;
    }

    static JComponent left(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }
}
