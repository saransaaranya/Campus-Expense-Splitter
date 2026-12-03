package splitter.split;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import splitter.exception.InvalidSplitException;

public class PercentageSplit implements Splittable {
    private static final long serialVersionUID = 1L;

    private Map<String, Double> percents;

    public PercentageSplit(Map<String, Double> percents) {
        this.percents = new LinkedHashMap<String, Double>(percents);
    }

    @Override
    public Map<String, Double> splitAmount(double total, List<String> people) throws InvalidSplitException {
        if (people == null || people.isEmpty()) {
            throw new InvalidSplitException("Select at least one person to share the expense.");
        }
        Map<String, Double> shares = new LinkedHashMap<String, Double>();
        double sum = 0;
        for (String p : people) {
            Double value = percents.get(p);
            if (value == null) {
                throw new InvalidSplitException("No percentage entered for " + p + ".");
            }
            if (Double.isNaN(value) || value < 0 || value > 100) {
                throw new InvalidSplitException("Percentage for " + p + " must be between 0 and 100.");
            }
            shares.put(p, total * value / 100);
            sum += value;
        }
        if (Math.abs(sum - 100) > 0.01) {
            throw new InvalidSplitException(String.format("Percentages add up to %.2f%%, not 100%%.", sum));
        }
        return shares;
    }

    public Map<String, Double> getPercents() {
        return new LinkedHashMap<String, Double>(percents);
    }

    @Override
    public String getSplitName() {
        return "Percentage";
    }
}
