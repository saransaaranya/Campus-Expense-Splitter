package splitter.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.util.Comparator;
import java.util.List;

import javax.swing.JPopupMenu;

import splitter.gui.widgets.Cell;
import splitter.gui.widgets.LineIcon;
import splitter.gui.widgets.ListView;
import splitter.gui.widgets.RoundedButton;
import splitter.model.AppData;
import splitter.model.Iou;
import splitter.model.LedgerEntry;
import splitter.model.Person;
import splitter.model.RecurringRule;

public class RepeatingPage extends Page {
    private static final long serialVersionUID = 1L;

    private ListView<RecurringRule> list;

    public RepeatingPage(final MainGUI gui) {
        super(gui);
        final RoundedButton add = new RoundedButton("New repeating item", RoundedButton.Kind.PRIMARY, LineIcon.Shape.PLUS);
        add.addActionListener(e -> {
            JPopupMenu menu = new JPopupMenu();
            menu.add(ListView.menuItem("Personal spending or income", LineIcon.Shape.WALLET, false,
                    () -> EntryDialog.createRepeating(gui)));
            menu.add(ListView.menuItem("IOU with someone", LineIcon.Shape.ARROWS, false,
                    () -> IouDialog.createRepeating(gui)));
            menu.show(add, 0, add.getHeight() + 4);
        });
        actions.add(add);

        list = new ListView<RecurringRule>("Nothing repeats yet",
                "Choose Weekly or Monthly under Repeat when you add a personal entry or an IOU.");
        list.column("What", 0, false, r -> Cell.item(r, r.getText().isEmpty() ? r.getCategory() : r.getText(), describe(r)))
                .column("Schedule", 230, false, r -> r.isPaused() ? Cell.pill("Paused", Theme.MUTED)
                        : Cell.muted(r.describeSchedule()))
                .column("Next", 140, false, r -> Cell.muted(r.isPaused() ? "-" : Format.date(r.getNextDue())))
                .column("Amount", 180, true, r -> Cell.money(Theme.money(r.getCurrency(), r.getAmount()), color(r)))
                .sort("Next (soonest first)", Comparator.comparing(RecurringRule::getNextDue))
                .sort("Amount (high to low)", Comparator.comparingDouble(RecurringRule::getAmount).reversed())
                .sort("Name (A to Z)", Comparator.comparing((RecurringRule r) -> r.getLabel().toLowerCase()))
                .customOrder((moving, before) -> gui.getData().moveRules(moving, before))
                .action("Pause or resume", LineIcon.Shape.PAUSE, false, items -> togglePause(gui, items))
                .action("Stop repeating", LineIcon.Shape.TRASH, true, items -> delete(gui, items))
                .colours(items -> gui.changed())
                .onOpen(items -> RepeatDialog.edit(gui, items.get(0)))
                .onChange(() -> gui.changed());
        add(list, BorderLayout.CENTER);
    }

    private String describe(RecurringRule r) {
        AppData data = gui.getData();
        if (r.getKind() == RecurringRule.Kind.ENTRY) {
            return (r.getEntryType() == LedgerEntry.Type.EXPENSE ? "Personal spending" : "Money received") + "  \u00b7  "
                    + r.getCategory();
        }
        Person p = data.findPerson(r.getPersonId());
        String name = p == null ? "Unknown" : p.getDisplayName();
        return r.getDirection() == Iou.Direction.THEY_OWE_ME ? "IOU  \u00b7  " + name + " owes you"
                : "IOU  \u00b7  you owe " + name;
    }

    private Color color(RecurringRule r) {
        if (r.getKind() == RecurringRule.Kind.ENTRY) {
            return r.getEntryType() == LedgerEntry.Type.INCOME ? Theme.GREEN : Theme.TEXT;
        }
        return r.getDirection() == Iou.Direction.THEY_OWE_ME ? Theme.GREEN : Theme.RED;
    }

    public static void togglePause(MainGUI gui, final List<RecurringRule> items) {
        boolean allPaused = true;
        for (RecurringRule r : items) {
            allPaused &= r.isPaused();
        }
        final boolean resume = allPaused;
        gui.undoable((resume ? "Resumed " : "Paused ") + (items.size() == 1 ? items.get(0).getLabel() : items.size() + " items"),
                () -> {
                    for (RecurringRule r : items) {
                        r.setPaused(!resume);
                    }
                    if (resume) {
                        gui.getData().runRecurring(java.time.LocalDate.now());
                    }
                });
    }

    public static void delete(final MainGUI gui, final List<RecurringRule> items) {
        gui.undoable("Stopped " + (items.size() == 1 ? items.get(0).getLabel() : items.size() + " repeating items"), () -> {
            for (RecurringRule r : items) {
                gui.getData().removeRule(r);
            }
        });
    }

    @Override
    public String title() {
        return "Repeating";
    }

    @Override
    public String subtitle() {
        return "Rent, allowance, subscriptions. Each one is added automatically when it's due, the next time you open the app.";
    }

    @Override
    public void refresh() {
        list.setItems(gui.getData().getRules());
    }
}
