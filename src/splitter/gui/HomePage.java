package splitter.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.Comparator;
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
import splitter.model.Iou;
import splitter.model.LedgerEntry;
import splitter.model.Person;
import splitter.model.Summary;

public class HomePage extends Page {
    private static final long serialVersionUID = 1L;

    private StatCard owedCard;
    private StatCard oweCard;
    private StatCard spentCard;
    private StatCard iouCard;
    private ListView<Person> list;
    private FlatTextField search;
    private SegmentedControl show;

    public HomePage(final MainGUI gui) {
        super(gui);
        RoundedButton add = new RoundedButton("Add person", RoundedButton.Kind.PRIMARY, LineIcon.Shape.PLUS);
        add.addActionListener(e -> PersonDialog.create(gui));
        actions.add(add);

        owedCard = new StatCard("You're owed");
        oweCard = new StatCard("You owe");
        spentCard = new StatCard("You spent this month");
        iouCard = new StatCard("Open IOUs");

        list = new ListView<Person>("No people yet",
                "Add a person, or they'll appear here when you add them to an IOU or a group.");
        list.column("Person", 300, false, p -> Cell.person(p, Format.links(gui.getData(), p)))
                .column("Balance", 0, false, p -> Cell.pills(Format.balancePills(sum().netOf(p.getId()), p.isSelf())))
                .column("Updated", 150, true, p -> Cell.muted(Format.ago(sum().lastActivity(p.getId()))))
                .customOrder((moving, before) -> gui.getData().movePeople(moving, before))
                .sort("Amount (high to low)", Comparator.comparingDouble((Person p) -> sum().sortValue(p.getId())).reversed())
                .sort("Amount (low to high)", Comparator.comparingDouble((Person p) -> sum().sortValue(p.getId())))
                .sort("Name (A to Z)", Comparator.comparing((Person p) -> p.getName().toLowerCase()))
                .sort("Name (Z to A)", Comparator.comparing((Person p) -> p.getName().toLowerCase()).reversed())
                .sort("Oldest debt first", Comparator.comparing((Person p) -> {
                    java.time.LocalDate d = sum().oldestOpen(p.getId());
                    return d == null ? java.time.LocalDate.MAX : d;
                }))
                .sort("Recently updated", Comparator.comparing((Person p) -> sum().lastActivity(p.getId())).reversed())
                .sort("Least recently updated", Comparator.comparing((Person p) -> sum().lastActivity(p.getId())))
                .action("Settle up", LineIcon.Shape.CHECK, false, items -> gui.settleUp(items))
                .action("Remove", LineIcon.Shape.TRASH, true, items -> gui.deletePeople(items))
                .colours(items -> gui.changed())
                .onOpen(items -> gui.openPerson(items.get(0)))
                .onChange(() -> gui.changed());

        search = new FlatTextField("Search people", 14);
        search.setPreferredSize(new Dimension(210, 38));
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
        show = new SegmentedControl("Everyone", "Owes", "Is owed", "Settled");
        show.addActionListener(e -> applyFilter());
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        tools.setOpaque(false);
        tools.add(search);
        tools.add(show);
        list.setToolbar(tools);

        add(statRow(owedCard, oweCard, spentCard, iouCard), BorderLayout.NORTH);
        add(list, BorderLayout.CENTER);
    }

    private Summary sum() {
        return gui.summary();
    }

    private void applyFilter() {
        final String text = search.getText().trim().toLowerCase();
        final String mode = show.getSelected();
        list.setFilter(p -> {
            if (!text.isEmpty() && !p.getDisplayName().toLowerCase().contains(text)) {
                return false;
            }
            Map<String, Double> net = sum().netOf(p.getId());
            if (mode.equals("Owes")) {
                return net.values().stream().anyMatch(v -> v < 0);
            } else if (mode.equals("Is owed")) {
                return net.values().stream().anyMatch(v -> v > 0);
            } else if (mode.equals("Settled")) {
                return net.isEmpty();
            }
            return true;
        });
    }

    @Override
    public String title() {
        String name = gui.getData().getSelf().getName();
        return name.isEmpty() ? "Home" : "Hi, " + name;
    }

    @Override
    public String subtitle() {
        return "Everyone you share money with, and where each person stands overall.";
    }

    @Override
    public void refresh() {
        Summary s = sum();
        owedCard.setMoney(s.owedToMe(), Theme.GREEN, "Nothing");
        owedCard.setHint("From IOUs and groups");
        oweCard.setMoney(s.iOwe(), Theme.RED, "Nothing");
        oweCard.setHint("From IOUs and groups");
        spentCard.setMoney(s.monthTotal(LedgerEntry.Type.EXPENSE), Theme.TEXT, "Nothing yet");
        spentCard.setHint("From your personal entries");
        int open = 0;
        int paid = 0;
        for (Iou i : gui.getData().getIous()) {
            if (i.isPaid()) {
                paid++;
            } else {
                open++;
            }
        }
        iouCard.setValue(String.valueOf(open), Theme.TEXT);
        iouCard.setHint(paid + " paid back");
        list.setItems(gui.getData().getPeople());
    }
}
