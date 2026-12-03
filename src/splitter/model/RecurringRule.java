package splitter.model;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import splitter.exception.InvalidAmountException;

public class RecurringRule extends TrackedItem {
    private static final long serialVersionUID = 1L;

    public enum Kind {
        ENTRY, IOU
    }

    public enum Frequency {
        WEEKLY, MONTHLY
    }

    public static final int MAX_CATCH_UP = 60;

    private Kind kind;
    private Frequency frequency;
    private int anchorDay;
    private LocalDate nextDue;
    private boolean paused;

    private LedgerEntry.Type entryType;
    private String category;
    private String personId;
    private Iou.Direction direction;
    private double amount;
    private String currency;
    private String text;

    private RecurringRule(Kind kind, Frequency frequency, LocalDate first) {
        this.kind = kind;
        this.frequency = frequency;
        this.anchorDay = first.getDayOfMonth();
        this.nextDue = step(first);
    }

    public static RecurringRule forEntry(LedgerEntry e, Frequency frequency) {
        RecurringRule r = new RecurringRule(Kind.ENTRY, frequency, e.getDate());
        r.entryType = e.getType();
        r.category = e.getCategory();
        r.amount = e.getAmount();
        r.currency = e.getCurrency();
        r.text = e.getNote();
        return r;
    }

    public static RecurringRule forIou(Iou i, Frequency frequency) {
        RecurringRule r = new RecurringRule(Kind.IOU, frequency, i.getDate());
        r.personId = i.getPersonId();
        r.direction = i.getDirection();
        r.amount = i.getAmount();
        r.currency = i.getCurrency();
        r.text = i.getReason();
        return r;
    }

    LocalDate step(LocalDate from) {
        if (frequency == Frequency.WEEKLY) {
            return from.plusWeeks(1);
        }
        LocalDate next = from.plusMonths(1);
        return next.withDayOfMonth(Math.min(anchorDay, next.lengthOfMonth()));
    }

    public List<TrackedItem> generateUntil(LocalDate today) throws InvalidAmountException {
        List<TrackedItem> made = new ArrayList<TrackedItem>();
        if (paused) {
            return made;
        }
        while (!nextDue.isAfter(today) && made.size() < MAX_CATCH_UP) {
            TrackedItem item;
            if (kind == Kind.ENTRY) {
                LedgerEntry e = new LedgerEntry(entryType, category, amount, currency, nextDue, text);
                e.setRecurringId(getId());
                item = e;
            } else {
                Iou i = new Iou(personId, direction, amount, currency, text, nextDue);
                i.setRecurringId(getId());
                item = i;
            }
            item.setDemo(isDemo());
            made.add(item);
            nextDue = step(nextDue);
        }
        if (!made.isEmpty()) {
            touch();
        }
        return made;
    }

    public void update(double amount, String text, Frequency frequency, LocalDate nextDue, String category)
            throws InvalidAmountException {
        if (Double.isNaN(amount) || amount <= 0) {
            throw new InvalidAmountException("Amount must be greater than zero.");
        }
        if (amount > 1000000) {
            throw new InvalidAmountException("Amount is too large (limit is 1,000,000).");
        }
        String cleaned = text == null ? "" : text.trim();
        if (cleaned.length() > 60) {
            throw new InvalidAmountException("The note must be 60 characters or fewer.");
        }
        this.amount = amount;
        this.text = cleaned;
        this.frequency = frequency;
        this.nextDue = nextDue == null ? LocalDate.now() : nextDue;
        this.anchorDay = this.nextDue.getDayOfMonth();
        if (category != null && kind == Kind.ENTRY) {
            this.category = category;
        }
        touch();
    }

    public String describeSchedule() {
        if (frequency == Frequency.WEEKLY) {
            return "Every " + nextDue.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        }
        return "Monthly on the " + ordinal(anchorDay);
    }

    private static String ordinal(int n) {
        if (n >= 11 && n <= 13) {
            return n + "th";
        }
        switch (n % 10) {
        case 1:
            return n + "st";
        case 2:
            return n + "nd";
        case 3:
            return n + "rd";
        default:
            return n + "th";
        }
    }

    void setCategory(String category) {
        this.category = category;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
        touch();
    }

    public boolean isPaused() {
        return paused;
    }

    public Kind getKind() {
        return kind;
    }

    public Frequency getFrequency() {
        return frequency;
    }

    public LocalDate getNextDue() {
        return nextDue;
    }

    public LedgerEntry.Type getEntryType() {
        return entryType;
    }

    public String getCategory() {
        return category;
    }

    public String getPersonId() {
        return personId;
    }

    public Iou.Direction getDirection() {
        return direction;
    }

    public double getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getText() {
        return text;
    }

    @Override
    public String getLabel() {
        String base = text.isEmpty() ? (kind == Kind.ENTRY ? category : "IOU") : text;
        return isDemo() ? base + " (Demo)" : base;
    }
}
