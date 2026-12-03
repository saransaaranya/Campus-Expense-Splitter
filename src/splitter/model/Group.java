package splitter.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import splitter.exception.InvalidAmountException;
import splitter.exception.InvalidSplitException;
import splitter.exception.MemberException;
import splitter.exception.SplitterException;
import splitter.split.EqualSplit;
import splitter.split.Splittable;

public class Group extends TrackedItem {
    private static final long serialVersionUID = 3L;

    private String name;
    private String currency;
    private ArrayList<String> memberIds;
    private ArrayList<Expense> expenses;
    private ArrayList<Settlement> settlements;

    public Group(String name, String currency) {
        setName(name);
        this.currency = currency;
        this.memberIds = new ArrayList<String>();
        this.expenses = new ArrayList<Expense>();
        this.settlements = new ArrayList<Settlement>();
    }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Group name cannot be empty.");
        }
        if (name.trim().length() > 30) {
            throw new IllegalArgumentException("Group name must be 30 characters or fewer.");
        }
        this.name = name.trim();
        touch();
    }

    public void setCurrency(String currency) {
        this.currency = currency;
        touch();
    }

    public void addMember(String personId) throws MemberException {
        if (memberIds.contains(personId)) {
            throw new MemberException("This person is already in the group.");
        }
        memberIds.add(personId);
        touch();
    }

    public void removeMember(String personId) throws MemberException {
        if (isInvolved(personId)) {
            throw new MemberException("This person is part of an expense or payment in the group, so they can't be removed.");
        }
        memberIds.remove(personId);
        touch();
    }

    public boolean hasMember(String personId) {
        return memberIds.contains(personId);
    }

    public boolean isInvolved(String personId) {
        for (Expense e : expenses) {
            if (e.involves(personId)) {
                return true;
            }
        }
        for (Settlement s : settlements) {
            if (s.getFrom().equals(personId) || s.getTo().equals(personId)) {
                return true;
            }
        }
        return false;
    }

    public List<String> getMemberIds() {
        return new ArrayList<String>(memberIds);
    }

    public void moveMembers(List<String> moving, String before) {
        AppData.move(memberIds, moving, before);
    }

    public void addExpense(Expense e) throws SplitterException {
        addExpense(e, new EqualSplit());
    }

    public void addExpense(Expense e, Splittable splitter) throws SplitterException {
        check(e);
        e.applySplit(splitter);
        expenses.add(e);
        touch();
    }

    public void replaceExpense(Expense old, Expense updated, Splittable splitter) throws SplitterException {
        int index = expenses.indexOf(old);
        if (index < 0) {
            throw new SplitterException("That expense no longer exists.");
        }
        check(updated);
        updated.applySplit(splitter);
        updated.copyIdentityFrom(old);
        expenses.set(index, updated);
        touch();
    }

    private void check(Expense e) throws SplitterException {
        if (!hasMember(e.getPaidBy())) {
            throw new MemberException("The person who paid must be a member of the group.");
        }
        if (e.getSharedWith().isEmpty()) {
            throw new InvalidSplitException("Select at least one person to share the expense.");
        }
        for (String p : e.getSharedWith()) {
            if (!hasMember(p)) {
                throw new MemberException("Everyone sharing the expense must be a member of the group.");
            }
        }
    }

    public void removeExpense(Expense e) {
        expenses.remove(e);
        touch();
    }

    public void moveExpenses(List<Expense> moving, Expense before) {
        AppData.move(expenses, moving, before);
    }

    public Map<String, Double> calculateBalances() {
        HashMap<String, Double> balances = new LinkedHashMap<String, Double>();
        for (String id : memberIds) {
            balances.put(id, 0.0);
        }
        for (Expense e : expenses) {
            add(balances, e.getPaidBy(), e.getTotalAmount());
            for (Map.Entry<String, Double> share : e.getShares().entrySet()) {
                add(balances, share.getKey(), -share.getValue());
            }
        }
        for (Settlement s : settlements) {
            add(balances, s.getFrom(), s.getAmount());
            add(balances, s.getTo(), -s.getAmount());
        }
        return balances;
    }

    private void add(Map<String, Double> map, String key, double value) {
        Double old = map.get(key);
        map.put(key, (old == null ? 0 : old) + value);
    }

    public double getTotalPaid(String personId) {
        double total = 0;
        for (Expense e : expenses) {
            if (e.getPaidBy().equals(personId)) {
                total += e.getTotalAmount();
            }
        }
        return total;
    }

    public double getTotalShare(String personId) {
        double total = 0;
        for (Expense e : expenses) {
            total += e.getShareOf(personId);
        }
        return total;
    }

    public double getTotalSpending() {
        double total = 0;
        for (Expense e : expenses) {
            total += e.getTotalAmount();
        }
        return total;
    }

    public double getOutstanding() {
        double total = 0;
        for (double v : calculateBalances().values()) {
            if (v > 0.009) {
                total += v;
            }
        }
        return total;
    }

    public List<Debt> getSettlementPlan() {
        List<String> debtors = new ArrayList<String>();
        List<String> creditors = new ArrayList<String>();
        final Map<String, Double> balances = calculateBalances();
        for (Map.Entry<String, Double> b : balances.entrySet()) {
            if (b.getValue() < -0.009) {
                debtors.add(b.getKey());
            } else if (b.getValue() > 0.009) {
                creditors.add(b.getKey());
            }
        }
        Comparator<String> bySize = new Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                return Double.compare(Math.abs(balances.get(b)), Math.abs(balances.get(a)));
            }
        };
        Collections.sort(debtors, bySize);
        Collections.sort(creditors, bySize);

        List<Debt> plan = new ArrayList<Debt>();
        int i = 0;
        int j = 0;
        while (i < debtors.size() && j < creditors.size()) {
            String d = debtors.get(i);
            String c = creditors.get(j);
            double pay = Math.min(-balances.get(d), balances.get(c));
            plan.add(new Debt(d, c, pay));
            balances.put(d, balances.get(d) + pay);
            balances.put(c, balances.get(c) - pay);
            if (Math.abs(balances.get(d)) < 0.01) {
                i++;
            }
            if (Math.abs(balances.get(c)) < 0.01) {
                j++;
            }
        }
        return plan;
    }

    public double maxPayment(String from, String to) {
        Map<String, Double> balances = calculateBalances();
        if (!balances.containsKey(from) || !balances.containsKey(to) || from.equals(to)) {
            return 0;
        }
        return Math.max(0, Math.min(-balances.get(from), balances.get(to)));
    }

    public Settlement recordPayment(String from, String to, double amount, LocalDate date) throws SplitterException {
        if (!hasMember(from) || !hasMember(to)) {
            throw new MemberException("Both people must be members of the group.");
        }
        if (from.equals(to)) {
            throw new MemberException("A person cannot pay themselves.");
        }
        double limit = maxPayment(from, to);
        if (limit < 0.01) {
            throw new SplitterException("Between these two people, nothing is owed in this group right now.");
        }
        if (amount > limit + 0.01) {
            throw new InvalidAmountException(String.format("This payment can be at most %.2f right now.", limit));
        }
        Settlement s = new Settlement(from, to, amount, date);
        settlements.add(s);
        touch();
        return s;
    }

    public void updatePayment(Settlement s, double amount, LocalDate date) throws SplitterException {
        double limit = maxPayment(s.getFrom(), s.getTo()) + s.getAmount();
        if (amount > limit + 0.01) {
            throw new InvalidAmountException(String.format("This payment can be at most %.2f.", limit));
        }
        s.setAmount(amount);
        s.setDate(date);
        touch();
    }

    public void removePayment(Settlement s) {
        settlements.remove(s);
        touch();
    }

    public String getName() {
        return name;
    }

    public String getCurrency() {
        return currency;
    }

    public List<Expense> getExpenses() {
        return new ArrayList<Expense>(expenses);
    }

    public List<Settlement> getSettlements() {
        return new ArrayList<Settlement>(settlements);
    }

    @Override
    public String getLabel() {
        return isDemo() ? name + " (Demo)" : name;
    }

    @Override
    public String toString() {
        return getLabel();
    }
}
