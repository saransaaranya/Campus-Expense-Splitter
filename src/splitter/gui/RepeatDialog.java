package splitter.gui;

import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.Collections;

import javax.swing.Box;
import javax.swing.JComboBox;
import javax.swing.JPanel;

import splitter.gui.widgets.DateField;
import splitter.gui.widgets.FlatTextField;
import splitter.gui.widgets.LineIcon;
import splitter.gui.widgets.RoundedButton;
import splitter.gui.widgets.SegmentedControl;
import splitter.gui.widgets.Styles;
import splitter.model.Iou;
import splitter.model.RecurringRule;

public class RepeatDialog {

    public static void edit(final MainGUI gui, final RecurringRule rule) {
        final FlatTextField amount = new FlatTextField("0.00", 10).withPrefix(rule.getCurrency());
        amount.setText(String.format("%.2f", rule.getAmount()));
        final FlatTextField text = new FlatTextField(rule.getKind() == RecurringRule.Kind.ENTRY ? "Note" : "Reason", 24);
        text.setText(rule.getText());
        final SegmentedControl frequency = new SegmentedControl("Weekly", "Monthly");
        frequency.setSelected(rule.getFrequency() == RecurringRule.Frequency.WEEKLY ? "Weekly" : "Monthly");
        final DateField next = new DateField(rule.getNextDue());
        final JComboBox<String> category = new JComboBox<String>(gui.getData().getCategories().toArray(new String[0]));
        Styles.styleCombo(category);
        category.setSelectedItem(rule.getCategory());

        JPanel body = PersonDialog.column();
        String what;
        if (rule.getKind() == RecurringRule.Kind.ENTRY) {
            what = (rule.getEntryType() == splitter.model.LedgerEntry.Type.EXPENSE ? "Personal spending" : "Money received");
        } else {
            String name = gui.getData().nameOf(rule.getPersonId());
            what = rule.getDirection() == Iou.Direction.THEY_OWE_ME ? "IOU: " + name + " owes you" : "IOU: you owe " + name;
        }
        body.add(PersonDialog.left(Theme.label(what, Theme.medium(13.5f), Theme.MUTED)));
        body.add(Box.createVerticalStrut(16));
        JPanel row = new JPanel(new GridLayout(1, 2, 16, 0));
        row.setOpaque(false);
        row.add(GoalDialog.field("Amount", amount));
        row.add(GoalDialog.field(rule.getKind() == RecurringRule.Kind.ENTRY ? "Category" : "Next one on",
                rule.getKind() == RecurringRule.Kind.ENTRY ? category : next));
        body.add(PersonDialog.left(row));
        body.add(Box.createVerticalStrut(16));
        body.add(PersonDialog.left(GoalDialog.field(rule.getKind() == RecurringRule.Kind.ENTRY ? "Note" : "Reason", text)));
        body.add(Box.createVerticalStrut(16));
        JPanel row2 = new JPanel(new GridLayout(1, 2, 16, 0));
        row2.setOpaque(false);
        JPanel freqWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        freqWrap.setOpaque(false);
        freqWrap.add(frequency);
        row2.add(GoalDialog.field("Repeats", freqWrap));
        if (rule.getKind() == RecurringRule.Kind.ENTRY) {
            row2.add(GoalDialog.field("Next one on", next));
        } else {
            row2.add(new JPanel() {
                private static final long serialVersionUID = 1L;
                {
                    setOpaque(false);
                }
            });
        }
        body.add(PersonDialog.left(row2));
        body.add(Box.createVerticalStrut(12));
        body.add(PersonDialog.left(Theme.label("Changes apply to future ones only. Items already added stay as they are.",
                Theme.regular(12.5f), Theme.MUTED)));

        JPanel leftFooter = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        leftFooter.setOpaque(false);
        final RoundedButton delete = new RoundedButton("Stop repeating", RoundedButton.Kind.QUIET_DANGER,
                LineIcon.Shape.TRASH).small();
        delete.addActionListener(e -> {
            Dialogs.closeWindowOf(delete);
            RepeatingPage.delete(gui, Collections.singletonList(rule));
        });
        final RoundedButton pause = new RoundedButton(rule.isPaused() ? "Resume" : "Pause", RoundedButton.Kind.GHOST,
                rule.isPaused() ? LineIcon.Shape.PLAY : LineIcon.Shape.PAUSE).small();
        pause.addActionListener(e -> {
            Dialogs.closeWindowOf(pause);
            RepeatingPage.togglePause(gui, Collections.singletonList(rule));
        });
        leftFooter.add(delete);
        leftFooter.add(pause);

        if (Dialogs.edit(gui, "Repeating item", null, body, "Save", leftFooter, () -> {
            rule.update(Theme.parseNumber(amount.getText(), "the amount"), text.getText(),
                    frequency.getSelected().equals("Weekly") ? RecurringRule.Frequency.WEEKLY : RecurringRule.Frequency.MONTHLY,
                    next.getDate(), (String) category.getSelectedItem());
            gui.getData().runRecurring(java.time.LocalDate.now());
        })) {
            gui.changed();
        }
    }
}
