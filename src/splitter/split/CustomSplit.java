package splitter.split;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import splitter.exception.InvalidSplitException;

public class CustomSplit implements Splittable {
    private static final long serialVersionUID = 1L;

    private Map<String, Double> amounts;

    public CustomSplit(Map<String, Double> amounts) {
        this.amounts = new LinkedHashMap<String, Double>(amounts);
    }

    @Override
    public Map<String, Double> splitAmount(double total, List<String> people) throws InvalidSplitException {
        if (people == null || people.isEmpty()) {
            throw new InvalidSplitException("Select at least one person to share the expense.");
        }
        Map<String, Double> shares = new LinkedHashMap<String, Double>();
        double sum = 0;
        for (String p : people) {
            Double value = amounts.get(p);
            if (value == null) {
                throw new InvalidSplitException("No amount entered for " + p + ".");
            }
            if (Double.isNaN(value) || value < 0) {
                throw new InvalidSplitException("Amount for " + p + " cannot be negative.");
            }
            shares.put(p, value);
            sum += value;
        }
        if (Math.abs(sum - total) > 0.01) {
            throw new InvalidSplitException(String.format(
                    "Custom amounts add up to %.2f but the total to split is %.2f.", sum, total));
        }
        return shares;
    }

    public Map<String, Double> getAmounts() {
        return new LinkedHashMap<String, Double>(amounts);
    }

    @Override
    public String getSplitName() {
        return "Custom";
    }
}
