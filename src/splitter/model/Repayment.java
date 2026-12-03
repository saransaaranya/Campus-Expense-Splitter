package splitter.model;

import java.io.Serializable;
import java.time.LocalDate;

public class Repayment implements Serializable {
    private static final long serialVersionUID = 1L;

    private double amount;
    private LocalDate date;

    public Repayment(double amount, LocalDate date) {
        this.amount = amount;
        this.date = date;
    }

    public double getAmount() {
        return amount;
    }

    public LocalDate getDate() {
        return date;
    }
}
