package splitter.gui;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import splitter.gui.widgets.Cell;
import splitter.model.AppData;
import splitter.model.Group;
import splitter.model.Iou;
import splitter.model.Person;
import splitter.model.Summary;

public class Format {

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    public static String date(LocalDate d) {
        return d == null ? "" : d.format(DATE);
    }

    public static String ago(LocalDateTime t) {
        if (t == null || t.equals(LocalDateTime.MIN)) {
            return "";
        }
        long minutes = ChronoUnit.MINUTES.between(t, LocalDateTime.now());
        if (minutes < 1) {
            return "Just now";
        } else if (minutes < 60) {
            return minutes + " min ago";
        } else if (minutes < 60 * 24) {
            long h = minutes / 60;
            return h + (h == 1 ? " hour ago" : " hours ago");
        } else if (minutes < 60 * 24 * 7) {
            long d = minutes / (60 * 24);
            return d + (d == 1 ? " day ago" : " days ago");
        }
        return t.toLocalDate().format(DATE);
    }

    public static List<Cell.Pill> balancePills(Map<String, Double> net, boolean self) {
        List<Cell.Pill> pills = new ArrayList<Cell.Pill>();
        for (Map.Entry<String, Double> e : net.entrySet()) {
            String amount = Theme.money(e.getKey(), Math.abs(e.getValue()));
            if (e.getValue() > 0) {
                pills.add(new Cell.Pill((self ? "You're owed " : "Is owed ") + amount, Theme.GREEN));
            } else {
                pills.add(new Cell.Pill((self ? "You owe " : "Owes ") + amount, Theme.RED));
            }
        }
        if (pills.isEmpty()) {
            pills.add(new Cell.Pill("Settled up", Theme.MUTED));
        }
        return pills;
    }

    public static String withYouText(Map<String, Double> withMe, String name) {
        if (withMe.isEmpty()) {
            return "Nothing is owed between you and " + name + ".";
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Double> e : withMe.entrySet()) {
            String amount = Theme.money(e.getKey(), Math.abs(e.getValue()));
            sb.append(sb.length() == 0 ? "" : "  \u00b7  ");
            sb.append(e.getValue() > 0 ? name + " owes you " + amount : "You owe " + name + " " + amount);
        }
        return sb.toString();
    }

    public static String links(AppData data, Person p) {
        int groups = data.groupsOf(p.getId()).size();
        int ious = data.iousWith(p.getId()).size();
        if (p.isSelf()) {
            ious = data.getIous().size();
        }
        List<String> parts = new ArrayList<String>();
        if (groups > 0) {
            parts.add(groups + (groups == 1 ? " group" : " groups"));
        }
        if (ious > 0) {
            parts.add(ious + (ious == 1 ? " IOU" : " IOUs"));
        }
        return parts.isEmpty() ? "No activity yet" : String.join("  \u00b7  ", parts);
    }

    public static String briefStatus(Summary s, Person p) {
        Map<String, Double> net = s.netOf(p.getId());
        if (net.isEmpty()) {
            return "Settled up";
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Double> e : net.entrySet()) {
            sb.append(sb.length() == 0 ? "" : ", ");
            sb.append(e.getValue() > 0 ? "is owed " : "owes ").append(Theme.money(e.getKey(), Math.abs(e.getValue())));
        }
        String text = sb.toString();
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    public static String groupNames(AppData data, Person p) {
        StringBuilder sb = new StringBuilder();
        for (Group g : data.groupsOf(p.getId())) {
            sb.append(sb.length() == 0 ? "" : ", ").append(g.getName());
        }
        return sb.toString();
    }

    public static String iouStatus(Iou i) {
        if (i.isPaid()) {
            return "Paid";
        }
        return i.getDirection() == Iou.Direction.THEY_OWE_ME ? "Owes you" : "You owe";
    }

    public static String age(long days) {
        if (days <= 0) {
            return "today";
        } else if (days == 1) {
            return "1 day";
        } else if (days < 60) {
            return days + " days";
        }
        return (days / 30) + " months";
    }

    public static String month(java.time.YearMonth m) {
        return m.getMonth().getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH) + " " + m.getYear();
    }

    public static splitter.gui.widgets.SegmentedControl repeatControl() {
        return new splitter.gui.widgets.SegmentedControl("Never", "Weekly", "Monthly");
    }

    public static splitter.model.RecurringRule.Frequency frequency(String choice) {
        if (choice.equals("Weekly")) {
            return splitter.model.RecurringRule.Frequency.WEEKLY;
        } else if (choice.equals("Monthly")) {
            return splitter.model.RecurringRule.Frequency.MONTHLY;
        }
        return null;
    }
}
