package splitter.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JDialog;
import javax.swing.JPanel;

import splitter.gui.widgets.FlatTextField;
import splitter.gui.widgets.LineIcon;
import splitter.gui.widgets.RoundedButton;
import splitter.model.AppData;

public class CategoriesDialog {

    public static void open(final MainGUI gui) {
        final JDialog d = new JDialog(gui, "Categories", JDialog.DEFAULT_MODALITY_TYPE);
        final JPanel rows = PersonDialog.column();
        final FlatTextField fresh = new FlatTextField("New category name", 18);
        final Runnable[] fill = new Runnable[1];
        fill[0] = () -> {
            rows.removeAll();
            final AppData data = gui.getData();
            for (final String c : data.getCategories()) {
                JPanel row = new JPanel(new BorderLayout(10, 0));
                row.setOpaque(false);
                row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.DIVIDER),
                        BorderFactory.createEmptyBorder(6, 2, 6, 0)));
                row.add(Theme.label(c, Theme.medium(13.5f), Theme.TEXT), BorderLayout.CENTER);
                JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
                btns.setOpaque(false);
                if (!c.equals(AppData.FALLBACK_CATEGORY)) {
                    RoundedButton rename = new RoundedButton("", RoundedButton.Kind.GHOST, LineIcon.Shape.EDIT)
                            .iconOnly("Rename");
                    rename.setFocusable(false);
                    rename.addActionListener(e -> {
                        final FlatTextField name = new FlatTextField("Category name", 18);
                        name.setText(c);
                        JPanel body = PersonDialog.column();
                        body.add(PersonDialog.left(Theme.fieldLabel("Name")));
                        body.add(PersonDialog.left(name));
                        if (Dialogs.edit(d, "Rename category", "Entries in this category move with it.", body, "Rename",
                                null, () -> data.renameCategory(c, name.getText()))) {
                            fill[0].run();
                            gui.changed();
                        }
                    });
                    final RoundedButton remove = new RoundedButton("", RoundedButton.Kind.QUIET_DANGER,
                            LineIcon.Shape.TRASH).iconOnly("Remove");
                    remove.setFocusable(false);
                    remove.addActionListener(e -> {
                        if (Dialogs.confirm(d, "Remove " + c + "?", "Entries in this category move to \"Other\", and any "
                                + "budget for it is removed.", "Remove", true)) {
                            gui.undoable("Removed category " + c, () -> gui.getData().removeCategory(c));
                            fill[0].run();
                        }
                    });
                    btns.add(rename);
                    btns.add(remove);
                } else {
                    btns.add(Theme.label("Built in", Theme.regular(12), Theme.FAINT));
                }
                row.add(btns, BorderLayout.EAST);
                row.setAlignmentX(0f);
                rows.add(row);
            }
            rows.revalidate();
            rows.repaint();
            Dialogs.relayout(d);
        };

        RoundedButton add = new RoundedButton("Add", RoundedButton.Kind.SECONDARY, LineIcon.Shape.PLUS);
        add.addActionListener(e -> {
            try {
                gui.getData().addCategory(fresh.getText());
                fresh.setText("");
                fill[0].run();
                gui.changed();
            } catch (Exception ex) {
                Dialogs.error(d, ex.getMessage());
            }
        });
        JPanel addRow = new JPanel(new BorderLayout(10, 0));
        addRow.setOpaque(false);
        addRow.add(fresh, BorderLayout.CENTER);
        addRow.add(add, BorderLayout.EAST);

        JPanel body = PersonDialog.column();
        javax.swing.JScrollPane sp = splitter.gui.widgets.Styles.scroll(rows);
        sp.setPreferredSize(new Dimension(400, 300));
        sp.setAlignmentX(0f);
        body.add(sp);
        body.add(Box.createVerticalStrut(16));
        body.add(PersonDialog.left(addRow));

        RoundedButton done = new RoundedButton("Done", RoundedButton.Kind.PRIMARY);
        done.addActionListener(e -> d.dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(done);
        Dialogs.decorate(d, "Categories", "Used by your personal entries. Up to 20.", body, footer);
        d.getRootPane().setDefaultButton(add);
        fill[0].run();
        Dialogs.present(d);
    }
}
