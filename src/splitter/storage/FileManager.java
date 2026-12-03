package splitter.storage;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import splitter.model.AppData;
import splitter.model.Budget;
import splitter.model.RecurringRule;
import splitter.model.SavingsGoal;
import splitter.model.Debt;
import splitter.model.Expense;
import splitter.model.Group;
import splitter.model.Iou;
import splitter.model.LedgerEntry;
import splitter.model.Person;
import splitter.model.Repayment;
import splitter.model.Settlement;
import splitter.model.Summary;

public class FileManager implements DataStore {

    private File folder;
    private File dataFile;
    private String recoveryNote;

    public FileManager() {
        this(defaultFolder());
    }

    public FileManager(File folder) {
        this.folder = folder;
        this.dataFile = new File(folder, "data.dat");
        folder.mkdirs();
    }

    public static File defaultFolder() {
        String appData = System.getenv("APPDATA");
        if (appData != null && new File(appData).isDirectory()) {
            return new File(appData, "SmartCampusExpenseSplitter");
        }
        return new File(System.getProperty("user.home"), ".smart-campus-expense-splitter");
    }

    @Override
    public synchronized void save(AppData data) throws IOException {
        folder.mkdirs();
        File temp = new File(folder, "data.tmp");
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(temp))) {
            out.writeObject(data);
        }
        try {
            Files.move(temp.toPath(), dataFile.toPath(), StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp.toPath(), dataFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    @Override
    public synchronized AppData load() throws IOException, ClassNotFoundException {
        recoveryNote = null;
        if (!dataFile.exists()) {
            return new AppData();
        }
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(dataFile))) {
            return (AppData) in.readObject();
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
            File backup = new File(folder, "data-unreadable-" + stamp + ".dat");
            Files.move(dataFile.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
            recoveryNote = "The saved data could not be read (it may be from an older version of the app), "
                    + "so the app started fresh. The old file was kept as " + backup.getName() + ".";
            return new AppData();
        }
    }

    public String getRecoveryNote() {
        return recoveryNote;
    }

    public File exportReport(AppData data) throws IOException {
        File reports = new File(folder, "reports");
        reports.mkdirs();
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm"));
        File file = new File(reports, "Expense_Report_" + stamp + ".txt");
        DateTimeFormatter df = DateTimeFormatter.ofPattern("dd-MM-yyyy");
        String line = "----------------------------------------------------------------------";
        Summary summary = new Summary(data);

        try (PrintWriter pw = new PrintWriter(new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)))) {
            pw.println("SMART CAMPUS EXPENSE SPLITTER - FULL REPORT");
            pw.println(line);
            pw.println("Generated : " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")));
            pw.println("Owner     : " + data.getSelf().getDisplayName());
            pw.println("You're owed: " + money(summary.owedToMe()));
            pw.println("You owe    : " + money(summary.iOwe()));
            pw.println();

            pw.println("PEOPLE (overall balance)");
            pw.println(line);
            for (Person p : data.getPeople()) {
                pw.printf("%-28s %s%n", p.getDisplayName(), status(summary.netOf(p.getId())));
            }
            pw.println();

            pw.println("IOUS");
            pw.println(line);
            if (data.getIous().isEmpty()) {
                pw.println("No IOUs.");
            }
            for (Iou i : data.getIous()) {
                String who = data.nameOf(i.getPersonId());
                String what = i.getDirection() == Iou.Direction.THEY_OWE_ME ? who + " owes you" : "You owe " + who;
                pw.printf("%s  %-34s %s %10.2f  %s%n", i.getDate().format(df), what, i.getCurrency(), i.getAmount(),
                        i.isPaid() ? "PAID" : String.format("left %.2f", i.getRemaining()));
                if (!i.getReason().isEmpty()) {
                    pw.println("            " + i.getReason());
                }
                for (Repayment r : i.getRepayments()) {
                    pw.printf("            paid %.2f on %s%n", r.getAmount(), r.getDate().format(df));
                }
            }
            pw.println();

            pw.println("PERSONAL SPENDING AND INCOME");
            pw.println(line);
            if (data.getEntries().isEmpty()) {
                pw.println("No entries.");
            }
            for (LedgerEntry e : data.personalEntries()) {
                pw.printf("%s  %-8s %-14s %s %10.2f  %s%s%n", e.getDate().format(df),
                        e.getType() == LedgerEntry.Type.EXPENSE ? "Spent" : "Received", e.getCategory(),
                        e.getCurrency(), e.getAmount(), e.getNote(),
                        e.isFromGroup() ? "  [your share in " + e.getGroupName() + "]" : "");
            }
            pw.println();

            pw.println("BUDGETS (this month)");
            pw.println(line);
            if (data.getBudgets().isEmpty()) {
                pw.println("No budgets set.");
            }
            java.time.YearMonth month = java.time.YearMonth.now();
            for (Budget b : data.getBudgets()) {
                double spent = summary.spentIn(b.getCategory(), b.getCurrency(), month);
                pw.printf("%-16s %s %10.2f of %10.2f  (%d%%)%n", b.getCategory(), b.getCurrency(), spent, b.getLimit(),
                        Math.round(spent / b.getLimit() * 100));
            }
            pw.println();

            pw.println("SAVINGS GOALS");
            pw.println(line);
            if (data.getGoals().isEmpty()) {
                pw.println("No savings goals.");
            }
            for (SavingsGoal g : data.getGoals()) {
                pw.printf("%-28s %s %10.2f of %10.2f  %s%n", g.getLabel(), g.getCurrency(), g.getSaved(), g.getTarget(),
                        g.isClosed() ? "closed " + g.getClosedOn().format(df) : (g.isReached() ? "reached" : "active"));
            }
            pw.println();

            pw.println("REPEATING ITEMS");
            pw.println(line);
            if (data.getRules().isEmpty()) {
                pw.println("Nothing repeats.");
            }
            for (RecurringRule r : data.getRules()) {
                String what = r.getKind() == RecurringRule.Kind.ENTRY ? r.getCategory()
                        : (r.getDirection() == Iou.Direction.THEY_OWE_ME ? data.nameOf(r.getPersonId()) + " owes you"
                                : "You owe " + data.nameOf(r.getPersonId()));
                pw.printf("%-28s %-26s %s %10.2f  next %s%s%n", r.getLabel(), what, r.getCurrency(), r.getAmount(),
                        r.getNextDue().format(df), r.isPaused() ? " (paused)" : "");
            }
            pw.println();

            for (Group g : data.getGroups()) {
                writeGroup(pw, data, g, line, df);
            }
        }
        return file;
    }

    public File exportCsv(AppData data) throws IOException {
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm"));
        File dir = new File(new File(folder, "reports"), "Spreadsheets_" + stamp);
        dir.mkdirs();
        Summary summary = new Summary(data);
        java.util.List<String[]> rows = new java.util.ArrayList<String[]>();

        rows.add(new String[] { "Person", "Currency", "Overall balance", "Status", "Between you and them" });
        for (Person p : data.getPeople()) {
            Map<String, Double> net = summary.netOf(p.getId());
            Map<String, Double> withMe = summary.withMe(p.getId());
            if (net.isEmpty()) {
                rows.add(new String[] { p.getDisplayName(), "", "0.00", "Settled up", "" });
            }
            for (Map.Entry<String, Double> e : net.entrySet()) {
                Double w = withMe.get(e.getKey());
                rows.add(new String[] { p.getDisplayName(), e.getKey(), num(e.getValue()),
                        e.getValue() > 0 ? "Is owed" : "Owes", w == null ? "" : num(w) });
            }
        }
        writeCsv(new File(dir, "people.csv"), rows);

        rows.clear();
        rows.add(new String[] { "Date", "Person", "Direction", "Reason", "Currency", "Amount", "Paid back", "Left",
                "Status", "Repeats" });
        for (Iou i : data.getIous()) {
            rows.add(new String[] { i.getDate().toString(), data.nameOf(i.getPersonId()),
                    i.getDirection() == Iou.Direction.THEY_OWE_ME ? "They owe me" : "I owe them", i.getReason(),
                    i.getCurrency(), num(i.getAmount()), num(i.getPaid()), num(i.getRemaining()),
                    i.isPaid() ? "Paid" : "Open", i.getRecurringId() == null ? "" : "Yes" });
        }
        writeCsv(new File(dir, "ious.csv"), rows);

        rows.clear();
        rows.add(new String[] { "Date", "Type", "Category", "Note", "Currency", "Amount", "Source" });
        for (LedgerEntry e : data.personalEntries()) {
            rows.add(new String[] { e.getDate().toString(), e.getType() == LedgerEntry.Type.EXPENSE ? "Spent" : "Received",
                    e.getCategory(), e.getNote(), e.getCurrency(), num(e.getAmount()),
                    e.isFromGroup() ? "Group: " + e.getGroupName() : (e.getRecurringId() == null ? "Personal" : "Repeating") });
        }
        writeCsv(new File(dir, "personal.csv"), rows);

        rows.clear();
        rows.add(new String[] { "Group", "Date", "Description", "Category", "Paid by", "Currency", "Amount", "Split" });
        java.util.List<String[]> paid = new java.util.ArrayList<String[]>();
        paid.add(new String[] { "Group", "Date", "Paid by", "Paid to", "Currency", "Amount" });
        for (Group g : data.getGroups()) {
            for (Expense e : g.getExpenses()) {
                rows.add(new String[] { g.getLabel(), e.getDate().toString(), e.getDescription(), e.getCategory(),
                        data.nameOf(e.getPaidBy()), g.getCurrency(), num(e.getTotalAmount()), e.getSplitName() });
            }
            for (Settlement st : g.getSettlements()) {
                paid.add(new String[] { g.getLabel(), st.getDate().toString(), data.nameOf(st.getFrom()),
                        data.nameOf(st.getTo()), g.getCurrency(), num(st.getAmount()) });
            }
        }
        writeCsv(new File(dir, "group_expenses.csv"), rows);
        writeCsv(new File(dir, "group_payments.csv"), paid);

        rows.clear();
        rows.add(new String[] { "Goal", "Currency", "Target", "Saved", "Progress %", "Deadline", "Status" });
        for (SavingsGoal g : data.getGoals()) {
            rows.add(new String[] { g.getLabel(), g.getCurrency(), num(g.getTarget()), num(g.getSaved()),
                    String.valueOf(Math.round(g.getProgress() * 100)), g.getDeadline() == null ? "" : g.getDeadline().toString(),
                    g.isClosed() ? "Closed" : "Active" });
        }
        writeCsv(new File(dir, "savings.csv"), rows);
        return dir;
    }

    private static String num(double v) {
        return String.format(java.util.Locale.ROOT, "%.2f", v);
    }

    private static void writeCsv(File file, java.util.List<String[]> rows) throws IOException {
        try (PrintWriter pw = new PrintWriter(new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)))) {
            pw.print('\ufeff');
            for (String[] row : rows) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < row.length; i++) {
                    String cell = row[i] == null ? "" : row[i];
                    if (cell.contains(",") || cell.contains("\"") || cell.contains("\n")) {
                        cell = "\"" + cell.replace("\"", "\"\"") + "\"";
                    }
                    sb.append(i == 0 ? "" : ",").append(cell);
                }
                pw.print(sb.append("\r\n"));
            }
        }
    }

    private void writeGroup(PrintWriter pw, AppData data, Group g, String line, DateTimeFormatter df) {
        String cur = g.getCurrency();
        pw.println("GROUP: " + g.getLabel() + " (" + cur + ")");
        pw.println(line);
        pw.printf("Total spent: %s %.2f%n", cur, g.getTotalSpending());
        StringBuilder members = new StringBuilder();
        for (String id : g.getMemberIds()) {
            members.append(members.length() == 0 ? "" : ", ").append(data.nameOf(id));
        }
        pw.println("Members    : " + members);
        pw.println("Expenses:");
        for (Expense e : g.getExpenses()) {
            pw.printf("  %s  %-7s %-26s %10.2f  paid by %s (%s split)%n", e.getDate().format(df), e.getCategory(),
                    e.getDescription(), e.getTotalAmount(), data.nameOf(e.getPaidBy()), e.getSplitName());
        }
        pw.println("Balances:");
        for (Map.Entry<String, Double> b : g.calculateBalances().entrySet()) {
            double v = b.getValue();
            String status = v > 0.009 ? "is owed" : (v < -0.009 ? "owes" : "settled");
            pw.printf("  %-26s %-8s %10.2f%n", data.nameOf(b.getKey()), status, Math.abs(v));
        }
        pw.println("Still to pay back:");
        List<Debt> plan = g.getSettlementPlan();
        if (plan.isEmpty()) {
            pw.println("  Everyone is settled up.");
        }
        for (Debt d : plan) {
            pw.printf("  %s owes %s %s %.2f%n", data.nameOf(d.getFrom()), data.nameOf(d.getTo()), cur, d.getAmount());
        }
        pw.println("Paid back:");
        if (g.getSettlements().isEmpty()) {
            pw.println("  Nothing yet.");
        }
        for (Settlement s : g.getSettlements()) {
            pw.printf("  %s  %s paid %s %s %.2f%n", s.getDate().format(df), data.nameOf(s.getFrom()),
                    data.nameOf(s.getTo()), cur, s.getAmount());
        }
        pw.println();
    }

    private static String money(Map<String, Double> values) {
        if (values.isEmpty()) {
            return "nothing";
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Double> e : values.entrySet()) {
            sb.append(sb.length() == 0 ? "" : ", ").append(String.format("%s %.2f", e.getKey(), Math.abs(e.getValue())));
        }
        return sb.toString();
    }

    private static String status(Map<String, Double> values) {
        if (values.isEmpty()) {
            return "settled";
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Double> e : values.entrySet()) {
            sb.append(sb.length() == 0 ? "" : ", ");
            sb.append(e.getValue() > 0 ? "is owed " : "owes ");
            sb.append(String.format("%s %.2f", e.getKey(), Math.abs(e.getValue())));
        }
        return sb.toString();
    }

    public File getFolder() {
        return folder;
    }

    public File getDataFile() {
        return dataFile;
    }
}
