package splitter.model;

public class Debt {
    private String from;
    private String to;
    private double amount;

    public Debt(String from, String to, double amount) {
        this.from = from;
        this.to = to;
        this.amount = amount;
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

    @Override
    public String toString() {
        return String.format("%s owes %s %.2f", from, to, amount);
    }
}
