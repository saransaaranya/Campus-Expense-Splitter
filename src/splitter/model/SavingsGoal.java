package splitter.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import splitter.exception.InvalidAmountException;

public class SavingsGoal extends TrackedItem {
    private static final long serialVersionUID = 1L;

    private String name;
    private double target;
    private String currency;
    private LocalDate deadline;
    private ArrayList<Repayment> contributions;
    private LocalDate closedOn;

    public SavingsGoal(String name, double target, String currency, LocalDate deadline) throws InvalidAmountException {
        this.contributions = new ArrayList<Repayment>();
        update(name, target, currency, deadline);
    }

    public void update(String name, double target, String currency, LocalDate deadline) throws InvalidAmountException {
        String cleaned = name == null ? "" : name.trim();
        if (cleaned.isEmpty()) {
            throw new InvalidAmountException("Please give the goal a name.");
        }
        if (cleaned.length() > 40) {
            throw new InvalidAmountException("The goal name must be 40 characters or fewer.");
        }
        if (Double.isNaN(target) || target <= 0) {
            throw new InvalidAmountException("The target must be greater than zero.");
        }
        if (target > 10000000) {
            throw new InvalidAmountException("The target is too large (limit is 10,000,000).");
        }
        this.name = cleaned;
        this.target = target;
        this.currency = currency;
        this.deadline = deadline;
        touch();
    }

    public void contribute(double amount, LocalDate date) throws InvalidAmountException {
        if (Double.isNaN(amount) || amount <= 0) {
            throw new InvalidAmountException("The amount must be greater than zero.");
        }
        if (amount > 1000000) {
            throw new InvalidAmountException("The amount is too large (limit is 1,000,000).");
        }
        contributions.add(new Repayment(amount, date == null ? LocalDate.now() : date));
        touch();
    }

    public void removeContribution(int index) {
        contributions.remove(index);
        touch();
    }

    public void close(LocalDate date) {
        closedOn = date == null ? LocalDate.now() : date;
        touch();
    }

    public void reopen() {
        closedOn = null;
        touch();
    }

    public double getSaved() {
        double total = 0;
        for (Repayment r : contributions) {
            total += r.getAmount();
        }
        return total;
    }

    public double getProgress() {
        return getSaved() / target;
    }

    public boolean isReached() {
        return getSaved() >= target - 0.005;
    }

    public boolean isClosed() {
        return closedOn != null;
    }

    public LocalDate getClosedOn() {
        return closedOn;
    }

    public String getName() {
        return name;
    }

    public double getTarget() {
        return target;
    }

    public String getCurrency() {
        return currency;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public List<Repayment> getContributions() {
        return new ArrayList<Repayment>(contributions);
    }

    @Override
    public String getLabel() {
        return isDemo() ? name + " (Demo)" : name;
    }
}
