package splitter.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import splitter.exception.InvalidAmountException;

public class Iou extends TrackedItem {
    private static final long serialVersionUID = 1L;

    public enum Direction {
        THEY_OWE_ME, I_OWE_THEM
    }

    private String personId;
    private Direction direction;
    private double amount;
    private String currency;
    private String reason;
    private LocalDate date;
    private ArrayList<Repayment> repayments;
    private String recurringId;

    public Iou(String personId, Direction direction, double amount, String currency, String reason, LocalDate date)
            throws InvalidAmountException {
        this.repayments = new ArrayList<Repayment>();
        update(personId, direction, amount, currency, reason, date);
    }

    public void update(String personId, Direction direction, double amount, String currency, String reason,
            LocalDate date) throws InvalidAmountException {
        if (Double.isNaN(amount) || amount <= 0) {
            throw new InvalidAmountException("Amount must be greater than zero.");
        }
        if (amount > 1000000) {
            throw new InvalidAmountException("Amount is too large (limit is 1,000,000).");
        }
        if (amount < getPaid() - 0.005) {
            throw new InvalidAmountException(String.format("%.2f has already been paid back, so the amount can't be lower than that.", getPaid()));
        }
        String cleaned = reason == null ? "" : reason.trim();
        if (cleaned.length() > 60) {
            throw new InvalidAmountException("The reason must be 60 characters or fewer.");
        }
        this.personId = personId;
        this.direction = direction;
        this.amount = amount;
        this.currency = currency;
        this.reason = cleaned;
        this.date = date == null ? LocalDate.now() : date;
        touch();
    }

    public void pay(double value, LocalDate when) throws InvalidAmountException {
        if (Double.isNaN(value) || value <= 0) {
            throw new InvalidAmountException("The amount paid must be greater than zero.");
        }
        if (value > getRemaining() + 0.005) {
            throw new InvalidAmountException(String.format("Only %.2f is left to pay on this IOU.", getRemaining()));
        }
        repayments.add(new Repayment(value, when == null ? LocalDate.now() : when));
        touch();
    }

    public void payInFull(LocalDate when) throws InvalidAmountException {
        if (!isPaid()) {
            pay(getRemaining(), when);
        }
    }

    public void removeRepayment(int index) {
        repayments.remove(index);
        touch();
    }

    public double getPaid() {
        double total = 0;
        if (repayments != null) {
            for (Repayment r : repayments) {
                total += r.getAmount();
            }
        }
        return total;
    }

    public double getRemaining() {
        return Math.max(0, amount - getPaid());
    }

    public boolean isPaid() {
        return getRemaining() < 0.005;
    }

    public double getEffectOnMe() {
        return direction == Direction.THEY_OWE_ME ? getRemaining() : -getRemaining();
    }

    public String getPersonId() {
        return personId;
    }

    public Direction getDirection() {
        return direction;
    }

    public double getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getReason() {
        return reason;
    }

    public LocalDate getDate() {
        return date;
    }

    public List<Repayment> getRepayments() {
        return new ArrayList<Repayment>(repayments);
    }

    public String getRecurringId() {
        return recurringId;
    }

    void setRecurringId(String id) {
        this.recurringId = id;
    }

    public long getAgeDays() {
        return Math.max(0, java.time.temporal.ChronoUnit.DAYS.between(date, java.time.LocalDate.now()));
    }

    @Override
    public String getLabel() {
        String text = reason.isEmpty() ? "IOU" : reason;
        return isDemo() ? text + " (Demo)" : text;
    }
}
