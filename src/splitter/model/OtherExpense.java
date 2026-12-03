package splitter.model;

import java.util.List;

import splitter.exception.InvalidAmountException;

public class OtherExpense extends Expense {
    private static final long serialVersionUID = 1L;

    private String note;

    public OtherExpense(String description, double amount, String paidBy, List<String> sharedWith, String note)
            throws InvalidAmountException {
        super(description, amount, paidBy, sharedWith);
        this.note = note == null ? "" : note.trim();
    }

    @Override
    public String getCategory() {
        return "Other";
    }

    @Override
    public double getTotalAmount() {
        return getAmount();
    }

    @Override
    public String getDetails() {
        if (note.isEmpty()) {
            return "-";
        }
        return note;
    }

    public String getNote() {
        return note;
    }
}
