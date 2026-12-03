package splitter.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;

import splitter.gui.widgets.DateField;
import splitter.gui.widgets.FlatTextField;
import splitter.gui.widgets.LineIcon;
import splitter.gui.widgets.RoundedButton;
import splitter.gui.widgets.RoundedPanel;
import splitter.gui.widgets.SegmentedControl;
import splitter.gui.widgets.Styles;
import splitter.model.AppData;
import splitter.model.Iou;
import splitter.model.Person;
import splitter.model.RecurringRule;
import splitter.model.Repayment;

public class IouDialog {

    private static final String THEY = "They owe me";
    private static final String ME = "I owe them";

    private static boolean presetRepeat;

    public static void create(MainGUI gui, Person preset) {
        show(gui, null, preset);
    }

    public static void createRepeating(MainGUI gui) {
        presetRepeat = true;
        show(gui, null, null);
    }

    public static void edit(MainGUI gui, Iou iou) {
        show(gui, iou, gui.getData().findPerson(iou.getPersonId()));
    }

    private static void show(final MainGUI gui, final Iou iou, Person preset) {
        final AppData data = gui.getData();
        List<String> exclude = new ArrayList<String>();
        final PersonField who = new PersonField(data, gui.summary(), exclude, false);
        if (preset != null) {
            who.setPerson(preset);
        }
        final SegmentedControl direction = new SegmentedControl(THEY, ME);
        final FlatTextField amount = new FlatTextField("0.00", 10);
        final JComboBox<String> currency = new JComboBox<String>(AppData.CURRENCIES);
        Styles.styleCombo(currency);
        final FlatTextField reason = new FlatTextField("What was it for? (optional)", 24);
        final DateField date = new DateField(iou == null ? LocalDate.now() : iou.getDate());
        final SegmentedControl repeat = Format.repeatControl();
        if (presetRepeat) {
            repeat.setSelected("Monthly");
            presetRepeat = false;
        }
        if (iou != null) {
            direction.setSelected(iou.getDirection() == Iou.Direction.THEY_OWE_ME ? THEY : ME);
            amount.setText(String.format("%.2f", iou.getAmount()));
            currency.setSelectedItem(iou.getCurrency());
            reason.setText(iou.getReason());
        }

        JPanel body = PersonDialog.column();
        body.add(PersonDialog.left(Theme.fieldLabel("Who")));
        body.add(PersonDialog.left(who));
        body.add(Box.createVerticalStrut(16));
        body.add(PersonDialog.left(Theme.fieldLabel("Direction")));
        JPanel dirWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        dirWrap.setOpaque(false);
        dirWrap.add(direction);
        body.add(PersonDialog.left(dirWrap));
        body.add(Box.createVerticalStrut(16));
        JPanel row = new JPanel(new GridLayout(1, 2, 16, 0));
        row.setOpaque(false);
        row.add(field("Amount", amount));
        row.add(field("Currency", currency));
        body.add(PersonDialog.left(row));
        body.add(Box.createVerticalStrut(16));
        body.add(PersonDialog.left(field("Reason", reason)));
        body.add(Box.createVerticalStrut(16));
        body.add(PersonDialog.left(field("Date", date)));
        if (iou == null) {
            body.add(Box.createVerticalStrut(16));
            body.add(PersonDialog.left(Theme.fieldLabel("Repeat")));
            JPanel repeatWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            repeatWrap.setOpaque(false);
            repeatWrap.add(repeat);
            body.add(PersonDialog.left(repeatWrap));
        } else if (iou.getRecurringId() != null) {
            body.add(Box.createVerticalStrut(14));
            body.add(PersonDialog.left(Theme.label("Made by a repeating item. To change future ones, open Repeating.",
                    Theme.regular(12.5f), Theme.MUTED)));
        }

        JPanel leftFooter = null;
        if (iou != null) {
            if (!iou.getRepayments().isEmpty()) {
                body.add(Box.createVerticalStrut(18));
                body.add(PersonDialog.left(Theme.fieldLabel("Paid back so far")));
                body.add(PersonDialog.left(history(gui, iou)));
            }
            leftFooter = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            leftFooter.setOpaque(false);
            final RoundedButton delete = new RoundedButton("Delete", RoundedButton.Kind.QUIET_DANGER,
                    LineIcon.Shape.TRASH).small();
            delete.addActionListener(e -> {
                if (Dialogs.confirm(delete, "Delete this IOU?", deleteMessage(data, java.util.Collections.singletonList(iou)),
                        iou.isPaid() ? "Delete" : "Delete anyway", true)) {
                    Dialogs.closeWindowOf(delete);
                    gui.undoable("Deleted IOU", () -> gui.getData().removeIou(iou));
                }
            });
            leftFooter.add(delete);
            if (!iou.isPaid()) {
                final RoundedButton pay = new RoundedButton("Mark paid", RoundedButton.Kind.GHOST, LineIcon.Shape.CHECK)
                        .small();
                pay.addActionListener(e -> {
                    Dialogs.closeWindowOf(pay);
                    markPaid(gui, iou);
                });
                leftFooter.add(pay);
            }
        }

        String title = iou == null ? "New IOU" : "Edit IOU";
        String sub = iou == null ? "Money that's owed between you and one other person." : null;
        boolean ok = Dialogs.edit(gui, title, sub, body, iou == null ? "Add IOU" : "Save", leftFooter, () -> {
            Person p = PersonField.resolve(who, data, gui.summary(), who);
            double value = Theme.parseNumber(amount.getText(), "the amount");
            Iou.Direction dir = direction.getSelected().equals(THEY) ? Iou.Direction.THEY_OWE_ME : Iou.Direction.I_OWE_THEM;
            String cur = (String) currency.getSelectedItem();
            if (iou == null) {
                Iou made = new Iou(p.getId(), dir, value, cur, reason.getText(), date.getDate());
                gui.commitPerson(p);
                data.addIou(made);
                RecurringRule.Frequency f = Format.frequency(repeat.getSelected());
                if (f != null) {
                    data.addRepeating(made, f);
                    data.runRecurring(LocalDate.now());
                }
            } else {
                iou.update(p.getId(), dir, value, cur, reason.getText(), date.getDate());
                gui.commitPerson(p);
            }
        });
        if (ok) {
            gui.changed();
        }
    }

    private static JComponent history(final MainGUI gui, final Iou iou) {
        RoundedPanel box = new RoundedPanel(new BorderLayout(), Theme.SURFACE_2, Theme.BORDER, 14);
        box.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 6));
        JPanel rows = PersonDialog.column();
        List<Repayment> list = iou.getRepayments();
        for (int i = 0; i < list.size(); i++) {
            final int index = i;
            Repayment r = list.get(i);
            JPanel row = new JPanel(new BorderLayout());
            row.setOpaque(false);
            row.add(Theme.label(Theme.money(iou.getCurrency(), r.getAmount()) + "  on  " + Format.date(r.getDate()),
                    Theme.regular(13), Theme.TEXT), BorderLayout.WEST);
            final RoundedButton undo = new RoundedButton("Undo", RoundedButton.Kind.GHOST).small();
            undo.addActionListener(e -> {
                if (Dialogs.confirm(undo, "Undo this payment?", "The amount goes back to being owed.", "Undo payment",
                        false)) {
                    Dialogs.closeWindowOf(undo);
                    gui.undoable("Payment undone", () -> iou.removeRepayment(index));
                }
            });
            row.add(undo, BorderLayout.EAST);
            row.setAlignmentX(0f);
            rows.add(row);
        }
        box.add(rows, BorderLayout.CENTER);
        return box;
    }

    public static String deleteMessage(AppData data, List<Iou> items) {
        StringBuilder open = new StringBuilder();
        for (Iou i : items) {
            if (i.isPaid()) {
                continue;
            }
            String name = data.nameOf(i.getPersonId());
            String amount = Theme.money(i.getCurrency(), i.getRemaining());
            open.append(open.length() == 0 ? "" : "\n");
            open.append(i.getDirection() == Iou.Direction.THEY_OWE_ME ? name + " still owes you " + amount
                    : "You still owe " + name + " " + amount);
            if (!i.getReason().isEmpty()) {
                open.append(" (").append(i.getReason()).append(")");
            }
            open.append(".");
        }
        if (open.length() == 0) {
            return (items.size() == 1 ? "This IOU is" : "These IOUs are")
                    + " already paid. Deleting removes the record and its payment history. This cannot be undone.";
        }
        boolean many = open.toString().contains("\n");
        return open + (many ? "\n\nThese haven't been marked as paid. If you delete them, the amounts disappear from "
                : "\n\nThis hasn't been marked as paid. If you delete it, the amount disappears from ")
                + "your balances and can't be recovered. Are you sure?";
    }

    public static void markPaid(final MainGUI gui, final Iou iou) {
        AppData data = gui.getData();
        String name = data.nameOf(iou.getPersonId());
        String who = iou.getDirection() == Iou.Direction.THEY_OWE_ME ? name + " owes you" : "You owe " + name;
        String desc = who + " <b>" + Theme.money(iou.getCurrency(), iou.getRemaining()) + "</b>"
                + (iou.getReason().isEmpty() ? "" : " for " + iou.getReason().replace("<", "&lt;"))
                + (iou.getPaid() > 0.005 ? " (" + Theme.money(iou.getCurrency(), iou.getPaid()) + " already paid)" : "")
                + ".";
        Object snap = gui.checkpoint();
        if (PayDialog.show(gui, "Mark as paid", desc, iou.getCurrency(), iou.getRemaining(), iou.getRemaining(),
                LocalDate.now(), "Mark paid", (value, when) -> iou.pay(value, when))) {
            gui.committed(iou.isPaid() ? "IOU marked as paid" : "Part payment recorded", snap);
        }
    }

    private static JPanel field(String label, JComponent input) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(Theme.fieldLabel(label), BorderLayout.NORTH);
        p.add(input, BorderLayout.CENTER);
        return p;
    }
}
