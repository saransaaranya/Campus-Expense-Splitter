package splitter.model;

import java.util.List;

import splitter.exception.InvalidAmountException;

public class RentExpense extends Expense {
    private static final long serialVersionUID = 1L;

    private String month;
    private double utilities;

    public RentExpense(String description, double amount, String paidBy, List<String> sharedWith,
            String month, double utilities) throws InvalidAmountException {
        super(description, amount, paidBy, sharedWith);
        checkExtra(utilities, "Utilities", 1000000);
        this.month = month;
        this.utilities = utilities;
    }

    @Override
    public String getCategory() {
        return "Rent";
    }

    @Override
    public double getTotalAmount() {
        return getAmount() + utilities;
    }

    @Override
    public String getDetails() {
        if (utilities == 0) {
            return month;
        }
        return String.format("%s, utilities %.2f", month, utilities);
    }

    public String getMonth() {
        return month;
    }

    public double getUtilities() {
        return utilities;
    }
}
