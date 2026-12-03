package splitter.gui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComponent;
import javax.swing.JPanel;

import splitter.gui.widgets.StatCard;

public abstract class Page extends JPanel implements Refreshable {
    private static final long serialVersionUID = 1L;

    protected MainGUI gui;
    protected List<JComponent> actions;

    public Page(MainGUI gui) {
        super(new BorderLayout(0, 22));
        this.gui = gui;
        this.actions = new ArrayList<JComponent>();
        setOpaque(false);
    }

    public abstract String title();

    public abstract String subtitle();

    public List<JComponent> actions() {
        return actions;
    }

    protected JPanel statRow(StatCard... cards) {
        JPanel row = new JPanel(new GridLayout(1, cards.length, 16, 0));
        row.setOpaque(false);
        for (StatCard c : cards) {
            row.add(c);
        }
        return row;
    }

    @Override
    public abstract void refresh();
}
