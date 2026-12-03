package splitter.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JPanel;

import splitter.gui.widgets.Cell;
import splitter.gui.widgets.LineIcon;
import splitter.gui.widgets.ListView;
import splitter.gui.widgets.RoundedButton;
import splitter.gui.widgets.SegmentedControl;
import splitter.gui.widgets.StatCard;
import splitter.model.SavingsGoal;

public class SavingsPage extends Page {
    private static final long serialVersionUID = 1L;

    private StatCard savedCard;
    private StatCard activeCard;
    private StatCard doneCard;
    private ListView<SavingsGoal> list;
    private SegmentedControl show;

    public SavingsPage(final MainGUI gui) {
        super(gui);
        RoundedButton add = new RoundedButton("New goal", RoundedButton.Kind.PRIMARY, LineIcon.Shape.PLUS);
        add.addActionListener(e -> GoalDialog.create(gui));
        actions.add(add);

        savedCard = new StatCard("Saved so far");
        activeCard = new StatCard("Active goals");
        doneCard = new StatCard("Completed");

        list = new ListView<SavingsGoal>("No savings goals yet",
                "Create a goal for something you're saving up for, then add money as you put it aside.");
        list.column("Goal", 0, false, g -> Cell.item(g, g.getName(), GoalDialog.deadlineText(g)))
                .column("Progress", 330, false, g -> {
                    java.awt.Color c = g.isClosed() ? Theme.MUTED : (g.isReached() ? Theme.GREEN : Theme.ACCENT);
                    return Cell.progress(g.getProgress(), c, Theme.money(g.getCurrency(), g.getSaved()) + "  of  "
                            + Theme.money(g.getCurrency(), g.getTarget()), Math.round(g.getProgress() * 100) + "%");
                })
                .column("Left", 180, true, g -> {
                    double left = g.getTarget() - g.getSaved();
                    if (left <= 0.005) {
                        return Cell.money("Reached", Theme.GREEN).sub(left < -0.005
                                ? Theme.money(g.getCurrency(), -left) + " extra" : null);
                    }
                    return Cell.money(Theme.money(g.getCurrency(), left), Theme.TEXT).sub("to go");
                })
                .customOrder((moving, before) -> gui.getData().moveGoals(moving, before))
                .sort("Progress (most first)", Comparator.comparingDouble(SavingsGoal::getProgress).reversed())
                .sort("Progress (least first)", Comparator.comparingDouble(SavingsGoal::getProgress))
                .sort("Deadline (soonest first)", Comparator.comparing(
                        (SavingsGoal g) -> g.getDeadline() == null ? LocalDate.MAX : g.getDeadline()))
                .sort("Name (A to Z)", Comparator.comparing((SavingsGoal g) -> g.getName().toLowerCase()))
                .sort("Recently edited", Comparator.comparing(SavingsGoal::getModified).reversed())
                .action("Add money", LineIcon.Shape.PLUS, false, items -> addMoney(items))
                .action("Close or reopen", LineIcon.Shape.CHECK, false, items -> GoalDialog.toggleClosed(gui, items))
                .action("Delete", LineIcon.Shape.TRASH, true, items -> delete(items))
                .colours(items -> gui.changed())
                .onOpen(items -> GoalDialog.edit(gui, items.get(0)))
                .onChange(() -> gui.changed());

        show = new SegmentedControl("Active", "Completed", "All");
        show.addActionListener(e -> applyFilter());
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        tools.setOpaque(false);
        tools.add(show);
        list.setToolbar(tools);
        applyFilter();

        add(statRow(savedCard, activeCard, doneCard), BorderLayout.NORTH);
        add(list, BorderLayout.CENTER);
    }

    private void applyFilter() {
        final String mode = show.getSelected();
        list.setFilter(g -> mode.equals("All") || (mode.equals("Active") != g.isClosed()));
        list.setEmptyText(mode.equals("Completed") ? "No completed goals yet" : "No savings goals yet",
                mode.equals("Completed") ? "Close a goal when you're done with it, and it moves here."
                        : "Create a goal for something you're saving up for, then add money as you put it aside.");
    }

    private void addMoney(List<SavingsGoal> items) {
        if (items.size() != 1) {
            Dialogs.info(gui, "Pick one goal", "Select a single goal to add money to it.");
            return;
        }
        if (items.get(0).isClosed()) {
            Dialogs.info(gui, "This goal is closed", "Reopen it first if you want to add more money.");
            return;
        }
        GoalDialog.contribute(gui, items.get(0));
    }

    private void delete(final List<SavingsGoal> items) {
        String what = items.size() == 1 ? items.get(0).getName() : items.size() + " goals";
        gui.undoable("Deleted " + what, () -> {
            for (SavingsGoal g : items) {
                gui.getData().removeGoal(g);
            }
        });
    }

    @Override
    public String title() {
        return "Savings";
    }

    @Override
    public String subtitle() {
        return "Goals you're putting money aside for. They don't count as spending.";
    }

    @Override
    public void refresh() {
        Map<String, Double> saved = new HashMap<String, Double>();
        int active = 0;
        int reached = 0;
        int done = 0;
        for (SavingsGoal g : gui.getData().getGoals()) {
            if (g.isClosed()) {
                done++;
                continue;
            }
            active++;
            if (g.isReached()) {
                reached++;
            }
            Double old = saved.get(g.getCurrency());
            saved.put(g.getCurrency(), (old == null ? 0 : old) + g.getSaved());
        }
        savedCard.setMoney(IousPage.ordered(saved), Theme.GREEN, "Nothing yet");
        savedCard.setHint("Across active goals");
        activeCard.setValue(String.valueOf(active), Theme.TEXT);
        activeCard.setHint(reached == 0 ? "None reached yet" : reached + " reached their target");
        doneCard.setValue(String.valueOf(done), Theme.TEXT);
        doneCard.setHint("Closed goals");
        list.setItems(gui.getData().getGoals());
    }
}
