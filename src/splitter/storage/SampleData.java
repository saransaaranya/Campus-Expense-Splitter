package splitter.storage;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import splitter.exception.SplitterException;
import splitter.model.AppData;
import splitter.model.Expense;
import splitter.model.FoodExpense;
import splitter.model.Group;
import splitter.model.Iou;
import splitter.model.LedgerEntry;
import splitter.model.OtherExpense;
import splitter.model.Person;
import splitter.model.RecurringRule;
import splitter.model.SavingsGoal;
import splitter.model.RentExpense;
import splitter.model.TravelExpense;
import splitter.split.CustomSplit;
import splitter.split.PercentageSplit;
import splitter.split.Splittable;

public class SampleData {

    public static void addTo(AppData data) throws SplitterException {
        LocalDate today = LocalDate.now();
        String me = data.getSelf().getId();
        String rahul = person(data, "Rahul");
        String ayesha = person(data, "Ayesha");
        String sana = person(data, "Sana");
        String kabir = person(data, "Kabir");
        String zoya = person(data, "Zoya");

        Group hostel = new Group("Hostel Room 214", "AED");
        hostel.setDemo(true);
        for (String id : Arrays.asList(me, rahul, ayesha, sana)) {
            hostel.addMember(id);
        }
        List<String> all = hostel.getMemberIds();
        add(hostel, new FoodExpense("Group dinner at Karama", 480, ayesha, all, 0), today.minusDays(18), null);
        add(hostel, new FoodExpense("Carrefour groceries", 360, me, all, 0), today.minusDays(14), null);
        Map<String, Double> rentShares = new LinkedHashMap<String, Double>();
        rentShares.put(me, 700.0);
        rentShares.put(rahul, 600.0);
        rentShares.put(ayesha, 650.0);
        rentShares.put(sana, 650.0);
        add(hostel, new RentExpense("Room rent", 2400, sana, all, "November 2026", 200), today.minusDays(12),
                new CustomSplit(rentShares));
        add(hostel, new OtherExpense("Project report printing", 120, rahul, Arrays.asList(me, rahul, sana),
                "OOP project"), today.minusDays(4), null);
        hostel.recordPayment(rahul, sana, 300, today.minusDays(9));

        Group trip = new Group("Hatta Weekend Trip", "AED");
        trip.setDemo(true);
        for (String id : Arrays.asList(me, ayesha, kabir, zoya)) {
            trip.addMember(id);
        }
        List<String> tripAll = trip.getMemberIds();
        Map<String, Double> cabPercents = new LinkedHashMap<String, Double>();
        cabPercents.put(me, 25.0);
        cabPercents.put(ayesha, 25.0);
        cabPercents.put(kabir, 30.0);
        cabPercents.put(zoya, 20.0);
        add(trip, new TravelExpense("Cab to Hatta", 450, kabir, tripAll, "Cab", 30), today.minusDays(25),
                new PercentageSplit(cabPercents));
        add(trip, new FoodExpense("Lunch at Hatta Dam", 300, zoya, tripAll, 10), today.minusDays(25), null);

        data.addGroup(hostel);
        data.addGroup(trip);

        Iou books = new Iou(kabir, Iou.Direction.THEY_OWE_ME, 150, "AED", "Second-hand textbooks", today.minusDays(10));
        books.pay(50, today.minusDays(3));
        Iou concert = new Iou(zoya, Iou.Direction.I_OWE_THEM, 90, "AED", "Concert ticket", today.minusDays(6));
        Iou home = new Iou(sana, Iou.Direction.THEY_OWE_ME, 1200, "INR", "Snacks from home", today.minusDays(20));
        Iou lunch = new Iou(rahul, Iou.Direction.I_OWE_THEM, 35, "AED", "Lunch at the food court", today.minusDays(30));
        lunch.payInFull(today.minusDays(28));
        for (Iou i : Arrays.asList(books, concert, home, lunch)) {
            i.setDemo(true);
            data.addIou(i);
        }

        SavingsGoal laptop = new SavingsGoal("New laptop", 3500, "AED", today.plusMonths(4));
        laptop.contribute(800, today.minusDays(40));
        laptop.contribute(650, today.minusDays(9));
        laptop.setDemo(true);
        data.addGoal(laptop);
        SavingsGoal summer = new SavingsGoal("Summer trip home", 6000, "INR", null);
        summer.contribute(6000, today.minusDays(15));
        summer.setDemo(true);
        data.addGoal(summer);

        LedgerEntry gym = new LedgerEntry(LedgerEntry.Type.EXPENSE, "Bills", 120, "AED", today.minusMonths(2), "Gym membership");
        gym.setDemo(true);
        data.addEntry(gym);
        RecurringRule gymRule = RecurringRule.forEntry(gym, RecurringRule.Frequency.MONTHLY);
        gymRule.setDemo(true);
        data.addRule(gymRule);
        data.runRecurring(today);

        Object[][] entries = {
                { LedgerEntry.Type.INCOME, "Allowance", 1500.0, 1, "Monthly allowance" },
                { LedgerEntry.Type.EXPENSE, "Food", 42.5, 1, "Breakfast at the canteen" },
                { LedgerEntry.Type.EXPENSE, "Transport", 60.0, 2, "Metro card top-up" },
                { LedgerEntry.Type.EXPENSE, "Shopping", 129.0, 5, "Lab coat and notebooks" },
                { LedgerEntry.Type.EXPENSE, "Entertainment", 55.0, 8, "Movie night" },
                { LedgerEntry.Type.EXPENSE, "Bills", 45.0, 11, "Phone recharge" } };
        for (Object[] row : entries) {
            LedgerEntry e = new LedgerEntry((LedgerEntry.Type) row[0], (String) row[1], (Double) row[2], "AED",
                    today.minusDays((Integer) row[3]), (String) row[4]);
            e.setDemo(true);
            data.addEntry(e);
        }
    }

    private static String person(AppData data, String name) throws SplitterException {
        Person p = new Person(name, false);
        p.setDemo(true);
        data.addPerson(p);
        return p.getId();
    }

    private static void add(Group g, Expense e, LocalDate date, Splittable split) throws SplitterException {
        e.setDemo(true);
        e.setDate(date);
        if (split == null) {
            g.addExpense(e);
        } else {
            g.addExpense(e, split);
        }
    }
}
