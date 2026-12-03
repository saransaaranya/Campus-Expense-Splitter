package splitter.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JPanel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import splitter.gui.widgets.Cell;
import splitter.gui.widgets.FlatTextField;
import splitter.gui.widgets.LineIcon;
import splitter.gui.widgets.ListView;
import splitter.gui.widgets.RoundedButton;
import splitter.gui.widgets.SegmentedControl;
import splitter.gui.widgets.StatCard;
import splitter.model.AppData;
import splitter.model.Iou;
import splitter.model.Person;

public class IousPage extends Page {
    private static final long serialVersionUID = 1L;

    private StatCard owedCard;
    private StatCard oweCard;
    private StatCard openCard;
    private ListView<Iou> list;
    private SegmentedControl show;
    private FlatTextField search;

    public IousPage(final MainGUI gui) {
        super(gui);
        RoundedButton add = new RoundedButton("New IOU", RoundedButton.Kind.PRIMARY, LineIcon.Shape.PLUS);
        add.addActionListener(e -> IouDialog.create(gui, null));
        actions.add(add);

        owedCard = new StatCard("Owed to you");
        oweCard = new StatCard("You owe");
        openCard = new StatCard("Open IOUs");

        list = new ListView<Iou>("No IOUs yet",
                "Use New IOU when someone owes you money, or you owe them. No group needed.");
        list.column("Who", 0, false, i -> {
            Person p = person(i);
            Cell c = p == null ? Cell.text("Unknown") : Cell.person(p, null);
            String sub = i.getReason().isEmpty() ? "No reason given" : i.getReason();
            if (i.isDemo() && (p == null || !p.isDemo())) {
                c.suffix("(Demo)", Theme.DEMO);
            }
            return c.sub(sub);
        }).column("Date", 140, false, i -> Cell.muted(Format.date(i.getDate())))
                .column("Status", 210, false, i -> {
                    Cell c;
                    String age = "  \u00b7  " + Format.age(i.getAgeDays());
                    if (i.isPaid()) {
                        c = Cell.pill("Paid", Theme.MUTED);
                    } else if (i.getDirection() == Iou.Direction.THEY_OWE_ME) {
                        c = Cell.pill("Owes you" + age, Theme.GREEN);
                    } else {
                        c = Cell.pill("You owe" + age, Theme.RED);
                    }
                    return c;
                }).column("Amount", 190, true, i -> {
                    if (i.isPaid()) {
                        return Cell.money(Theme.money(i.getCurrency(), i.getAmount()), Theme.MUTED)
                                .sub(i.getRepayments().isEmpty() ? null
                                        : "Paid " + Format.date(i.getRepayments().get(i.getRepayments().size() - 1).getDate()));
                    }
                    Cell c = Cell.money(Theme.money(i.getCurrency(), i.getRemaining()),
                            i.getDirection() == Iou.Direction.THEY_OWE_ME ? Theme.GREEN : Theme.RED);
                    if (i.getPaid() > 0.005) {
                        c.sub("left of " + Theme.money(i.getCurrency(), i.getAmount()));
                    }
                    return c;
                })
                .sort("Date (newest first)", Comparator.comparing(Iou::getDate).reversed())
                .sort("Date (oldest first)", Comparator.comparing(Iou::getDate))
                .sort("Oldest open first", Comparator.comparing((Iou i) -> i.isPaid()).thenComparing(Iou::getDate))
                .sort("Amount (high to low)", Comparator.comparingDouble(Iou::getRemaining).reversed())
                .sort("Amount (low to high)", Comparator.comparingDouble(Iou::getRemaining))
                .sort("Person (A to Z)", Comparator.comparing((Iou i) -> gui.getData().nameOf(i.getPersonId()).toLowerCase()))
                .sort("Recently edited", Comparator.comparing(Iou::getModified).reversed())
                .customOrder((moving, before) -> gui.getData().moveIous(moving, before))
                .action("Mark paid", LineIcon.Shape.CHECK, false, items -> markPaid(items))
                .action("Delete", LineIcon.Shape.TRASH, true, items -> delete(items))
                .colours(items -> gui.changed())
                .onOpen(items -> IouDialog.edit(gui, items.get(0)))
                .onChange(() -> gui.changed());

        show = new SegmentedControl("Open", "Paid", "All");
        show.addActionListener(e -> applyFilter());
        search = new FlatTextField("Search", 12);
        search.setPreferredSize(new Dimension(180, 38));
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        tools.setOpaque(false);
        tools.add(search);
        tools.add(show);
        list.setToolbar(tools);
        applyFilter();

        add(statRow(owedCard, oweCard, openCard), BorderLayout.NORTH);
        add(list, BorderLayout.CENTER);
    }

    private Person person(Iou i) {
        return gui.getData().findPerson(i.getPersonId());
    }

    private void applyFilter() {
        final String mode = show.getSelected();
        final String text = search.getText().trim().toLowerCase();
        list.setFilter(i -> {
            if (mode.equals("Open") && i.isPaid()) {
                return false;
            }
            if (mode.equals("Paid") && !i.isPaid()) {
                return false;
            }
            if (!text.isEmpty()) {
                String hay = (gui.getData().nameOf(i.getPersonId()) + " " + i.getReason()).toLowerCase();
                return hay.contains(text);
            }
            return true;
        });
        list.setEmptyText(mode.equals("Paid") ? "Nothing paid back yet" : "No IOUs yet",
                mode.equals("Paid") ? "IOUs you mark as paid move here, with their payment dates."
                        : "Use New IOU when someone owes you money, or you owe them. No group needed.");
    }

    private void markPaid(final List<Iou> items) {
        if (items.size() == 1) {
            if (items.get(0).isPaid()) {
                Dialogs.info(gui, "Already paid", "This IOU is already fully paid.");
                return;
            }
            IouDialog.markPaid(gui, items.get(0));
            return;
        }
        int open = 0;
        for (Iou i : items) {
            if (!i.isPaid()) {
                open++;
            }
        }
        if (open == 0) {
            Dialogs.info(gui, "Already paid", "All of the selected IOUs are already paid.");
            return;
        }
        if (Dialogs.confirm(gui, "Mark " + open + " IOUs as paid?",
                "Each one is marked as paid in full today. To record a part payment, open a single IOU instead.",
                "Mark paid", false)) {
            gui.undoable(open + " IOUs marked as paid", () -> {
                for (Iou i : items) {
                    i.payInFull(LocalDate.now());
                }
            });
        }
    }

    private void delete(final List<Iou> items) {
        String what = items.size() == 1 ? "this IOU" : items.size() + " IOUs";
        if (Dialogs.confirm(gui, "Delete " + what + "?", IouDialog.deleteMessage(gui.getData(), items),
                items.stream().anyMatch(i -> !i.isPaid()) ? "Delete anyway" : "Delete", true)) {
            gui.undoable("Deleted " + what, () -> {
                for (Iou i : items) {
                    gui.getData().removeIou(i);
                }
            });
        }
    }

    @Override
    public String title() {
        return "IOUs";
    }

    @Override
    public String subtitle() {
        return "One-to-one money between you and someone else, outside any group.";
    }

    @Override
    public void refresh() {
        AppData data = gui.getData();
        Map<String, Double> owed = new HashMap<String, Double>();
        Map<String, Double> owe = new HashMap<String, Double>();
        int open = 0;
        int paid = 0;
        for (Iou i : data.getIous()) {
            if (i.isPaid()) {
                paid++;
                continue;
            }
            open++;
            Map<String, Double> target = i.getDirection() == Iou.Direction.THEY_OWE_ME ? owed : owe;
            Double old = target.get(i.getCurrency());
            target.put(i.getCurrency(), (old == null ? 0 : old) + i.getRemaining());
        }
        owedCard.setMoney(ordered(owed), Theme.GREEN, "Nothing");
        oweCard.setMoney(ordered(owe), Theme.RED, "Nothing");
        openCard.setValue(String.valueOf(open), Theme.TEXT);
        openCard.setHint(paid + " paid back");
        list.setItems(data.getIous());
    }

    static Map<String, Double> ordered(Map<String, Double> raw) {
        Map<String, Double> out = new java.util.LinkedHashMap<String, Double>();
        for (String c : AppData.CURRENCIES) {
            if (raw.containsKey(c) && raw.get(c) > 0.005) {
                out.put(c, raw.get(c));
            }
        }
        return out;
    }
}
