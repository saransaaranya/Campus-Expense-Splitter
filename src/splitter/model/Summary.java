package splitter.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public class Summary {

    private AppData data;
    private Map<String, Map<String, Double>> net;
    private Map<String, Map<String, Double>> withMe;
    private Map<String, LocalDateTime> activity;
    private Map<String, Integer> links;

    public Summary(AppData data) {
        this.data = data;
        this.net = new HashMap<String, Map<String, Double>>();
        this.withMe = new HashMap<String, Map<String, Double>>();
        this.activity = new HashMap<String, LocalDateTime>();
        this.links = new HashMap<String, Integer>();
        String me = data.getSelf().getId();

        for (Person p : data.getPeople()) {
            activity.put(p.getId(), p.getModified());
            links.put(p.getId(), 0);
        }
        for (Group g : data.getGroups()) {
            String cur = g.getCurrency();
            for (Map.Entry<String, Double> b : g.calculateBalances().entrySet()) {
                add(net, b.getKey(), cur, b.getValue());
                seen(b.getKey(), g.getModified());
            }
            for (Debt d : g.getSettlementPlan()) {
                if (d.getTo().equals(me)) {
                    add(withMe, d.getFrom(), cur, d.getAmount());
                } else if (d.getFrom().equals(me)) {
                    add(withMe, d.getTo(), cur, -d.getAmount());
                }
            }
        }
        for (Iou i : data.getIous()) {
            double effect = i.getEffectOnMe();
            add(net, i.getPersonId(), i.getCurrency(), -effect);
            add(net, me, i.getCurrency(), effect);
            add(withMe, i.getPersonId(), i.getCurrency(), effect);
            seen(i.getPersonId(), i.getModified());
            seen(me, i.getModified());
        }
    }

    private void add(Map<String, Map<String, Double>> map, String person, String currency, double value) {
        Map<String, Double> inner = map.get(person);
        if (inner == null) {
            inner = new HashMap<String, Double>();
            map.put(person, inner);
        }
        Double old = inner.get(currency);
        inner.put(currency, (old == null ? 0 : old) + value);
    }

    private void seen(String person, LocalDateTime when) {
        LocalDateTime old = activity.get(person);
        if (old == null || when.isAfter(old)) {
            activity.put(person, when);
        }
        Integer count = links.get(person);
        links.put(person, count == null ? 1 : count + 1);
    }

    private static Map<String, Double> clean(Map<String, Double> raw) {
        Map<String, Double> result = new LinkedHashMap<String, Double>();
        if (raw == null) {
            return result;
        }
        for (String c : AppData.CURRENCIES) {
            Double v = raw.get(c);
            if (v != null && Math.abs(v) >= 0.005) {
                result.put(c, v);
            }
        }
        for (Map.Entry<String, Double> e : raw.entrySet()) {
            if (!result.containsKey(e.getKey()) && Math.abs(e.getValue()) >= 0.005) {
                result.put(e.getKey(), e.getValue());
            }
        }
        return result;
    }

    public AppData getData() {
        return data;
    }

    public Map<String, Double> netOf(String personId) {
        return clean(net.get(personId));
    }

    public Map<String, Double> withMe(String personId) {
        return clean(withMe.get(personId));
    }

    public double sortValue(String personId) {
        double best = 0;
        for (double v : netOf(personId).values()) {
            if (Math.abs(v) > Math.abs(best)) {
                best = v;
            }
        }
        return best;
    }

    public LocalDateTime lastActivity(String personId) {
        LocalDateTime t = activity.get(personId);
        return t == null ? LocalDateTime.MIN : t;
    }

    public int linkCount(String personId) {
        Integer c = links.get(personId);
        return c == null ? 0 : c;
    }

    public Map<String, Double> owedToMe() {
        Map<String, Double> raw = new HashMap<String, Double>();
        for (Map<String, Double> inner : withMe.values()) {
            for (Map.Entry<String, Double> e : inner.entrySet()) {
                if (e.getValue() > 0.005) {
                    Double old = raw.get(e.getKey());
                    raw.put(e.getKey(), (old == null ? 0 : old) + e.getValue());
                }
            }
        }
        return clean(raw);
    }

    public Map<String, Double> iOwe() {
        Map<String, Double> raw = new HashMap<String, Double>();
        for (Map<String, Double> inner : withMe.values()) {
            for (Map.Entry<String, Double> e : inner.entrySet()) {
                if (e.getValue() < -0.005) {
                    Double old = raw.get(e.getKey());
                    raw.put(e.getKey(), (old == null ? 0 : old) - e.getValue());
                }
            }
        }
        return clean(raw);
    }

    public Map<String, Double> monthTotal(LedgerEntry.Type type) {
        Map<String, Double> raw = new HashMap<String, Double>();
        LocalDate now = LocalDate.now();
        return monthTotal(type, YearMonth.from(now));
    }

    public Map<String, Double> monthTotal(LedgerEntry.Type type, YearMonth month) {
        Map<String, Double> raw = new HashMap<String, Double>();
        for (LedgerEntry e : personal()) {
            if (e.getType() == type && (month == null || YearMonth.from(e.getDate()).equals(month))) {
                Double old = raw.get(e.getCurrency());
                raw.put(e.getCurrency(), (old == null ? 0 : old) + e.getAmount());
            }
        }
        return clean(raw);
    }

    private List<LedgerEntry> personalCache;

    public List<LedgerEntry> personal() {
        if (personalCache == null) {
            personalCache = data.personalEntries();
        }
        return personalCache;
    }

    public Map<String, Double> spentByCategory(YearMonth month, String currency) {
        Map<String, Double> raw = new LinkedHashMap<String, Double>();
        for (LedgerEntry e : personal()) {
            if (e.getType() == LedgerEntry.Type.EXPENSE && e.getCurrency().equals(currency)
                    && (month == null || YearMonth.from(e.getDate()).equals(month))) {
                Double old = raw.get(e.getCategory());
                raw.put(e.getCategory(), (old == null ? 0 : old) + e.getAmount());
            }
        }
        List<Map.Entry<String, Double>> sorted = new java.util.ArrayList<Map.Entry<String, Double>>(raw.entrySet());
        java.util.Collections.sort(sorted, (a, b) -> Double.compare(b.getValue(), a.getValue()));
        Map<String, Double> result = new LinkedHashMap<String, Double>();
        for (Map.Entry<String, Double> e : sorted) {
            result.put(e.getKey(), e.getValue());
        }
        return result;
    }

    public double total(LedgerEntry.Type type, YearMonth month, String currency) {
        double sum = 0;
        for (LedgerEntry e : personal()) {
            if (e.getType() == type && e.getCurrency().equals(currency) && YearMonth.from(e.getDate()).equals(month)) {
                sum += e.getAmount();
            }
        }
        return sum;
    }

    public double spentIn(String category, String currency, YearMonth month) {
        double sum = 0;
        for (LedgerEntry e : personal()) {
            if (e.getType() == LedgerEntry.Type.EXPENSE && e.getCategory().equals(category)
                    && e.getCurrency().equals(currency) && YearMonth.from(e.getDate()).equals(month)) {
                sum += e.getAmount();
            }
        }
        return sum;
    }

    public static final int FORECAST_FROM_DAY = 5;

    public static double forecast(double spentSoFar, YearMonth month) {
        LocalDate today = LocalDate.now();
        if (!YearMonth.from(today).equals(month)) {
            return spentSoFar;
        }
        return spentSoFar / today.getDayOfMonth() * month.lengthOfMonth();
    }

    public LocalDate oldestOpen(String personId) {
        LocalDate oldest = null;
        boolean self = data.getSelf().getId().equals(personId);
        for (Iou i : data.getIous()) {
            if (!i.isPaid() && (self || i.getPersonId().equals(personId))) {
                oldest = min(oldest, i.getDate());
            }
        }
        for (Group g : data.getGroups()) {
            Double b = g.calculateBalances().get(personId);
            if (b == null || Math.abs(b) < 0.01) {
                continue;
            }
            for (Expense e : g.getExpenses()) {
                if (e.involves(personId)) {
                    oldest = min(oldest, e.getDate());
                }
            }
        }
        return oldest;
    }

    private static LocalDate min(LocalDate a, LocalDate b) {
        return a == null || b.isBefore(a) ? b : a;
    }
}
