package splitter.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import splitter.gui.widgets.AvatarIcon;
import splitter.gui.widgets.FlatTextField;
import splitter.gui.widgets.RoundedButton;
import splitter.gui.widgets.RoundedPanel;
import splitter.model.AppData;
import splitter.model.Person;
import splitter.model.Summary;

public class PersonField extends JPanel {
    private static final long serialVersionUID = 1L;

    private AppData data;
    private Summary summary;
    private List<String> exclude;
    private boolean allowSelf;
    private FlatTextField field;
    private JPanel suggestions;
    private JPanel area;
    private javax.swing.JScrollPane scroll;
    private int visibleHeight;

    private static final int VISIBLE_ROWS = 4;
    private static final int GAP = 4;

    private static class TrackingPanel extends JPanel implements javax.swing.Scrollable {
        private static final long serialVersionUID = 1L;

        @Override
        public java.awt.Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(java.awt.Rectangle r, int o, int d) {
            return 22;
        }

        @Override
        public int getScrollableBlockIncrement(java.awt.Rectangle r, int o, int d) {
            return r.height;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
    private Person chosen;
    private boolean setting;

    public PersonField(AppData data, Summary summary, List<String> exclude, boolean allowSelf) {
        super(new BorderLayout(0, 6));
        setOpaque(false);
        this.data = data;
        this.summary = summary;
        this.exclude = exclude == null ? new ArrayList<String>() : exclude;
        this.allowSelf = allowSelf;
        field = new FlatTextField("Type a name", 20);
        suggestions = new TrackingPanel();
        suggestions.setOpaque(false);
        suggestions.setLayout(new BoxLayout(suggestions, BoxLayout.Y_AXIS));
        scroll = new javax.swing.JScrollPane(suggestions) {
            private static final long serialVersionUID = 1L;

            @Override
            public java.awt.Dimension getPreferredSize() {
                return new java.awt.Dimension(super.getPreferredSize().width, visibleHeight);
            }
        };
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUI(new splitter.gui.widgets.ModernScrollBarUI());
        scroll.getVerticalScrollBar().setOpaque(false);
        scroll.getVerticalScrollBar().setPreferredSize(new java.awt.Dimension(10, 0));
        scroll.getVerticalScrollBar().setUnitIncrement(22);
        area = new JPanel(new BorderLayout());
        area.setOpaque(false);
        add(field, BorderLayout.NORTH);
        add(area, BorderLayout.CENTER);
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                changed();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                changed();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                changed();
            }
        });
        changed();
    }

    public void setPerson(Person p) {
        setting = true;
        field.setText(p.getName().isEmpty() ? "You" : p.getName());
        setting = false;
        chosen = p;
        render();
    }

    public FlatTextField getField() {
        return field;
    }

    public Person getChosen() {
        return chosen;
    }

    public String getText() {
        return field.getText().trim();
    }

    private void changed() {
        if (!setting) {
            chosen = null;
        }
        render();
    }

    private void render() {
        suggestions.removeAll();
        area.removeAll();
        String typed = field.getText().trim().toLowerCase();
        if (chosen != null) {
            JLabel picked = Theme.label("Picked: " + chosen.getDisplayName() + "  \u00b7  " + Format.briefStatus(summary, chosen),
                    Theme.regular(12.5f), Theme.ACCENT);
            picked.setBorder(BorderFactory.createEmptyBorder(2, 2, 0, 0));
            area.add(picked, BorderLayout.CENTER);
        } else {
            List<Person> matches = matches(typed);
            if (matches.isEmpty()) {
                if (!typed.isEmpty()) {
                    JLabel none = Theme.label("No one called that yet. \"" + field.getText().trim()
                            + "\" will be added as a new person.", Theme.regular(12.5f), Theme.MUTED);
                    none.setBorder(BorderFactory.createEmptyBorder(2, 2, 0, 0));
                    area.add(none, BorderLayout.CENTER);
                }
            } else {
                int rowHeight = 0;
                for (int i = 0; i < matches.size(); i++) {
                    Suggestion row = new Suggestion(matches.get(i));
                    rowHeight = row.getPreferredSize().height;
                    suggestions.add(row);
                    if (i < matches.size() - 1) {
                        suggestions.add(javax.swing.Box.createVerticalStrut(GAP));
                    }
                }
                int rows = Math.min(matches.size(), VISIBLE_ROWS);
                visibleHeight = rows * rowHeight + (rows - 1) * GAP;
                suggestions.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, matches.size() > VISIBLE_ROWS ? 12 : 0));
                area.add(scroll, BorderLayout.CENTER);
                if (matches.size() > VISIBLE_ROWS) {
                    JLabel more = Theme.label(matches.size() + " people match. Scroll for more.", Theme.regular(12), Theme.FAINT);
                    more.setBorder(BorderFactory.createEmptyBorder(6, 2, 0, 0));
                    area.add(more, BorderLayout.SOUTH);
                }
                javax.swing.SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar().setValue(0));
            }
        }
        suggestions.revalidate();
        area.revalidate();
        area.repaint();
        java.awt.Window w = javax.swing.SwingUtilities.getWindowAncestor(this);
        Dialogs.relayout(w);
    }

    private List<Person> matches(String typed) {
        List<Person> starts = new ArrayList<Person>();
        List<Person> inside = new ArrayList<Person>();
        Person self = null;
        for (Person p : data.getPeople()) {
            if (exclude.contains(p.getId())) {
                continue;
            }
            if (p.isSelf()) {
                if (allowSelf && (typed.isEmpty() || "you".startsWith(typed)
                        || p.getName().toLowerCase().contains(typed))) {
                    self = p;
                }
                continue;
            }
            String name = p.getName().toLowerCase();
            if (typed.isEmpty() || name.startsWith(typed)) {
                starts.add(p);
            } else if (name.contains(typed)) {
                inside.add(p);
            }
        }
        java.util.Comparator<Person> byName = (x, y) -> {
            int c = x.getName().compareToIgnoreCase(y.getName());
            return c != 0 ? c : x.getDisplayName().compareToIgnoreCase(y.getDisplayName());
        };
        java.util.Collections.sort(starts, byName);
        java.util.Collections.sort(inside, byName);
        List<Person> result = new ArrayList<Person>();
        if (self != null) {
            result.add(self);
        }
        result.addAll(starts);
        result.addAll(inside);
        return result;
    }

    private class Suggestion extends RoundedPanel {
        private static final long serialVersionUID = 1L;
        private boolean hover;

        Suggestion(final Person p) {
            super(new BorderLayout(10, 0), Theme.INPUT, Theme.BORDER, 12);
            setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 12));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            JLabel name = Theme.label(p.getDisplayName(), Theme.medium(13), Theme.TEXT);
            name.setIcon(new AvatarIcon(p, 24));
            name.setIconTextGap(10);
            JLabel status = Theme.label(Format.briefStatus(summary, p), Theme.regular(12), Theme.MUTED);
            add(name, BorderLayout.WEST);
            add(status, BorderLayout.EAST);
            MouseAdapter m = new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    setPerson(p);
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            };
            addMouseListener(m);
            setToolTipText("Use this person");
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (hover) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.smooth(g2);
                g2.setColor(Theme.ACCENT);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
            }
        }
    }

    public static Person resolve(Component parent, AppData data, Summary summary, PersonField pf) {
        if (pf.getChosen() != null) {
            return pf.getChosen();
        }
        return resolveName(parent, data, summary, pf.getText(), pf.allowSelf);
    }

    public static Person resolveName(Component parent, AppData data, Summary summary, String typed, boolean allowSelf) {
        String name = typed == null ? "" : typed.trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Please enter a name, or pick someone from the list.");
        }
        List<Person> matches = data.findByName(name);
        if (!allowSelf) {
            matches.remove(data.getSelf());
        }
        if (name.equalsIgnoreCase("you") && allowSelf) {
            matches.add(0, data.getSelf());
        }
        if (matches.isEmpty()) {
            try {
                return new Person(name, false);
            } catch (Exception e) {
                throw new IllegalArgumentException(e.getMessage());
            }
        }
        Person p = askSame(parent, summary, name, matches);
        if (p == null) {
            throw new Dialogs.Cancelled();
        }
        return p;
    }

    private static Person askSame(Component parent, final Summary summary, final String name, List<Person> matches) {
        final Person[] result = { null };
        final Person[] selected = { matches.get(0) };
        final javax.swing.JDialog d = new javax.swing.JDialog(Dialogs.windowOf(parent), "Same person?",
                javax.swing.JDialog.DEFAULT_MODALITY_TYPE);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        JLabel intro = Theme.label("<html><div style='width:380px'>You already have "
                + (matches.size() == 1 ? "someone" : matches.size() + " people") + " called <b>" + escape(name)
                + "</b>. Is this the same person?</div></html>", Theme.regular(13.5f), Theme.TEXT);
        intro.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(intro);
        body.add(javax.swing.Box.createVerticalStrut(14));
        final List<Choice> cards = new ArrayList<Choice>();
        for (final Person p : matches) {
            final Choice c = new Choice(p, summary);
            cards.add(c);
            c.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    selected[0] = p;
                    for (Choice other : cards) {
                        other.setOn(other == c);
                    }
                }
            });
            body.add(c);
            body.add(javax.swing.Box.createVerticalStrut(8));
        }
        cards.get(0).setOn(true);
        JLabel hint = Theme.label("Press Enter to use the highlighted person. Adding a new person needs a click.",
                Theme.regular(12), Theme.FAINT);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(hint);

        RoundedButton cancel = new RoundedButton("Cancel", RoundedButton.Kind.GHOST);
        RoundedButton fresh = new RoundedButton("No, add a new person", RoundedButton.Kind.SECONDARY);
        RoundedButton same = new RoundedButton("Yes, same person", RoundedButton.Kind.PRIMARY);
        cancel.setFocusable(false);
        fresh.setFocusable(false);
        cancel.addActionListener(e -> d.dispose());
        fresh.addActionListener(e -> {
            try {
                result[0] = new Person(name, false);
            } catch (Exception ex) {
                Dialogs.error(d, ex.getMessage());
                return;
            }
            d.dispose();
        });
        same.addActionListener(e -> {
            result[0] = selected[0];
            d.dispose();
        });
        JPanel buttons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(fresh);
        buttons.add(same);
        Dialogs.decorate(d, "Same person?", null, body, buttons);
        d.getRootPane().setDefaultButton(same);
        same.requestFocusInWindow();
        Dialogs.present(d);
        return result[0];
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static class Choice extends RoundedPanel {
        private static final long serialVersionUID = 1L;
        private boolean on;

        Choice(Person p, Summary summary) {
            super(new BorderLayout(12, 0), Theme.INPUT, Theme.BORDER, 14);
            setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 14));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            JLabel avatar = new JLabel(new AvatarIcon(p, 36));
            JPanel text = new JPanel(new java.awt.GridLayout(2, 1, 0, 2));
            text.setOpaque(false);
            text.add(Theme.label(p.getDisplayName(), Theme.semibold(13.5f), Theme.TEXT));
            String groups = Format.groupNames(summaryData(summary), p);
            text.add(Theme.label(Format.briefStatus(summary, p) + (groups.isEmpty() ? "" : "  \u00b7  " + groups),
                    Theme.regular(12.5f), Theme.MUTED));
            add(avatar, BorderLayout.WEST);
            add(text, BorderLayout.CENTER);
        }

        void setOn(boolean on) {
            this.on = on;
            repaint();
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (on) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.smooth(g2);
                g2.setColor(Theme.ACCENT);
                g2.setStroke(new java.awt.BasicStroke(2f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 14, 14);
                g2.dispose();
            }
        }
    }

    private static AppData summaryData(Summary s) {
        return s.getData();
    }
}
