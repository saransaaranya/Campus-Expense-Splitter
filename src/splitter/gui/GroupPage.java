package splitter.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import javax.swing.JPanel;

import splitter.exception.SplitterException;
import splitter.gui.widgets.AvatarIcon;
import splitter.gui.widgets.Cell;
import splitter.gui.widgets.LineIcon;
import splitter.gui.widgets.ListView;
import splitter.gui.widgets.RoundedButton;
import splitter.gui.widgets.SegmentedControl;
import splitter.gui.widgets.StatCard;
import splitter.model.AppData;
import splitter.model.Debt;
import splitter.model.Expense;
import splitter.model.Group;
import splitter.model.Person;
import splitter.model.Settlement;

public class GroupPage extends Page {
    private static final long serialVersionUID = 1L;

    private static final String[] TABS = { "Expenses", "Members", "Who owes whom", "Paid back" };

    private Group group;
    private StatCard totalCard;
    private StatCard youCard;
    private StatCard countCard;
    private StatCard leftCard;
    private SegmentedControl tabs;
    private CardLayout cards;
    private JPanel cardArea;
    private ListView<Expense> expenses;
    private ListView<Person> members;
    private ListView<Debt> debts;
    private ListView<Settlement> payments;
    private RoundedButton addYou;
    private JPanel[] bars;

    public GroupPage(final MainGUI gui) {
        super(gui);
        RoundedButton delete = new RoundedButton("", RoundedButton.Kind.QUIET_DANGER, LineIcon.Shape.TRASH)
                .iconOnly("Delete group");
        delete.addActionListener(e -> gui.deleteGroup(group));
        RoundedButton edit = new RoundedButton("Edit group", RoundedButton.Kind.SECONDARY, LineIcon.Shape.EDIT);
        edit.addActionListener(e -> {
            if (GroupDialog.edit(gui, group)) {
                gui.changed();
            }
        });
        RoundedButton add = new RoundedButton("Add expense", RoundedButton.Kind.PRIMARY, LineIcon.Shape.PLUS);
        add.addActionListener(e -> addExpense());
        actions.add(delete);
        actions.add(edit);
        actions.add(add);

        totalCard = new StatCard("Total spent");
        youCard = new StatCard("Your position");
        countCard = new StatCard("Expenses");
        leftCard = new StatCard("Still to pay back");

        tabs = new SegmentedControl(TABS);
        bars = new JPanel[TABS.length];
        for (int i = 0; i < bars.length; i++) {
            bars[i] = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            bars[i].setOpaque(false);
        }
        buildExpenses();
        buildMembers();
        buildDebts();
        buildPayments();
        tabs.addActionListener(e -> showTab(tabs.getSelected()));
        cards = new CardLayout();
        cardArea = new JPanel(cards);
        cardArea.setOpaque(false);
        cardArea.add(expenses, TABS[0]);
        cardArea.add(members, TABS[1]);
        cardArea.add(debts, TABS[2]);
        cardArea.add(payments, TABS[3]);

        showTab(TABS[0]);
        add(statRow(totalCard, youCard, countCard, leftCard), BorderLayout.NORTH);
        add(cardArea, BorderLayout.CENTER);
    }

    private void showTab(String name) {
        for (int i = 0; i < TABS.length; i++) {
            if (TABS[i].equals(name)) {
                bars[i].add(tabs, 0);
                tabs.setSelectedIndex(i);
                bars[i].revalidate();
                bars[i].repaint();
            }
        }
        cards.show(cardArea, name);
    }

    private AppData data() {
        return gui.getData();
    }

    private String cur() {
        return group == null ? "" : group.getCurrency();
    }

    private void buildExpenses() {
        expenses = new ListView<Expense>("No expenses yet", "Add the first one with Add expense.");
        expenses.column("Expense", 0, false, e -> Cell.item(e, e.getDescription(),
                e.getCategory() + "  \u00b7  " + e.getSplitName() + " split  \u00b7  " + e.getDetails()))
                .column("Paid by", 210, false, e -> {
                    Person p = data().findPerson(e.getPaidBy());
                    return Cell.name(p).icon(p == null ? null : new AvatarIcon(p, 26));
                })
                .column("Date", 130, false, e -> Cell.muted(Format.date(e.getDate())))
                .column("Amount", 180, true, e -> {
                    Cell c = Cell.money(Theme.money(cur(), e.getTotalAmount()), Theme.TEXT);
                    String me = data().getSelf().getId();
                    if (e.getSharedWith().contains(me)) {
                        c.sub("Your share " + Theme.money(cur(), e.getShareOf(me)));
                    }
                    return c;
                })
                .sort("Date (newest first)", Comparator.comparing(Expense::getDate).reversed())
                .sort("Date (oldest first)", Comparator.comparing(Expense::getDate))
                .sort("Amount (high to low)", Comparator.comparingDouble(Expense::getTotalAmount).reversed())
                .sort("Amount (low to high)", Comparator.comparingDouble(Expense::getTotalAmount))
                .sort("Description (A to Z)", Comparator.comparing((Expense e) -> e.getDescription().toLowerCase()))
                .sort("Recently edited", Comparator.comparing(Expense::getModified).reversed())
                .customOrder((moving, before) -> group.moveExpenses(moving, before))
                .action("Delete", LineIcon.Shape.TRASH, true, items -> deleteExpenses(items))
                .colours(items -> gui.changed())
                .onOpen(items -> editExpense(items.get(0)))
                .onChange(() -> gui.changed());
        expenses.setToolbar(bars[0]);
    }

    private void buildMembers() {
        members = new ListView<Person>("No members yet", "Add the people who share expenses in this group.");
        members.column("Member", 0, false, p -> Cell.person(p, null))
                .column("Paid", 160, true, p -> Cell.money(Theme.money(cur(), group.getTotalPaid(p.getId())), Theme.TEXT))
                .column("Share", 160, true, p -> Cell.money(Theme.money(cur(), group.getTotalShare(p.getId())), Theme.MUTED))
                .column("Balance in group", 230, true, p -> {
                    Double v = group.calculateBalances().get(p.getId());
                    double b = v == null ? 0 : v;
                    if (b > 0.009) {
                        return Cell.pill((p.isSelf() ? "You're owed " : "Is owed ") + Theme.money(cur(), b), Theme.GREEN);
                    } else if (b < -0.009) {
                        return Cell.pill((p.isSelf() ? "You owe " : "Owes ") + Theme.money(cur(), -b), Theme.RED);
                    }
                    return Cell.pill("Settled up", Theme.MUTED);
                })
                .customOrder((moving, before) -> {
                    List<String> ids = new ArrayList<String>();
                    for (Person p : moving) {
                        ids.add(p.getId());
                    }
                    group.moveMembers(ids, before == null ? null : before.getId());
                })
                .sort("Name (A to Z)", Comparator.comparing((Person p) -> p.getName().toLowerCase()))
                .sort("Name (Z to A)", Comparator.comparing((Person p) -> p.getName().toLowerCase()).reversed())
                .sort("Balance (high to low)", Comparator.comparingDouble((Person p) -> balance(p)).reversed())
                .sort("Balance (low to high)", Comparator.comparingDouble((Person p) -> balance(p)))
                .action("Remove from group", LineIcon.Shape.TRASH, true, items -> removeMembers(items))
                .colours(items -> gui.changed())
                .onOpen(items -> gui.openPerson(items.get(0)))
                .onChange(() -> gui.changed());

        RoundedButton add = new RoundedButton("Add member", RoundedButton.Kind.SECONDARY, LineIcon.Shape.PLUS).small();
        add.addActionListener(e -> addMember());
        addYou = new RoundedButton("Add me", RoundedButton.Kind.GHOST, LineIcon.Shape.USER).small();
        addYou.addActionListener(e -> {
            try {
                group.addMember(data().getSelf().getId());
                gui.changed();
            } catch (SplitterException ex) {
                gui.showError(ex.getMessage());
            }
        });
        bars[1].add(add);
        bars[1].add(addYou);
        members.setToolbar(bars[1]);
    }

    private double balance(Person p) {
        Double v = group.calculateBalances().get(p.getId());
        return v == null ? 0 : v;
    }

    private void buildDebts() {
        debts = new ListView<Debt>("Everyone is settled up", "Nothing is owed in this group right now.");
        debts.column("Owes", 0, false, d -> person(d.getFrom()))
                .column("Is owed", 0, false, d -> person(d.getTo()))
                .column("Amount", 200, true, d -> Cell.money(Theme.money(cur(), d.getAmount()), Theme.AMBER))
                .sort("Amount (high to low)", Comparator.comparingDouble(Debt::getAmount).reversed())
                .sort("Amount (low to high)", Comparator.comparingDouble(Debt::getAmount))
                .sort("Name (A to Z)", Comparator.comparing((Debt d) -> data().nameOf(d.getFrom()).toLowerCase()))
                .pinTop(d -> false)
                .action("Mark paid", LineIcon.Shape.CHECK, false, items -> payDebts(items))
                .onOpen(items -> payDebts(items));
        bars[2].add(Theme.label("Double-click a row to mark it paid.", Theme.regular(12.5f), Theme.MUTED));
        debts.setToolbar(bars[2]);
    }

    private Cell person(String id) {
        Person p = data().findPerson(id);
        return p == null ? Cell.text("Unknown") : Cell.person(p, null);
    }

    private void buildPayments() {
        payments = new ListView<Settlement>("Nothing paid back yet",
                "Payments you mark as paid in \"Who owes whom\" show up here.");
        payments.column("Paid by", 0, false, s -> person(s.getFrom()))
                .column("Paid to", 0, false, s -> person(s.getTo()))
                .column("Date", 140, false, s -> Cell.muted(Format.date(s.getDate())))
                .column("Amount", 180, true, s -> Cell.money(Theme.money(cur(), s.getAmount()), Theme.GREEN))
                .sort("Date (newest first)", Comparator.comparing(Settlement::getDate).reversed())
                .sort("Date (oldest first)", Comparator.comparing(Settlement::getDate))
                .sort("Amount (high to low)", Comparator.comparingDouble(Settlement::getAmount).reversed())
                .sort("Amount (low to high)", Comparator.comparingDouble(Settlement::getAmount))
                .sort("Paid by (A to Z)", Comparator.comparing((Settlement s) -> data().nameOf(s.getFrom()).toLowerCase())
                        .thenComparing(Settlement::getDate))
                .action("Remove payment", LineIcon.Shape.TRASH, true, items -> undoPayments(items))
                .colours(items -> gui.changed())
                .onOpen(items -> editPayment(items.get(0)));
        payments.setToolbar(bars[3]);
    }

    public void setGroup(Group g) {
        if (g != group) {
            showTab(TABS[0]);
            expenses.clearSelection();
            members.clearSelection();
            debts.clearSelection();
            payments.clearSelection();
        }
        this.group = g;
    }

    private void addExpense() {
        if (group.getMemberIds().isEmpty()) {
            gui.showError("Add at least one member to the group first.");
            showTab(TABS[1]);
            return;
        }
        AddExpenseDialog d = new AddExpenseDialog(gui, group, null);
        Dialogs.present(d);
        if (d.isSaved()) {
            gui.changed();
        }
    }

    private void editExpense(Expense e) {
        AddExpenseDialog d = new AddExpenseDialog(gui, group, e);
        Dialogs.present(d);
        if (d.isSaved()) {
            gui.changed();
        }
    }

    private void deleteExpenses(final List<Expense> items) {
        String what = items.size() == 1 ? "\"" + items.get(0).getDescription() + "\"" : items.size() + " expenses";
        final Group g = group;
        gui.undoable("Deleted " + what, () -> {
            for (Expense e : items) {
                g.removeExpense(e);
            }
        });
    }

    private void addMember() {
        final PersonField pf = new PersonField(data(), gui.summary(), group.getMemberIds(), true);
        JPanel body = PersonDialog.column();
        body.add(PersonDialog.left(Theme.fieldLabel("Name")));
        body.add(PersonDialog.left(pf));
        boolean ok = Dialogs.edit(gui, "Add member", "Pick someone you already track, or type a new name.", body, "Add",
                null, () -> {
                    Person p = PersonField.resolve(pf, data(), gui.summary(), pf);
                    if (group.hasMember(p.getId())) {
                        throw new IllegalArgumentException(p.getDisplayName() + " is already in this group.");
                    }
                    gui.commitPerson(p);
                    group.addMember(p.getId());
                });
        if (ok) {
            gui.changed();
        }
    }

    private void removeMembers(final List<Person> items) {
        final List<String> kept = new ArrayList<String>();
        final Group g = group;
        gui.undoable("Removed " + (items.size() == 1 ? items.get(0).getDisplayName() : items.size() + " members")
                + " from " + g.getName(), () -> {
                    for (Person p : items) {
                        try {
                            g.removeMember(p.getId());
                        } catch (SplitterException e) {
                            kept.add(p.getDisplayName());
                        }
                    }
                });
        if (!kept.isEmpty()) {
            Dialogs.info(gui, "Some members were kept", String.join(", ", kept)
                    + (kept.size() == 1 ? " is" : " are") + " part of an expense or payment in this group, so removing "
                    + "them would change the balances. Delete those expenses first.");
        }
    }

    private void payDebts(final List<Debt> items) {
        if (items.size() == 1) {
            final Debt d = items.get(0);
            String desc = "<b>" + data().nameOf(d.getFrom()) + "</b> owes <b>" + data().nameOf(d.getTo()) + " "
                    + Theme.money(cur(), d.getAmount()) + "</b> in " + group.getName() + ".";
            Object snap = gui.checkpoint();
            if (PayDialog.show(gui, "Mark as paid", desc, cur(), d.getAmount(), d.getAmount(), LocalDate.now(),
                    "Mark paid", (value, when) -> group.recordPayment(d.getFrom(), d.getTo(), value, when))) {
                gui.committed("Payment recorded", snap);
            }
            return;
        }
        if (Dialogs.confirm(gui, "Mark " + items.size() + " payments as paid?",
                "Each one is recorded as paid in full today.", "Mark paid", false)) {
            final Group g = group;
            gui.undoable(items.size() + " payments recorded", () -> {
                for (Debt d : items) {
                    g.recordPayment(d.getFrom(), d.getTo(), d.getAmount(), LocalDate.now());
                }
            });
        }
    }

    private void editPayment(final Settlement s) {
        double max = group.maxPayment(s.getFrom(), s.getTo()) + s.getAmount();
        String desc = "<b>" + data().nameOf(s.getFrom()) + "</b> paid <b>" + data().nameOf(s.getTo()) + "</b> in "
                + group.getName() + ".";
        if (PayDialog.show(gui, "Edit payment", desc, cur(), max, s.getAmount(), s.getDate(), "Save",
                (value, when) -> group.updatePayment(s, value, when))) {
            gui.changed();
        }
    }

    private void undoPayments(final List<Settlement> items) {
        String what = items.size() == 1 ? "1 payment" : items.size() + " payments";
        final Group g = group;
        gui.undoable("Removed " + what + " (owed again)", () -> {
            for (Settlement s : items) {
                g.removePayment(s);
            }
        });
    }

    @Override
    public String title() {
        return group == null ? "" : group.getLabel();
    }

    @Override
    public String subtitle() {
        if (group == null) {
            return "";
        }
        int n = group.getMemberIds().size();
        return "Amounts in " + group.getCurrency() + "   \u00b7   " + n + (n == 1 ? " member" : " members")
                + "   \u00b7   created " + Format.date(group.getCreated().toLocalDate());
    }

    @Override
    public void refresh() {
        if (group == null) {
            return;
        }
        String me = data().getSelf().getId();
        totalCard.setValue(Theme.money(cur(), group.getTotalSpending()), Theme.TEXT);
        int paidCount = group.getSettlements().size();
        totalCard.setHint(paidCount + (paidCount == 1 ? " payment recorded" : " payments recorded"));
        Map<String, Double> balances = group.calculateBalances();
        if (!group.hasMember(me)) {
            youCard.setValue("Not a member", Theme.MUTED);
            youCard.setHint("Use Add me in Members");
        } else {
            double b = balances.get(me);
            if (b > 0.009) {
                youCard.setValue(Theme.money(cur(), b), Theme.GREEN);
                youCard.setHint("You're owed this");
            } else if (b < -0.009) {
                youCard.setValue(Theme.money(cur(), -b), Theme.RED);
                youCard.setHint("You owe this");
            } else {
                youCard.setValue("Settled up", Theme.GREEN);
                youCard.setHint("Nothing owed either way");
            }
        }
        countCard.setValue(String.valueOf(group.getExpenses().size()), Theme.TEXT);
        countCard.setHint(group.getMemberIds().size() + " members");
        double left = group.getOutstanding();
        leftCard.setValue(left > 0.009 ? Theme.money(cur(), left) : "All settled", left > 0.009 ? Theme.AMBER : Theme.GREEN);
        int togo = group.getSettlementPlan().size();
        leftCard.setHint(togo == 0 ? "Nothing left to pay" : togo + (togo == 1 ? " payment to go" : " payments to go"));

        addYou.setVisible(!group.hasMember(me));
        expenses.setItems(group.getExpenses());
        List<Person> people = new ArrayList<Person>();
        for (String id : group.getMemberIds()) {
            Person p = data().findPerson(id);
            if (p != null) {
                people.add(p);
            }
        }
        members.setItems(people);
        debts.setItems(group.getSettlementPlan());
        payments.setItems(group.getSettlements());
    }
}
