package splitter.model;

import java.util.List;

import splitter.exception.InvalidAmountException;

public class TravelExpense extends Expense {
    private static final long serialVersionUID = 1L;

    private String mode;
    private double bookingFee;

    public TravelExpense(String description, double amount, String paidBy, List<String> sharedWith,
            String mode, double bookingFee) throws InvalidAmountException {
        super(description, amount, paidBy, sharedWith);
        checkExtra(bookingFee, "Booking fee", 1000000);
        this.mode = mode;
        this.bookingFee = bookingFee;
    }

    @Override
    public String getCategory() {
        return "Travel";
    }

    @Override
    public double getTotalAmount() {
        return getAmount() + bookingFee;
    }

    @Override
    public String getDetails() {
        if (bookingFee == 0) {
            return mode;
        }
        return String.format("%s, booking fee %.2f", mode, bookingFee);
    }

    public String getMode() {
        return mode;
    }

    public double getBookingFee() {
        return bookingFee;
    }
}
