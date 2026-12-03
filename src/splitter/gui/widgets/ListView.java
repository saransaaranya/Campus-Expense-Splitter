package splitter.gui.widgets;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JLayeredPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;

import splitter.gui.Theme;
import splitter.model.ColorTag;
import splitter.model.Person;
import splitter.model.TrackedItem;

public class ListView<T> extends JPanel {
    private static final long serialVersionUID = 1L;

    public static final String CUSTOM = "Custom order";

    public interface CellFn<T> {
        Cell cell(T item);
    }

    public interface Filter<T> {
        boolean keep(T item);
    }

    public interface Mover<T> {
        void move(List<T> moving, T before);
    }

    public interface Handler<T> {
        void run(List<T> items);
    }

    private static class Column<T> {
        String header;
        int width;
        boolean right;
        CellFn<T> fn;
    }

    private static class Action<T> {
        String label;
        LineIcon.Shape icon;
        boolean danger;
        Handler<T> handler;
    }

    private List<T> all;
    private List<T> shown;
    private List<Column<T>> columns;
    private Map<String, Comparator<T>> sorts;
    private List<Action<T>> actions;
    private Filter<T> filter;
    private Filter<T> pinTop;
    private Mover<T> mover;
    private Handler<T> onOpen;
    private Handler<T> onColour;
    private Runnable onChange;
    private String emptyTitle;
    private String emptyHint;

    private JTable table;
    private Model model;
    private JComboBox<String> sortBox;
    private JPanel toolbarSlot;
    private CardLayout topCards;
    private JPanel top;
    private JLabel selectionLabel;
    private JPanel selectionButtons;
    private int hoverRow = -1;
    private int pressRow = -1;
    private boolean pressKeepsGroup;
    private Point pressPoint;
    private boolean dragging;
    private boolean canMove;
    private int dropIndex = -1;
    private List<T> dragItems = new ArrayList<T>();
    private Ghost ghost;
    private Point grabOffset;
    private Point lastDrag;
    private Timer scroller;
    private boolean adjusting;

    public ListView(String emptyTitle, String emptyHint) {
        super(new BorderLayout(0, 14));
        setOpaque(false);
        this.emptyTitle = emptyTitle;
        this.emptyHint = emptyHint;
        this.all = new ArrayList<T>();
        this.shown = new ArrayList<T>();
        this.columns = new ArrayList<Column<T>>();
        this.sorts = new LinkedHashMap<String, Comparator<T>>();
        this.actions = new ArrayList<Action<T>>();
        this.filter = new Filter<T>() {
            @Override
            public boolean keep(T item) {
                return true;
            }
        };
        this.pinTop = new Filter<T>() {
            @Override
            public boolean keep(T item) {
                return item instanceof Person && ((Person) item).isSelf();
            }
        };

        model = new Model();
        table = new JTable(model) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                paintDrag(g);
                paintEmpty(g);
            }

            @Override
            protected void processMouseEvent(MouseEvent e) {
                if (!handleMouse(e)) {
                    super.processMouseEvent(e);
                }
            }

            @Override
            protected void processMouseMotionEvent(MouseEvent e) {
                if (!handleMotion(e)) {
                    super.processMouseMotionEvent(e);
                }
            }
        };
        table.setOpaque(false);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setRowHeight(56);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.setDefaultRenderer(Object.class, new CellView());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !adjusting) {
                updateSelectionBar();
            }
        });
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row != hoverRow) {
                    hoverRow = row;
                    table.repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverRow = -1;
                table.repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0 && e.getClickCount() == 2 && onOpen != null && javax.swing.SwingUtilities.isLeftMouseButton(e)) {
                    List<T> one = new ArrayList<T>();
                    one.add(shown.get(row));
                    onOpen.run(one);
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                popup(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                popup(e);
            }
        };
        table.addMouseListener(mouse);
        table.addMouseMotionListener(mouse);
        table.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "clearSel");
        table.getActionMap().put("clearSel", new javax.swing.AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                if (dragging) {
                    finishDrag(false);
                } else {
                    table.clearSelection();
                }
            }
        });
        table.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "openRow");
        table.getActionMap().put("openRow", new javax.swing.AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                List<T> sel = getSelected();
                if (sel.size() == 1 && onOpen != null) {
                    onOpen.run(sel);
                }
            }
        });

        JTableHeader header = table.getTableHeader();
        header.setOpaque(false);
        header.setReorderingAllowed(false);
        header.setResizingAllowed(false);
        header.setPreferredSize(new Dimension(0, 42));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean sel, boolean focus,
                    int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, value, false, false, row, col);
                l.setText(value == null ? "" : value.toString().toUpperCase());
                l.setFont(Theme.tracked(Theme.semibold(11), 0.06f));
                l.setForeground(Theme.FAINT);
                l.setOpaque(false);
                boolean right = col < columns.size() && columns.get(col).right;
                l.setHorizontalAlignment(right ? SwingConstants.RIGHT : SwingConstants.LEFT);
                l.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                        BorderFactory.createEmptyBorder(0, col == 0 ? 22 : 16, 0, 18)));
                return l;
            }
        });

        sortBox = new JComboBox<String>();
        Styles.styleCombo(sortBox);
        sortBox.setPreferredSize(new Dimension(214, 38));
        sortBox.addActionListener(e -> {
            if (!adjusting) {
                apply();
            }
        });

        toolbarSlot = new JPanel(new BorderLayout());
        toolbarSlot.setOpaque(false);
        JPanel sortWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        sortWrap.setOpaque(false);
        sortWrap.add(Theme.label("Sort", Theme.medium(12.5f), Theme.MUTED));
        sortWrap.add(sortBox);
        JPanel tools = new JPanel(new BorderLayout(16, 0));
        tools.setOpaque(false);
        tools.add(toolbarSlot, BorderLayout.CENTER);
        tools.add(sortWrap, BorderLayout.EAST);

        selectionLabel = Theme.label("", Theme.semibold(13), Theme.TEXT);
        selectionButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        selectionButtons.setOpaque(false);
        RoundedButton clear = new RoundedButton("Clear selection", RoundedButton.Kind.GHOST, LineIcon.Shape.CLOSE).small();
        clear.addActionListener(e -> table.clearSelection());
        RoundedPanel selection = new RoundedPanel(new BorderLayout(14, 0), Theme.ACCENT_SOFT,
                Theme.mix(Theme.ACCENT, Theme.SURFACE, 0.35), 14);
        selection.setBorder(BorderFactory.createEmptyBorder(3, 16, 3, 6));
        JPanel selLeft = new JPanel(new BorderLayout(14, 0));
        selLeft.setOpaque(false);
        selLeft.add(selectionLabel, BorderLayout.WEST);
        selLeft.add(selectionButtons, BorderLayout.CENTER);
        selection.add(selLeft, BorderLayout.CENTER);
        selection.add(clear, BorderLayout.EAST);

        topCards = new CardLayout();
        top = new JPanel(topCards) {
            private static final long serialVersionUID = 1L;

            @Override
            public Dimension getPreferredSize() {
                return new Dimension(super.getPreferredSize().width, 44);
            }
        };
        top.setOpaque(false);
        top.add(tools, "tools");
        top.add(selection, "selection");

        RoundedPanel card = new RoundedPanel(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(4, 2, 8, 2));
        card.add(Styles.scroll(table), BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);
        add(card, BorderLayout.CENTER);
    }

    public ListView<T> column(String header, int width, boolean right, CellFn<T> fn) {
        Column<T> c = new Column<T>();
        c.header = header;
        c.width = width;
        c.right = right;
        c.fn = fn;
        columns.add(c);
        model.fireTableStructureChanged();
        for (int i = 0; i < columns.size(); i++) {
            TableColumn tc = table.getColumnModel().getColumn(i);
            int w = columns.get(i).width;
            if (w > 0) {
                tc.setMinWidth(w);
                tc.setMaxWidth(w);
                tc.setPreferredWidth(w);
            } else {
                tc.setMinWidth(120);
                tc.setPreferredWidth(300);
            }
        }
        return this;
    }

    public ListView<T> sort(String name, Comparator<T> comparator) {
        sorts.put(name, comparator);
        adjusting = true;
        sortBox.addItem(name);
        adjusting = false;
        return this;
    }

    public ListView<T> customOrder(Mover<T> mover) {
        this.mover = mover;
        sorts.put(CUSTOM, null);
        adjusting = true;
        sortBox.addItem(CUSTOM);
        adjusting = false;
        return this;
    }

    public ListView<T> action(String label, LineIcon.Shape icon, boolean danger, Handler<T> handler) {
        Action<T> a = new Action<T>();
        a.label = label;
        a.icon = icon;
        a.danger = danger;
        a.handler = handler;
        actions.add(a);
        return this;
    }

    public ListView<T> colours(Handler<T> afterChange) {
        this.onColour = afterChange;
        return this;
    }

    public ListView<T> onOpen(Handler<T> handler) {
        this.onOpen = handler;
        return this;
    }

    public ListView<T> onChange(Runnable r) {
        this.onChange = r;
        return this;
    }

    public ListView<T> rowHeight(int h) {
        table.setRowHeight(h);
        return this;
    }

    public ListView<T> pinTop(Filter<T> pin) {
        this.pinTop = pin;
        return this;
    }

    public void setToolbar(JComponent toolbar) {
        toolbarSlot.removeAll();
        toolbarSlot.add(toolbar, BorderLayout.WEST);
    }

    public void setFilter(Filter<T> filter) {
        this.filter = filter;
        apply();
    }

    public void setSortName(String name) {
        sortBox.setSelectedItem(name);
    }

    public String getSortName() {
        Object s = sortBox.getSelectedItem();
        return s == null ? "" : s.toString();
    }

    public void setEmptyText(String title, String hint) {
        this.emptyTitle = title;
        this.emptyHint = hint;
        table.repaint();
    }

    public void setItems(List<T> items) {
        all = new ArrayList<T>(items);
        apply();
    }

    public List<T> getShown() {
        return new ArrayList<T>(shown);
    }

    private boolean isCustom() {
        return CUSTOM.equals(sortBox.getSelectedItem());
    }

    private void apply() {
        List<T> selected = getSelected();
        List<T> pinned = new ArrayList<T>();
        List<T> rest = new ArrayList<T>();
        for (T item : all) {
            if (!filter.keep(item)) {
                continue;
            }
            if (pinTop.keep(item)) {
                pinned.add(item);
            } else {
                rest.add(item);
            }
        }
        Comparator<T> cmp = sorts.get(getSortName());
        if (cmp != null) {
            Collections.sort(rest, cmp);
        }
        shown = new ArrayList<T>(pinned);
        shown.addAll(rest);
        adjusting = true;
        model.fireTableDataChanged();
        for (T item : selected) {
            int row = indexOf(item);
            if (row >= 0) {
                table.addRowSelectionInterval(row, row);
            }
        }
        adjusting = false;
        updateSelectionBar();
    }

    private int indexOf(T item) {
        for (int i = 0; i < shown.size(); i++) {
            if (shown.get(i) == item) {
                return i;
            }
        }
        return -1;
    }

    public List<T> getSelected() {
        List<T> result = new ArrayList<T>();
        if (table == null) {
            return result;
        }
        for (int row : table.getSelectedRows()) {
            if (row < shown.size()) {
                result.add(shown.get(row));
            }
        }
        return result;
    }

    public void clearSelection() {
        table.clearSelection();
    }

    private void updateSelectionBar() {
        final List<T> selected = getSelected();
        if (selected.isEmpty()) {
            topCards.show(top, "tools");
            return;
        }
        selectionLabel.setText(selected.size() + " selected");
        selectionButtons.removeAll();
        for (final Action<T> a : actions) {
            RoundedButton b = new RoundedButton(a.label, a.danger ? RoundedButton.Kind.QUIET_DANGER : RoundedButton.Kind.GHOST,
                    a.icon).small();
            b.addActionListener(e -> a.handler.run(getSelected()));
            selectionButtons.add(b);
        }
        if (onColour != null) {
            final RoundedButton colour = new RoundedButton("Colour", RoundedButton.Kind.GHOST, LineIcon.Shape.TAG).small();
            colour.addActionListener(e -> ColorMenu.show(colour, 0, colour.getHeight() + 4, tag -> setColour(tag)));
            selectionButtons.add(colour, Math.min(selectionButtons.getComponentCount(), countNonDanger()));
        }
        selectionButtons.revalidate();
        selectionButtons.repaint();
        topCards.show(top, "selection");
    }

    private int countNonDanger() {
        int n = 0;
        for (Action<T> a : actions) {
            if (!a.danger) {
                n++;
            }
        }
        return n;
    }

    private void setColour(ColorTag tag) {
        List<T> selected = getSelected();
        for (T item : selected) {
            if (item instanceof TrackedItem) {
                ((TrackedItem) item).setColorTag(tag);
            }
        }
        onColour.run(selected);
    }

    private void popup(MouseEvent e) {
        if (!e.isPopupTrigger()) {
            return;
        }
        int row = table.rowAtPoint(e.getPoint());
        if (row < 0) {
            return;
        }
        if (!table.isRowSelected(row)) {
            table.setRowSelectionInterval(row, row);
        }
        JPopupMenu menu = new JPopupMenu();
        if (onOpen != null && getSelected().size() == 1) {
            menu.add(menuItem("Open", LineIcon.Shape.EDIT, false, () -> onOpen.run(getSelected())));
        }
        for (final Action<T> a : actions) {
            menu.add(menuItem(a.label, a.icon, a.danger, () -> a.handler.run(getSelected())));
        }
        if (onColour != null) {
            final Rectangle r = table.getCellRect(row, 0, true);
            menu.add(menuItem("Colour...", LineIcon.Shape.TAG, false,
                    () -> ColorMenu.show(table, e.getX(), r.y + r.height, tag -> setColour(tag))));
        }
        if (menu.getComponentCount() > 0) {
            menu.show(table, e.getX(), e.getY());
        }
    }

    public static JMenuItem menuItem(String text, LineIcon.Shape icon, boolean danger, final Runnable r) {
        JMenuItem item = new JMenuItem(text);
        item.setFont(Theme.medium(13));
        item.setForeground(danger ? Theme.RED : Theme.TEXT);
        item.setBackground(Theme.SURFACE);
        item.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 18));
        if (icon != null) {
            item.setIcon(new LineIcon(icon, 16, danger ? Theme.RED : Theme.MUTED));
            item.setIconTextGap(10);
        }
        item.addActionListener(e -> r.run());
        return item;
    }

    private void paintEmpty(Graphics g) {
        if (!shown.isEmpty()) {
            return;
        }
        String title = all.isEmpty() ? emptyTitle : "Nothing matches";
        String hint = all.isEmpty() ? emptyHint : "Try another filter or search.";
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        int centerY = Math.min(table.getHeight(), 220) / 2;
        g2.setFont(Theme.semibold(14.5f));
        g2.setColor(Theme.TEXT);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(title, (table.getWidth() - fm.stringWidth(title)) / 2, centerY - 4);
        g2.setFont(Theme.regular(13));
        g2.setColor(Theme.MUTED);
        fm = g2.getFontMetrics();
        g2.drawString(hint, (table.getWidth() - fm.stringWidth(hint)) / 2, centerY + 20);
        g2.dispose();
    }

    private class Model extends AbstractTableModel {
        private static final long serialVersionUID = 1L;

        @Override
        public int getRowCount() {
            return shown.size();
        }

        @Override
        public int getColumnCount() {
            return columns.size();
        }

        @Override
        public String getColumnName(int col) {
            return columns.get(col).header;
        }

        @Override
        public Object getValueAt(int row, int col) {
            return columns.get(col).fn.cell(shown.get(row));
        }
    }

    private boolean handleMouse(MouseEvent e) {
        boolean left = SwingUtilities.isLeftMouseButton(e);
        boolean plain = !e.isControlDown() && !e.isShiftDown() && !e.isMetaDown();
        if (e.getID() == MouseEvent.MOUSE_PRESSED) {
            pressRow = -1;
            if (!left || !plain) {
                return false;
            }
            table.requestFocusInWindow();
            int row = table.rowAtPoint(e.getPoint());
            if (row < 0) {
                table.clearSelection();
                return true;
            }
            pressRow = row;
            pressPoint = e.getPoint();
            pressKeepsGroup = table.isRowSelected(row) && table.getSelectedRowCount() > 1;
            if (!table.isRowSelected(row)) {
                table.changeSelection(row, 0, false, false);
            }
            return true;
        }
        if (e.getID() == MouseEvent.MOUSE_RELEASED && left && pressRow >= 0) {
            int row = pressRow;
            pressRow = -1;
            if (dragging) {
                finishDrag(true);
            } else if (pressKeepsGroup && row < shown.size()) {
                table.changeSelection(row, 0, false, false);
            }
            return true;
        }
        return false;
    }

    private boolean handleMotion(MouseEvent e) {
        if (e.getID() != MouseEvent.MOUSE_DRAGGED) {
            return false;
        }
        if (pressRow < 0) {
            return true;
        }
        if (!dragging) {
            if (pressPoint.distance(e.getPoint()) < 6) {
                return true;
            }
            startDrag();
        }
        lastDrag = e.getPoint();
        updateDrag();
        return true;
    }

    private void startDrag() {
        if (pressRow >= shown.size()) {
            return;
        }
        T pressed = shown.get(pressRow);
        dragItems = new ArrayList<T>();
        if (table.isRowSelected(pressRow)) {
            for (T item : getSelected()) {
                if (!pinTop.keep(item)) {
                    dragItems.add(item);
                }
            }
        }
        if (dragItems.isEmpty()) {
            dragItems.add(pressed);
        }
        String caption = null;
        if (mover == null) {
            caption = "This list can't be rearranged";
        } else if (pinTop.keep(pressed)) {
            caption = "You always stay at the top";
        } else if (!isCustom()) {
            caption = "Choose \"Custom order\" in Sort to rearrange";
        }
        canMove = caption == null;
        Rectangle r = table.getCellRect(pressRow, 0, true);
        int full = table.getWidth();
        int w = Math.min(Math.max(r.width, 300), 440);
        BufferedImage img = new BufferedImage(Math.max(1, w), Math.max(1, r.height), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Theme.SURFACE);
        g.fillRect(0, 0, w, r.height);
        int saved = hoverRow;
        hoverRow = -1;
        g.translate(0, -r.y);
        g.setClip(0, r.y, w, r.height);
        table.paint(g);
        hoverRow = saved;
        g.dispose();
        if (r.width < full) {
            Graphics2D f = img.createGraphics();
            Color s0 = Theme.SURFACE;
            f.setPaint(new java.awt.GradientPaint(w - 60, 0, new Color(s0.getRed(), s0.getGreen(), s0.getBlue(), 0), w, 0, s0));
            f.fillRect(w - 60, 0, 60, r.height);
            f.dispose();
        }

        JLayeredPane layer = table.getRootPane().getLayeredPane();
        ghost = new Ghost(img, dragItems.size(), caption);
        layer.add(ghost, JLayeredPane.DRAG_LAYER);
        grabOffset = new Point(-18, -16);
        dragging = true;
        hoverRow = -1;
        if (scroller == null) {
            scroller = new Timer(40, e -> autoScroll());
        }
        scroller.start();
    }

    private void updateDrag() {
        if (!dragging || lastDrag == null) {
            return;
        }
        JLayeredPane layer = table.getRootPane().getLayeredPane();
        Point p = SwingUtilities.convertPoint(table, lastDrag, layer);
        Dimension size = ghost.getPreferredSize();
        ghost.setBounds(p.x - grabOffset.x - Ghost.PAD, p.y - grabOffset.y - Ghost.PAD, size.width, size.height);
        ghost.repaint();
        if (canMove) {
            int row = table.rowAtPoint(lastDrag);
            int index;
            if (row < 0) {
                index = lastDrag.y < 0 ? 0 : shown.size();
            } else {
                Rectangle r = table.getCellRect(row, 0, true);
                index = lastDrag.y < r.y + r.height / 2 ? row : row + 1;
            }
            int pinned = 0;
            while (pinned < shown.size() && pinTop.keep(shown.get(pinned))) {
                pinned++;
            }
            dropIndex = Math.max(index, pinned);
        }
        layer.repaint();
        table.repaint();
    }

    private void autoScroll() {
        if (!dragging || lastDrag == null) {
            return;
        }
        Rectangle vis = table.getVisibleRect();
        int edge = 36;
        int step = 0;
        if (lastDrag.y < vis.y + edge && vis.y > 0) {
            step = -14;
        } else if (lastDrag.y > vis.y + vis.height - edge && vis.y + vis.height < table.getHeight()) {
            step = 14;
        }
        if (step != 0) {
            table.scrollRectToVisible(new Rectangle(vis.x, step < 0 ? vis.y + step : vis.y + vis.height + step - 1, 1, 1));
            lastDrag = new Point(lastDrag.x, lastDrag.y + step);
            updateDrag();
        }
    }

    private void finishDrag(boolean commit) {
        if (scroller != null) {
            scroller.stop();
        }
        if (ghost != null) {
            JLayeredPane layer = (JLayeredPane) ghost.getParent();
            if (layer != null) {
                layer.remove(ghost);
                layer.repaint();
            }
            ghost = null;
        }
        boolean wasDragging = dragging;
        dragging = false;
        int index = dropIndex;
        dropIndex = -1;
        pressRow = -1;
        table.repaint();
        if (!commit || !wasDragging || !canMove || index < 0) {
            return;
        }
        T before = null;
        for (int r = index; r < shown.size(); r++) {
            T candidate = shown.get(r);
            if (!dragItems.contains(candidate) && !pinTop.keep(candidate)) {
                before = candidate;
                break;
            }
        }
        List<T> order = new ArrayList<T>(shown);
        int at = before == null ? order.size() : order.indexOf(before);
        List<T> result = new ArrayList<T>(order);
        result.removeAll(dragItems);
        int insert = before == null ? result.size() : result.indexOf(before);
        List<T> moving = new ArrayList<T>();
        for (T item : order) {
            if (dragItems.contains(item)) {
                moving.add(item);
            }
        }
        result.addAll(insert, moving);
        if (result.equals(order) || at < 0) {
            return;
        }
        mover.move(moving, before);
        if (onChange != null) {
            onChange.run();
        } else {
            apply();
        }
    }

    private void paintDrag(Graphics g) {
        if (!dragging) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.smooth(g2);
        for (T item : dragItems) {
            int row = indexOf(item);
            if (row >= 0) {
                Rectangle r = table.getCellRect(row, 0, true);
                g2.setColor(new Color(Theme.SURFACE.getRed(), Theme.SURFACE.getGreen(), Theme.SURFACE.getBlue(), 170));
                g2.fillRect(0, r.y, table.getWidth(), r.height);
            }
        }
        if (canMove && dropIndex >= 0) {
            int y;
            if (dropIndex < shown.size()) {
                y = table.getCellRect(dropIndex, 0, true).y;
            } else if (!shown.isEmpty()) {
                Rectangle last = table.getCellRect(shown.size() - 1, 0, true);
                y = last.y + last.height;
            } else {
                y = 0;
            }
            g2.setColor(Theme.ACCENT);
            g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(18, y, table.getWidth() - 12, y);
            g2.fillOval(8, y - 5, 10, 10);
        }
        g2.dispose();
    }

    private static class Ghost extends JComponent {
        private static final long serialVersionUID = 1L;
        static final int PAD = 10;

        private BufferedImage image;
        private int count;
        private String caption;

        Ghost(BufferedImage image, int count, String caption) {
            this.image = image;
            this.count = count;
            this.caption = caption;
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(image.getWidth() + PAD * 2, image.getHeight() + PAD * 2 + (caption == null ? 0 : 34));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            int w = image.getWidth();
            int h = image.getHeight();
            for (int i = 0; i < PAD; i++) {
                g2.setColor(new Color(20, 16, 12, 4 + i * 2));
                g2.drawRoundRect(i, i + 3, w + (PAD - i) * 2 - 1, h + (PAD - i) * 2 - 4, 18, 18);
            }
            if (count > 1) {
                g2.setColor(new Color(Theme.SURFACE_2.getRed(), Theme.SURFACE_2.getGreen(), Theme.SURFACE_2.getBlue(), 200));
                g2.fillRoundRect(PAD + 8, PAD + 7, w - 16, h, 14, 14);
            }
            java.awt.Shape clip = new java.awt.geom.RoundRectangle2D.Double(PAD, PAD, w, h, 14, 14);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.8f));
            g2.setClip(clip);
            g2.drawImage(image, PAD, PAD, null);
            g2.setClip(null);
            g2.setComposite(AlphaComposite.SrcOver);
            g2.setColor(Theme.ACCENT);
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(clip);
            if (count > 1) {
                String text = count + " items";
                g2.setFont(Theme.semibold(12));
                FontMetrics fm = g2.getFontMetrics();
                int bw = fm.stringWidth(text) + 18;
                g2.setColor(Theme.ACCENT);
                g2.fillRoundRect(PAD + w - bw - 10, PAD - 9, bw, 22, 22, 22);
                g2.setColor(Theme.INK_TEXT);
                g2.drawString(text, PAD + w - bw - 1, PAD - 9 + (22 - fm.getHeight()) / 2 + fm.getAscent());
            }
            if (caption != null) {
                g2.setFont(Theme.semibold(12.5f));
                FontMetrics fm = g2.getFontMetrics();
                int bw = fm.stringWidth(caption) + 24;
                int by = PAD + h + 8;
                g2.setColor(Theme.INK);
                g2.fillRoundRect(PAD, by, bw, 26, 26, 26);
                g2.setColor(Theme.INK_TEXT);
                g2.drawString(caption, PAD + 12, by + (26 - fm.getHeight()) / 2 + fm.getAscent());
            }
            g2.dispose();
        }
    }

    private class CellView extends JComponent implements TableCellRenderer {
        private static final long serialVersionUID = 1L;

        private Cell cell;
        private int row;
        private int col;
        private boolean selected;
        private T item;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean sel, boolean focus, int row,
                int col) {
            this.cell = (Cell) value;
            this.row = row;
            this.col = col;
            this.selected = t.isRowSelected(row);
            this.item = row < shown.size() ? shown.get(row) : null;
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            int w = getWidth();
            int h = getHeight();

            Color bar = null;
            Color tint = null;
            boolean demo = false;
            if (item instanceof TrackedItem) {
                TrackedItem ti = (TrackedItem) item;
                Color tag = Theme.tagColor(ti.getColorTag());
                demo = ti.isDemo();
                if (tag != null) {
                    bar = tag;
                    tint = tag;
                } else if (ti instanceof Person && ((Person) ti).isSelf()) {
                    bar = Theme.ACCENT;
                    tint = Theme.ACCENT;
                } else if (demo) {
                    bar = Theme.DEMO;
                }
            }
            if (selected) {
                g2.setColor(Theme.mix(Theme.ACCENT, Theme.SURFACE, Theme.isDark() ? 0.30 : 0.20));
                g2.fillRect(0, 0, w, h);
            } else if (tint != null) {
                g2.setColor(new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), Theme.isDark() ? 40 : 30));
                g2.fillRect(0, 0, w, h);
            }
            if (demo) {
                int x0 = table.getCellRect(row, col, true).x;
                g2.setColor(new Color(Theme.DEMO.getRed(), Theme.DEMO.getGreen(), Theme.DEMO.getBlue(),
                        Theme.isDark() ? 26 : 30));
                g2.setStroke(new BasicStroke(1f));
                for (int k = -h - (x0 % 9); k < w + h; k += 9) {
                    g2.drawLine(k, h, k + h, 0);
                }
            }
            if (row == hoverRow && !selected) {
                g2.setColor(new Color(Theme.TEXT.getRed(), Theme.TEXT.getGreen(), Theme.TEXT.getBlue(), 12));
                g2.fillRect(0, 0, w, h);
            }
            g2.setColor(Theme.DIVIDER);
            g2.fillRect(0, h - 1, w, 1);
            if (col == 0 && bar != null) {
                g2.setColor(bar);
                g2.fillRoundRect(4, 9, 4, h - 18, 4, 4);
            }
            if (col == 0 && row == hoverRow && isCustom() && mover != null && !pinTop.keep(item)) {
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.6f));
                new LineIcon(LineIcon.Shape.GRIP, 16, Theme.FAINT).paintIcon(this, g2, w - 26, (h - 16) / 2);
                g2.setComposite(AlphaComposite.SrcOver);
            }
            if (cell != null) {
                paintCell(g2, w, h);
            }
            g2.dispose();
        }

        private void paintCell(Graphics2D g2, int w, int h) {
            boolean right = columns.get(col).right;
            int left = col == 0 ? 22 : 16;
            int rightPad = 18;
            int x = left;
            if (cell.icon != null) {
                cell.icon.paintIcon(this, g2, x, (h - cell.icon.getIconHeight()) / 2);
                x += cell.icon.getIconWidth() + 12;
            }
            int avail = w - x - rightPad;

            if (cell.kind == Cell.Kind.PROGRESS) {
                int barY = h / 2 + 5;
                g2.setFont(Theme.semibold(12.5f));
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(Theme.TEXT);
                g2.drawString(fit(cell.text, fm, avail - 60), x, h / 2 - 5);
                if (cell.right != null) {
                    g2.setColor(cell.color);
                    g2.drawString(cell.right, w - rightPad - fm.stringWidth(cell.right), h / 2 - 5);
                }
                g2.setColor(Theme.mix(cell.color, Theme.SURFACE, Theme.isDark() ? 0.22 : 0.16));
                g2.fillRoundRect(x, barY, avail, 7, 7, 7);
                int fill = (int) Math.round(avail * Math.max(0, Math.min(1, cell.progress)));
                if (fill > 0) {
                    g2.setColor(cell.color);
                    g2.fillRoundRect(x, barY, Math.max(fill, 7), 7, 7, 7);
                }
                return;
            }
            if (cell.kind == Cell.Kind.PILLS) {
                g2.setFont(Theme.semibold(12));
                FontMetrics fm = g2.getFontMetrics();
                int total = 0;
                for (Cell.Pill p : cell.pills) {
                    total += fm.stringWidth(p.text) + 22 + 6;
                }
                int px = right ? w - rightPad - total + 6 : x;
                int ph = 24;
                int py = cell.sub == null ? (h - ph) / 2 : h / 2 - ph + 2;
                for (Cell.Pill p : cell.pills) {
                    int pw = fm.stringWidth(p.text) + 22;
                    g2.setColor(Theme.mix(p.color, Theme.SURFACE, Theme.isDark() ? 0.24 : 0.15));
                    g2.fillRoundRect(px, py, pw, ph, ph, ph);
                    g2.setColor(p.color);
                    g2.drawString(p.text, px + 11, py + (ph - fm.getHeight()) / 2 + fm.getAscent());
                    px += pw + 6;
                }
                if (cell.sub != null) {
                    g2.setFont(Theme.regular(12));
                    g2.setColor(Theme.MUTED);
                    FontMetrics sf = g2.getFontMetrics();
                    String s = fit(cell.sub, sf, avail);
                    g2.drawString(s, right ? w - rightPad - sf.stringWidth(s) : x, h / 2 + 6 + sf.getAscent());
                }
                return;
            }

            boolean two = cell.sub != null && !cell.sub.isEmpty();
            java.awt.Font main;
            Color color;
            if (cell.kind == Cell.Kind.MUTED) {
                main = Theme.regular(13);
                color = Theme.MUTED;
            } else if (cell.kind == Cell.Kind.MONEY) {
                main = Theme.semibold(13.5f);
                color = cell.color == null ? Theme.TEXT : cell.color;
            } else {
                main = two ? Theme.semibold(13.5f) : Theme.medium(13.5f);
                color = cell.color == null ? Theme.TEXT : cell.color;
            }
            g2.setFont(main);
            FontMetrics fm = g2.getFontMetrics();
            FontMetrics suffixFm = g2.getFontMetrics(Theme.semibold(12.5f));
            String suffix = cell.suffix == null ? "" : cell.suffix;
            int suffixW = suffix.isEmpty() ? 0 : suffixFm.stringWidth(suffix) + (cell.text.isEmpty() ? 0 : 6);
            String text = fit(cell.text, fm, avail - suffixW);
            int baseline = two ? h / 2 - 3 : (h - fm.getHeight()) / 2 + fm.getAscent();
            int textW = fm.stringWidth(text);
            int tx = right ? w - rightPad - textW - suffixW : x;
            g2.setColor(color);
            g2.drawString(text, tx, baseline);
            if (!suffix.isEmpty()) {
                g2.setFont(Theme.semibold(12.5f));
                g2.setColor(cell.suffixColor);
                g2.drawString(suffix, tx + textW + (cell.text.isEmpty() ? 0 : 6), baseline);
            }
            if (two) {
                g2.setFont(Theme.regular(12));
                g2.setColor(Theme.MUTED);
                FontMetrics sf = g2.getFontMetrics();
                String s = fit(cell.sub, sf, avail);
                g2.drawString(s, right ? w - rightPad - sf.stringWidth(s) : x, h / 2 + 4 + sf.getAscent());
            }
        }

        private String fit(String s, FontMetrics fm, int max) {
            if (s == null) {
                return "";
            }
            if (fm.stringWidth(s) <= max) {
                return s;
            }
            String t = s;
            while (t.length() > 1 && fm.stringWidth(t + "...") > max) {
                t = t.substring(0, t.length() - 1);
            }
            return t + "...";
        }
    }
}
