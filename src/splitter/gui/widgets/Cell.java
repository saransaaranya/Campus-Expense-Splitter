package splitter.gui.widgets;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

import javax.swing.Icon;

import splitter.gui.Theme;
import splitter.model.Person;
import splitter.model.TrackedItem;

public class Cell {

    public enum Kind {
        TEXT, MUTED, MONEY, PILLS, PROGRESS
    }

    public static class Pill {
        public final String text;
        public final Color color;

        public Pill(String text, Color color) {
            this.text = text;
            this.color = color;
        }
    }

    Kind kind;
    String text;
    String sub;
    String suffix;
    Color suffixColor;
    Color color;
    Icon icon;
    List<Pill> pills;
    double progress;
    String right;

    private Cell(Kind kind, String text) {
        this.kind = kind;
        this.text = text == null ? "" : text;
        this.pills = new ArrayList<Pill>();
    }

    public static Cell text(String text) {
        return new Cell(Kind.TEXT, text);
    }

    public static Cell text(String text, String sub) {
        Cell c = new Cell(Kind.TEXT, text);
        c.sub = sub;
        return c;
    }

    public static Cell muted(String text) {
        return new Cell(Kind.MUTED, text);
    }

    public static Cell money(String text, Color color) {
        Cell c = new Cell(Kind.MONEY, text);
        c.color = color;
        return c;
    }

    public static Cell pills(List<Pill> pills) {
        Cell c = new Cell(Kind.PILLS, "");
        c.pills = pills;
        return c;
    }

    public static Cell pill(String text, Color color) {
        List<Pill> list = new ArrayList<Pill>();
        list.add(new Pill(text, color));
        return pills(list);
    }

    public static Cell progress(double fraction, Color color, String label, String right) {
        Cell c = new Cell(Kind.PROGRESS, label);
        c.progress = fraction;
        c.color = color;
        c.right = right;
        return c;
    }

    public static Cell item(TrackedItem item, String base, String sub) {
        Cell c = text(base, sub);
        if (item.isDemo()) {
            c.suffix("(Demo)", Theme.DEMO);
        }
        return c;
    }

    public static Cell person(Person p, String sub) {
        Cell c = text(p.getName(), sub);
        c.icon = new AvatarIcon(p, 30);
        if (p.isSelf()) {
            c.suffix("(You)", Theme.ACCENT);
        } else if (p.isDemo()) {
            c.suffix("(Demo)", Theme.DEMO);
        }
        return c;
    }

    public static Cell name(Person p) {
        Cell c = text(p == null ? "Unknown" : p.getName());
        if (p != null && p.isSelf()) {
            c.suffix("(You)", Theme.ACCENT);
        } else if (p != null && p.isDemo()) {
            c.suffix("(Demo)", Theme.DEMO);
        }
        return c;
    }

    public Cell suffix(String suffix, Color color) {
        this.suffix = suffix;
        this.suffixColor = color;
        return this;
    }

    public Cell sub(String sub) {
        this.sub = sub;
        return this;
    }

    public Cell color(Color color) {
        this.color = color;
        return this;
    }

    public Cell icon(Icon icon) {
        this.icon = icon;
        return this;
    }
}
