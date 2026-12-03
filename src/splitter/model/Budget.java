package splitter.model;

import java.io.Serializable;

import splitter.exception.InvalidAmountException;

public class Budget implements Serializable {
    private static final long serialVersionUID = 1L;

    private String category;
    private String currency;
    private double limit;

    public Budget(String category, String currency, double limit) throws InvalidAmountException {
        this.category = category;
        this.currency = currency;
        setLimit(limit);
    }

    public void setLimit(double limit) throws InvalidAmountException {
        if (Double.isNaN(limit) || limit <= 0) {
            throw new InvalidAmountException("The monthly limit must be greater than zero.");
        }
        if (limit > 1000000) {
            throw new InvalidAmountException("The monthly limit is too large (limit is 1,000,000).");
        }
        this.limit = limit;
    }

    void setCategory(String category) {
        this.category = category;
    }

    public String getCategory() {
        return category;
    }

    public String getCurrency() {
        return currency;
    }

    public double getLimit() {
        return limit;
    }
}
