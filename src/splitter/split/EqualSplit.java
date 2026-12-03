package splitter.split;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import splitter.exception.InvalidSplitException;

public class EqualSplit implements Splittable {
    private static final long serialVersionUID = 1L;

    @Override
    public Map<String, Double> splitAmount(double total, List<String> people) throws InvalidSplitException {
        if (people == null || people.isEmpty()) {
            throw new InvalidSplitException("Select at least one person to share the expense.");
        }
        Map<String, Double> shares = new LinkedHashMap<String, Double>();
        double share = total / people.size();
        for (String p : people) {
            shares.put(p, share);
        }
        return shares;
    }

    @Override
    public String getSplitName() {
        return "Equal";
    }
}
