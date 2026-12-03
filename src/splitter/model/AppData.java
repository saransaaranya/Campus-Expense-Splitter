package splitter.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import splitter.exception.MemberException;
import splitter.exception.SplitterException;

public class AppData implements Serializable {
    private static final long serialVersionUID = 3L;

    public static final String[] CURRENCIES = { "AED", "INR", "USD", "EUR", "GBP", "SAR" };
    public static final String FALLBACK_CATEGORY = "Other";

    private Person self;
    private ArrayList<Person> people;
    private ArrayList<Group> groups;
    private ArrayList<Iou> ious;
    private ArrayList<LedgerEntry> entries;
    private ArrayList<String> categories;
    private boolean darkMode;
    private ArrayList<Budget> budgets;
    private ArrayList<SavingsGoal> goals;
    private ArrayList<RecurringRule> rules;
    private boolean hideAmounts;
    private Boolean includeGroupShares;

    public AppData() {
        try {
            self = new Person("", true);
        } catch (MemberException e) {
            throw new IllegalStateException(e);
        }
        people = new ArrayList<Person>();
        people.add(self);
        groups = new ArrayList<Group>();
        ious = new ArrayList<Iou>();
        entries = new ArrayList<LedgerEntry>();
        categories = new ArrayList<String>(Arrays.asList("Food", "Transport", "Shopping", "Bills", "Rent",
                "Entertainment", "Allowance", FALLBACK_CATEGORY));
    }

    public Person getSelf() {
        return self;
    }

    public List<Person> getPeople() {
        return new ArrayList<Person>(people);
    }

    public Person findPerson(String id) {
        for (Person p : people) {
            if (p.getId().equals(id)) {
                return p;
            }
        }
        return null;
    }

    public String nameOf(String id) {
        Person p = findPerson(id);
        return p == null ? "Unknown" : p.getDisplayName();
    }

    public List<Person> findByName(String name) {
        List<Person> matches = new ArrayList<Person>();
        String wanted = name.trim();
        for (Person p : people) {
            if (!p.getName().isEmpty() && p.getName().equalsIgnoreCase(wanted)) {
                matches.add(p);
            }
        }
        return matches;
    }

    public Person addPerson(String name) throws MemberException {
        Person p = new Person(name, false);
        people.add(p);
        return p;
    }

    public void addPerson(Person p) {
        people.add(p);
    }

    public boolean isPersonUsed(String id) {
        for (RecurringRule r : rules()) {
            if (id.equals(r.getPersonId())) {
                return true;
            }
        }
        for (Iou i : ious) {
            if (i.getPersonId().equals(id)) {
                return true;
            }
        }
        for (Group g : groups) {
            if (g.isInvolved(id)) {
                return true;
            }
        }
        return false;
    }

    public void removePerson(Person p) throws MemberException {
        if (p.isSelf()) {
            throw new MemberException("You can't remove yourself.");
        }
        if (isPersonUsed(p.getId())) {
            throw new MemberException(p.getDisplayName()
                    + " still has IOUs, repeating IOUs or group expenses, so they can't be removed.");
        }
        for (Group g : groups) {
            if (g.hasMember(p.getId())) {
                g.removeMember(p.getId());
            }
        }
        people.remove(p);
    }

    public void movePeople(List<Person> moving, Person before) {
        List<Person> others = new ArrayList<Person>(moving);
        others.remove(self);
        move(people, others, before == self ? null : before);
        people.remove(self);
        people.add(0, self);
    }

    public List<Group> groupsOf(String personId) {
        List<Group> result = new ArrayList<Group>();
        for (Group g : groups) {
            if (g.hasMember(personId)) {
                result.add(g);
            }
        }
        return result;
    }

    public List<Iou> iousWith(String personId) {
        List<Iou> result = new ArrayList<Iou>();
        for (Iou i : ious) {
            if (i.getPersonId().equals(personId)) {
                result.add(i);
            }
        }
        return result;
    }

    public void addGroup(Group g) throws SplitterException {
        for (Group other : groups) {
            if (other.getName().equalsIgnoreCase(g.getName()) && other.isDemo() == g.isDemo()) {
                throw new SplitterException("A group called " + other.getName() + " already exists.");
            }
        }
        groups.add(g);
    }

    public void removeGroup(Group g) {
        groups.remove(g);
    }

    public List<Group> getGroups() {
        return new ArrayList<Group>(groups);
    }

    public void addIou(Iou i) {
        ious.add(i);
    }

    public void removeIou(Iou i) {
        ious.remove(i);
    }

    public List<Iou> getIous() {
        return new ArrayList<Iou>(ious);
    }

    public void moveIous(List<Iou> moving, Iou before) {
        move(ious, moving, before);
    }

    public void addEntry(LedgerEntry e) {
        entries.add(e);
    }

    public void removeEntry(LedgerEntry e) {
        entries.remove(e);
    }

    public List<LedgerEntry> getEntries() {
        return new ArrayList<LedgerEntry>(entries);
    }

    public void moveEntries(List<LedgerEntry> moving, LedgerEntry before) {
        move(entries, moving, before);
    }

    public List<String> getCategories() {
        return new ArrayList<String>(categories);
    }

    public void addCategory(String name) throws SplitterException {
        String cleaned = name == null ? "" : name.trim();
        if (cleaned.isEmpty()) {
            throw new SplitterException("Please enter a category name.");
        }
        if (cleaned.length() > 20) {
            throw new SplitterException("Category names must be 20 characters or fewer.");
        }
        if (categories.size() >= 20) {
            throw new SplitterException("You can have at most 20 categories.");
        }
        for (String c : categories) {
            if (c.equalsIgnoreCase(cleaned)) {
                throw new SplitterException("There is already a category called " + c + ".");
            }
        }
        categories.add(categories.size() - 1, cleaned);
    }

    public void renameCategory(String oldName, String newName) throws SplitterException {
        if (oldName.equals(FALLBACK_CATEGORY)) {
            throw new SplitterException("The \"Other\" category can't be renamed.");
        }
        String cleaned = newName == null ? "" : newName.trim();
        if (cleaned.isEmpty() || cleaned.length() > 20) {
            throw new SplitterException("Category names must be 1 to 20 characters long.");
        }
        for (String c : categories) {
            if (c.equalsIgnoreCase(cleaned) && !c.equals(oldName)) {
                throw new SplitterException("There is already a category called " + c + ".");
            }
        }
        categories.set(categories.indexOf(oldName), cleaned);
        for (LedgerEntry e : entries) {
            if (e.getCategory().equals(oldName)) {
                e.setCategory(cleaned);
            }
        }
        for (Budget b : budgets()) {
            if (b.getCategory().equals(oldName)) {
                b.setCategory(cleaned);
            }
        }
        for (RecurringRule r : rules()) {
            if (oldName.equals(r.getCategory())) {
                r.setCategory(cleaned);
            }
        }
    }

    public int removeCategory(String name) throws SplitterException {
        if (name.equals(FALLBACK_CATEGORY)) {
            throw new SplitterException("The \"Other\" category can't be removed.");
        }
        int moved = 0;
        for (LedgerEntry e : entries) {
            if (e.getCategory().equals(name)) {
                e.setCategory(FALLBACK_CATEGORY);
                moved++;
            }
        }
        categories.remove(name);
        List<Budget> gone = new ArrayList<Budget>();
        for (Budget b : budgets()) {
            if (b.getCategory().equals(name)) {
                gone.add(b);
            }
        }
        budgets().removeAll(gone);
        for (RecurringRule r : rules()) {
            if (name.equals(r.getCategory())) {
                r.setCategory(FALLBACK_CATEGORY);
            }
        }
        return moved;
    }

    public boolean hasDemoData() {
        for (Person p : people) {
            if (p.isDemo()) {
                return true;
            }
        }
        for (Group g : groups) {
            if (g.isDemo()) {
                return true;
            }
        }
        for (Iou i : ious) {
            if (i.isDemo()) {
                return true;
            }
        }
        for (LedgerEntry e : entries) {
            if (e.isDemo()) {
                return true;
            }
        }
        for (SavingsGoal g : goals()) {
            if (g.isDemo()) {
                return true;
            }
        }
        for (RecurringRule r : rules()) {
            if (r.isDemo()) {
                return true;
            }
        }
        return false;
    }

    public void removeDemoData() {
        List<Group> demoGroups = new ArrayList<Group>();
        for (Group g : groups) {
            if (g.isDemo()) {
                demoGroups.add(g);
            }
        }
        groups.removeAll(demoGroups);
        List<Iou> demoIous = new ArrayList<Iou>();
        for (Iou i : ious) {
            if (i.isDemo()) {
                demoIous.add(i);
            }
        }
        ious.removeAll(demoIous);
        List<LedgerEntry> demoEntries = new ArrayList<LedgerEntry>();
        for (LedgerEntry e : entries) {
            if (e.isDemo()) {
                demoEntries.add(e);
            }
        }
        entries.removeAll(demoEntries);
        List<SavingsGoal> demoGoals = new ArrayList<SavingsGoal>();
        for (SavingsGoal g : goals()) {
            if (g.isDemo()) {
                demoGoals.add(g);
            }
        }
        goals().removeAll(demoGoals);
        List<RecurringRule> demoRules = new ArrayList<RecurringRule>();
        for (RecurringRule r : rules()) {
            if (r.isDemo()) {
                demoRules.add(r);
            }
        }
        rules().removeAll(demoRules);
        List<Person> demoPeople = new ArrayList<Person>();
        for (Person p : people) {
            if (p.isDemo() && !isPersonUsed(p.getId()) && groupsOf(p.getId()).isEmpty()) {
                demoPeople.add(p);
            }
        }
        people.removeAll(demoPeople);
    }

    private ArrayList<Budget> budgets() {
        if (budgets == null) {
            budgets = new ArrayList<Budget>();
        }
        return budgets;
    }

    private ArrayList<SavingsGoal> goals() {
        if (goals == null) {
            goals = new ArrayList<SavingsGoal>();
        }
        return goals;
    }

    private ArrayList<RecurringRule> rules() {
        if (rules == null) {
            rules = new ArrayList<RecurringRule>();
        }
        return rules;
    }

    public List<Budget> getBudgets() {
        return new ArrayList<Budget>(budgets());
    }

    public Budget findBudget(String category, String currency) {
        for (Budget b : budgets()) {
            if (b.getCategory().equals(category) && b.getCurrency().equals(currency)) {
                return b;
            }
        }
        return null;
    }

    public Budget setBudget(String category, String currency, double limit) throws SplitterException {
        if (!categories.contains(category)) {
            throw new SplitterException("Pick one of your categories.");
        }
        Budget b = findBudget(category, currency);
        if (b == null) {
            b = new Budget(category, currency, limit);
            budgets().add(b);
        } else {
            b.setLimit(limit);
        }
        return b;
    }

    public void removeBudget(Budget b) {
        budgets().remove(b);
    }

    public List<SavingsGoal> getGoals() {
        return new ArrayList<SavingsGoal>(goals());
    }

    public void addGoal(SavingsGoal g) {
        goals().add(g);
    }

    public void removeGoal(SavingsGoal g) {
        goals().remove(g);
    }

    public void moveGoals(List<SavingsGoal> moving, SavingsGoal before) {
        move(goals(), moving, before);
    }

    public List<RecurringRule> getRules() {
        return new ArrayList<RecurringRule>(rules());
    }

    public RecurringRule findRule(String id) {
        if (id == null) {
            return null;
        }
        for (RecurringRule r : rules()) {
            if (r.getId().equals(id)) {
                return r;
            }
        }
        return null;
    }

    public void addRule(RecurringRule r) {
        rules().add(r);
    }

    public RecurringRule addRepeating(LedgerEntry first, RecurringRule.Frequency frequency) {
        RecurringRule r = RecurringRule.forEntry(first, frequency);
        first.setRecurringId(r.getId());
        rules().add(r);
        return r;
    }

    public RecurringRule addRepeating(Iou first, RecurringRule.Frequency frequency) {
        RecurringRule r = RecurringRule.forIou(first, frequency);
        first.setRecurringId(r.getId());
        rules().add(r);
        return r;
    }

    public void removeRule(RecurringRule r) {
        rules().remove(r);
    }

    public void moveRules(List<RecurringRule> moving, RecurringRule before) {
        move(rules(), moving, before);
    }

    public int runRecurring(LocalDate today) {
        int count = 0;
        for (RecurringRule r : rules()) {
            if (r.getKind() == RecurringRule.Kind.IOU && findPerson(r.getPersonId()) == null) {
                continue;
            }
            try {
                for (TrackedItem item : r.generateUntil(today)) {
                    if (item instanceof LedgerEntry) {
                        LedgerEntry e = (LedgerEntry) item;
                        if (!categories.contains(e.getCategory())) {
                            e.setCategory(FALLBACK_CATEGORY);
                        }
                        entries.add(e);
                    } else {
                        ious.add((Iou) item);
                    }
                    count++;
                }
            } catch (SplitterException e) {
                continue;
            }
        }
        return count;
    }

    public String categoryForGroup(String expenseCategory) {
        String[] wanted;
        if (expenseCategory.equals("Travel")) {
            wanted = new String[] { "Transport", "Travel" };
        } else if (expenseCategory.equals("Rent")) {
            wanted = new String[] { "Rent", "Bills" };
        } else {
            wanted = new String[] { expenseCategory };
        }
        for (String w : wanted) {
            for (String c : categories) {
                if (c.equalsIgnoreCase(w)) {
                    return c;
                }
            }
        }
        return FALLBACK_CATEGORY;
    }

    public List<LedgerEntry> personalEntries() {
        List<LedgerEntry> all = new ArrayList<LedgerEntry>(entries);
        if (!isIncludeGroupShares()) {
            return all;
        }
        String me = self.getId();
        for (Group g : groups) {
            for (Expense e : g.getExpenses()) {
                double share = e.getShareOf(me);
                if (share > 0.005) {
                    try {
                        all.add(LedgerEntry.fromGroupShare(g, e, share, categoryForGroup(e.getCategory())));
                    } catch (SplitterException ex) {
                        continue;
                    }
                }
            }
        }
        return all;
    }

    public boolean isIncludeGroupShares() {
        return includeGroupShares == null || includeGroupShares;
    }

    public void setIncludeGroupShares(boolean on) {
        includeGroupShares = on;
    }

    public boolean isHideAmounts() {
        return hideAmounts;
    }

    public void setHideAmounts(boolean hide) {
        hideAmounts = hide;
    }

    public boolean isDarkMode() {
        return darkMode;
    }

    public void setDarkMode(boolean darkMode) {
        this.darkMode = darkMode;
    }

    public static <T> void move(List<T> list, List<T> moving, T before) {
        List<T> ordered = new ArrayList<T>();
        for (T item : list) {
            if (moving.contains(item)) {
                ordered.add(item);
            }
        }
        list.removeAll(ordered);
        int index = before == null ? list.size() : list.indexOf(before);
        if (index < 0) {
            index = list.size();
        }
        list.addAll(index, ordered);
    }
}
