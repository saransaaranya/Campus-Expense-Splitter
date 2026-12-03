package splitter.model;

import java.time.LocalDate;

import splitter.exception.InvalidAmountException;

public class LedgerEntry extends TrackedItem {
    private static final long serialVersionUID = 1L;

    public enum Type {
        EXPENSE, INCOME
    }

    private Type type;
    private String category;
    private double amount;
    private String currency;
    private LocalDate date;
    private String note;
    private String recurringId;
    private transient String groupName;
    private transient Group group;
    private transient Expense expense;

    public LedgerEntry(Type type, String category, double amount, String currency, LocalDate date, String note)
            throws InvalidAmountException {
        update(type, category, amount, currency, date, note);
    }

    public void update(Type type, String category, double amount, String currency, LocalDate date, String note)
            throws InvalidAmountException {
        if (Double.isNaN(amount) || amount <= 0) {
            throw new InvalidAmountException("Amount must be greater than zero.");
        }
        if (amount > 1000000) {
            throw new InvalidAmountException("Amount is too large (limit is 1,000,000).");
        }
        String cleaned = note == null ? "" : note.trim();
        if (cleaned.length() > 60) {
            throw new InvalidAmountException("The note must be 60 characters or fewer.");
        }
        this.type = type;
        this.category = category;
        this.amount = amount;
        this.currency = currency;
        this.date = date == null ? LocalDate.now() : date;
        this.note = cleaned;
        touch();
    }

    public void setCategory(String category) {
        this.category = category;
        touch();
    }

    public Type getType() {
        return type;
    }

    public String getCategory() {
        return category;
    }

    public double getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getNote() {
        return note;
    }

    public static LedgerEntry fromGroupShare(Group g, Expense e, double share, String category)
            throws InvalidAmountException {
        LedgerEntry entry = new LedgerEntry(Type.EXPENSE, category, Math.max(share, 0.01), g.getCurrency(), e.getDate(),
                e.getDescription().length() > 60 ? e.getDescription().substring(0, 60) : e.getDescription());
        entry.groupName = g.getName();
        entry.group = g;
        entry.expense = e;
        entry.setDemo(e.isDemo() || g.isDemo());
        entry.copyTagOnly(e);
        return entry;
    }

    private void copyTagOnly(TrackedItem other) {
        super.setColorTag(other.getColorTag());
    }

    public boolean isFromGroup() {
        return expense != null;
    }

    public String getGroupName() {
        return groupName;
    }

    public Group getGroup() {
        return group;
    }

    public Expense getExpense() {
        return expense;
    }

    @Override
    public void setColorTag(ColorTag tag) {
        super.setColorTag(tag);
        if (expense != null) {
            expense.setColorTag(tag);
        }
    }

    public String getRecurringId() {
        return recurringId;
    }

    void setRecurringId(String id) {
        this.recurringId = id;
    }

    @Override
    public String getLabel() {
        String text = note.isEmpty() ? category : note;
        return isDemo() ? text + " (Demo)" : text;
    }
}
