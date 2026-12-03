package splitter.model;

import java.util.List;

import splitter.exception.InvalidAmountException;

public class FoodExpense extends Expense {
    private static final long serialVersionUID = 1L;

    private double tipPercent;

    public FoodExpense(String description, double amount, String paidBy, List<String> sharedWith, double tipPercent)
            throws InvalidAmountException {
        super(description, amount, paidBy, sharedWith);
        checkExtra(tipPercent, "Tip (%)", 100);
        this.tipPercent = tipPercent;
    }

    @Override
    public String getCategory() {
        return "Food";
    }

    @Override
    public double getTotalAmount() {
        return getAmount() + getAmount() * tipPercent / 100;
    }

    @Override
    public String getDetails() {
        if (tipPercent == 0) {
            return "No tip";
        }
        return String.format("Tip %.0f%%", tipPercent);
    }

    public double getTipPercent() {
        return tipPercent;
    }
}
