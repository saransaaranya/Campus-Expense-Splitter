package splitter.model;

import java.time.LocalDate;

import splitter.exception.InvalidAmountException;

public class Settlement extends TrackedItem {
    private static final long serialVersionUID = 3L;

    private String from;
    private String to;
    private double amount;
    private LocalDate date;

    public Settlement(String from, String to, double amount, LocalDate date) throws InvalidAmountException {
        this.from = from;
        this.to = to;
        setAmount(amount);
        this.date = date == null ? LocalDate.now() : date;
    }

    public void setAmount(double amount) throws InvalidAmountException {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            throw new InvalidAmountException("Payment amount must be greater than zero.");
        }
        this.amount = amount;
        touch();
    }

    public void setDate(LocalDate date) {
        this.date = date;
        touch();
    }

    public String getFrom() {
        return from;
    }

    public String getTo() {
        return to;
    }

    public double getAmount() {
        return amount;
    }

    public LocalDate getDate() {
        return date;
    }

    @Override
    public String getLabel() {
        return String.format("Payment of %.2f", amount);
    }
}
