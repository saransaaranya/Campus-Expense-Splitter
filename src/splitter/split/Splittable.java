package splitter.split;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

import splitter.exception.InvalidSplitException;

public interface Splittable extends Serializable {

    Map<String, Double> splitAmount(double total, List<String> people) throws InvalidSplitException;

    String getSplitName();
}
