package splitter.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;

import splitter.gui.widgets.CheckIcon;
import splitter.gui.widgets.ColorPicker;
import splitter.gui.widgets.DateField;
import splitter.gui.widgets.FlatTextField;
import splitter.gui.widgets.LineIcon;
import splitter.gui.widgets.RoundedButton;
import splitter.gui.widgets.RoundedPanel;
import splitter.gui.widgets.Styles;
import splitter.model.AppData;
import splitter.model.Repayment;
import splitter.model.SavingsGoal;

public class GoalDialog {

    public static void create(MainGUI gui) {
        show(gui, null);
    }

    public static void edit(MainGUI gui, SavingsGoal goal) {
        show(gui, goal);
    }

    private static void show(final MainGUI gui, final SavingsGoal goal) {
        final FlatTextField name = new FlatTextField("e.g. New laptop", 24);
        final FlatTextField target = new FlatTextField("0.00", 10);
        final JComboBox<String> currency = new JComboBox<String>(AppData.CURRENCIES);
        Styles.styleCombo(currency);
        final JCheckBox hasDeadline = checkBox("Aim to reach it by a date");
        final DateField deadline = new DateField(LocalDate.now().plusMonths(3));
        final ColorPicker colour = new ColorPicker(goal == null ? null : goal.getColorTag());
        if (goal != null) {
            name.setText(goal.getName());
            target.setText(String.format("%.2f", goal.getTarget()));
            currency.setSelectedItem(goal.getCurrency());
            if (goal.getDeadline() != null) {
                hasDeadline.setSelected(true);
                deadline.setDate(goal.getDeadline());
            }
        }
        deadline.setVisible(hasDeadline.isSelected());
        hasDeadline.addActionListener(e -> {
            deadline.setVisible(hasDeadline.isSelected());
            Dialogs.relayout(Dialogs.windowOf(deadline));
        });

        JPanel body = PersonDialog.column();
        body.add(PersonDialog.left(field("Goal", name)));
        body.add(Box.createVerticalStrut(16));
        JPanel row = new JPanel(new GridLayout(1, 2, 16, 0));
        row.setOpaque(false);
        row.add(field("Target", target));
        row.add(field("Currency", currency));
        body.add(PersonDialog.left(row));
        body.add(Box.createVerticalStrut(16));
        body.add(PersonDialog.left(hasDeadline));
        body.add(Box.createVerticalStrut(8));
        body.add(PersonDialog.left(deadline));
        body.add(Box.createVerticalStrut(16));
        body.add(PersonDialog.left(Theme.fieldLabel("Colour")));
        body.add(PersonDialog.left(colour));

        JPanel leftFooter = null;
        if (goal != null) {
            if (!goal.getContributions().isEmpty()) {
                body.add(Box.createVerticalStrut(18));
                body.add(PersonDialog.left(Theme.fieldLabel("Money added")));
                body.add(PersonDialog.left(history(gui, goal)));
            }
            leftFooter = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            leftFooter.setOpaque(false);
            final RoundedButton delete = new RoundedButton("Delete", RoundedButton.Kind.QUIET_DANGER, LineIcon.Shape.TRASH)
                    .small();
            delete.addActionListener(e -> {
                Dialogs.closeWindowOf(delete);
                gui.undoable("Deleted " + goal.getName(), () -> gui.getData().removeGoal(goal));
            });
            final RoundedButton add = new RoundedButton("Add money", RoundedButton.Kind.GHOST, LineIcon.Shape.PLUS).small();
            add.addActionListener(e -> {
                Dialogs.closeWindowOf(add);
                contribute(gui, goal);
            });
            final RoundedButton close = new RoundedButton(goal.isClosed() ? "Reopen" : "Close goal",
                    RoundedButton.Kind.GHOST, goal.isClosed() ? LineIcon.Shape.REPEAT : LineIcon.Shape.CHECK).small();
            close.addActionListener(e -> {
                Dialogs.closeWindowOf(close);
                toggleClosed(gui, java.util.Collections.singletonList(goal));
            });
            leftFooter.add(delete);
            if (!goal.isClosed()) {
                leftFooter.add(add);
            }
            leftFooter.add(close);
        }

        boolean ok = Dialogs.edit(gui, goal == null ? "New savings goal" : "Edit goal",
                goal == null ? "Something you're saving up for. Going past the target is fine." : null, body,
                goal == null ? "Create goal" : "Save", leftFooter, () -> {
                    double value = Theme.parseNumber(target.getText(), "the target");
                    LocalDate due = hasDeadline.isSelected() ? deadline.getDate() : null;
                    String cur = (String) currency.getSelectedItem();
                    if (goal == null) {
                        SavingsGoal g = new SavingsGoal(name.getText(), value, cur, due);
                        g.setColorTag(colour.getSelected());
                        gui.getData().addGoal(g);
                    } else {
                        goal.update(name.getText(), value, cur, due);
                        goal.setColorTag(colour.getSelected());
                    }
                });
        if (ok) {
            gui.changed();
        }
    }

    public static void contribute(final MainGUI gui, final SavingsGoal goal) {
        double left = goal.getTarget() - goal.getSaved();
        final FlatTextField amount = new FlatTextField("0.00", 10).withPrefix(goal.getCurrency());
        if (left > 0.005) {
            amount.setText(String.format("%.2f", left));
        }
        final DateField date = new DateField(LocalDate.now());
        JPanel body = PersonDialog.column();
        String status = left > 0.005 ? Theme.money(goal.getCurrency(), left) + " to go to reach "
                + Theme.money(goal.getCurrency(), goal.getTarget()) + "."
                : "You've already reached the target. Extra money still counts.";
        body.add(PersonDialog.left(Theme.label("<html><div style='width:360px'><b>" + goal.getName().replace("<", "&lt;")
                + "</b><br>" + status + "</div></html>", Theme.regular(13.5f), Theme.TEXT)));
        body.add(Box.createVerticalStrut(16));
        JPanel row = new JPanel(new GridLayout(1, 2, 16, 0));
        row.setOpaque(false);
        row.add(field("Amount", amount));
        row.add(field("Date", date));
        body.add(PersonDialog.left(row));
        amount.selectAll();
        Object snap = gui.checkpoint();
        if (Dialogs.edit(gui, "Add money", null, body, "Add", null,
                () -> goal.contribute(Theme.parseNumber(amount.getText(), "the amount"), date.getDate()))) {
            gui.committed("Added to " + goal.getName(), snap);
        }
    }

    public static void toggleClosed(MainGUI gui, final List<SavingsGoal> goals) {
        boolean allClosed = true;
        for (SavingsGoal g : goals) {
            allClosed &= g.isClosed();
        }
        final boolean reopen = allClosed;
        String what = goals.size() == 1 ? goals.get(0).getName() : goals.size() + " goals";
        gui.undoable((reopen ? "Reopened " : "Closed ") + what, () -> {
            for (SavingsGoal g : goals) {
                if (reopen) {
                    g.reopen();
                } else if (!g.isClosed()) {
                    g.close(LocalDate.now());
                }
            }
        });
    }

    public static String deadlineText(SavingsGoal g) {
        if (g.isClosed()) {
            return "Closed " + Format.date(g.getClosedOn());
        }
        if (g.getDeadline() == null) {
            return "No deadline";
        }
        long days = ChronoUnit.DAYS.between(LocalDate.now(), g.getDeadline());
        if (days < 0) {
            return "Was due " + Format.date(g.getDeadline());
        } else if (days == 0) {
            return "Due today";
        }
        return "Due " + Format.date(g.getDeadline()) + "  \u00b7  " + (days < 60 ? days + " days left"
                : (days / 30) + " months left");
    }

    private static JComponent history(final MainGUI gui, final SavingsGoal goal) {
        RoundedPanel box = new RoundedPanel(new BorderLayout(), Theme.SURFACE_2, Theme.BORDER, 14);
        box.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 6));
        JPanel rows = PersonDialog.column();
        List<Repayment> list = goal.getContributions();
        int start = Math.max(0, list.size() - 6);
        for (int i = list.size() - 1; i >= start; i--) {
            final int index = i;
            Repayment r = list.get(i);
            JPanel row = new JPanel(new BorderLayout());
            row.setOpaque(false);
            row.add(Theme.label(Theme.money(goal.getCurrency(), r.getAmount()) + "  on  " + Format.date(r.getDate()),
                    Theme.regular(13), Theme.TEXT), BorderLayout.WEST);
            final RoundedButton undo = new RoundedButton("Remove", RoundedButton.Kind.GHOST).small();
            undo.addActionListener(e -> {
                Dialogs.closeWindowOf(undo);
                gui.undoable("Removed money from " + goal.getName(), () -> goal.removeContribution(index));
            });
            row.add(undo, BorderLayout.EAST);
            row.setAlignmentX(0f);
            rows.add(row);
        }
        if (list.size() > 6) {
            rows.add(Theme.label((list.size() - 6) + " older entries", Theme.regular(12), Theme.FAINT));
        }
        box.add(rows, BorderLayout.CENTER);
        return box;
    }

    static JCheckBox checkBox(String text) {
        JCheckBox c = new JCheckBox(text);
        c.setOpaque(false);
        c.setFont(Theme.medium(13));
        c.setForeground(Theme.TEXT);
        c.setIcon(new CheckIcon(false));
        c.setSelectedIcon(new CheckIcon(true));
        c.setIconTextGap(10);
        c.setFocusPainted(false);
        return c;
    }

    static JPanel field(String label, JComponent input) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(Theme.fieldLabel(label), BorderLayout.NORTH);
        p.add(input, BorderLayout.CENTER);
        return p;
    }
}
