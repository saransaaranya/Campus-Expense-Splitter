package splitter.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import splitter.exception.InvalidAmountException;
import splitter.exception.InvalidSplitException;
import splitter.split.EqualSplit;
import splitter.split.Splittable;

public abstract class Expense extends TrackedItem {
    private static final long serialVersionUID = 2L;

    private String description;
    private double amount;
    private String paidBy;
    private List<String> sharedWith;
    private Splittable splitter;
    private Map<String, Double> shares;
    private LocalDate date;

    public Expense(String description, double amount, String paidBy, List<String> sharedWith)
            throws InvalidAmountException {
        setDescription(description);
        setAmount(amount);
        this.paidBy = paidBy;
        this.sharedWith = new ArrayList<String>(sharedWith);
        this.splitter = new EqualSplit();
        this.shares = new LinkedHashMap<String, Double>();
        this.date = LocalDate.now();
    }

    public abstract String getCategory();

    public abstract double getTotalAmount();

    public abstract String getDetails();

    public void applySplit(Splittable splitter) throws InvalidSplitException {
        Map<String, Double> result = splitter.splitAmount(getTotalAmount(), sharedWith);
        this.splitter = splitter;
        this.shares = result;
    }

    public double getShareOf(String name) {
        Double share = shares.get(name);
        if (share == null) {
            return 0;
        }
        return share;
    }

    public boolean involves(String name) {
        return paidBy.equals(name) || sharedWith.contains(name);
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException("Description cannot be empty.");
        }
        if (description.trim().length() > 60) {
            throw new IllegalArgumentException("Description must be 60 characters or fewer.");
        }
        this.description = description.trim();
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) throws InvalidAmountException {
        if (Double.isNaN(amount) || amount <= 0) {
            throw new InvalidAmountException("Amount must be greater than zero.");
        }
        if (amount > 1000000) {
            throw new InvalidAmountException("Amount is too large (limit is 1,000,000).");
        }
        this.amount = amount;
    }

    protected static void checkExtra(double value, String label, double max) throws InvalidAmountException {
        if (Double.isNaN(value) || value < 0 || value > max) {
            throw new InvalidAmountException(String.format("%s must be between 0 and %,.0f.", label, max));
        }
    }

    public String getPaidBy() {
        return paidBy;
    }

    public List<String> getSharedWith() {
        return new ArrayList<String>(sharedWith);
    }

    public Map<String, Double> getShares() {
        return new LinkedHashMap<String, Double>(shares);
    }

    public String getSplitName() {
        return splitter.getSplitName();
    }

    public Splittable getSplitter() {
        return splitter;
    }

    @Override
    public String getLabel() {
        return isDemo() ? description + " (Demo)" : description;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date == null ? LocalDate.now() : date;
    }

    @Override
    public String toString() {
        return String.format("[%s] %s - %.2f paid by %s", getCategory(), description, getTotalAmount(), paidBy);
    }
}
