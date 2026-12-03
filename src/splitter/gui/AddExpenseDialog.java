package splitter.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import splitter.exception.SplitterException;
import splitter.gui.widgets.AvatarIcon;
import splitter.gui.widgets.CheckIcon;
import splitter.gui.widgets.DateField;
import splitter.gui.widgets.LineIcon;
import splitter.gui.widgets.FlatTextField;
import splitter.gui.widgets.RoundedButton;
import splitter.gui.widgets.SegmentedControl;
import splitter.gui.widgets.Styles;
import splitter.model.AppData;
import splitter.model.Expense;
import splitter.model.FoodExpense;
import splitter.model.Group;
import splitter.model.OtherExpense;
import splitter.model.Person;
import splitter.model.RentExpense;
import splitter.model.TravelExpense;
import splitter.split.CustomSplit;
import splitter.split.PercentageSplit;
import splitter.split.Splittable;

public class AddExpenseDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private MainGUI gui;
    private Group group;
    private Expense existing;
    private boolean saved;
    private DateField dateField;

    private FlatTextField descField;
    private FlatTextField amountField;
    private SegmentedControl categoryControl;
    private CardLayout extraCards;
    private JPanel extraPanel;
    private FlatTextField tipField;
    private JComboBox<String> modeBox;
    private FlatTextField feeField;
    private FlatTextField monthField;
    private FlatTextField utilitiesField;
    private FlatTextField noteField;
    private JComboBox<Person> paidByBox;
    private SegmentedControl splitControl;
    private List<String> ids;
    private List<JCheckBox> checks;
    private List<FlatTextField> valueFields;
    private JLabel totalLabel;

    public AddExpenseDialog(MainGUI gui, Group group, Expense existing) {
        super(gui, existing == null ? "New expense" : "Edit expense", true);
        this.gui = gui;
        this.group = group;
        this.existing = existing;
        this.saved = false;
        this.ids = group.getMemberIds();
        if (existing != null) {
            for (String id : existing.getSharedWith()) {
                if (!ids.contains(id)) {
                    ids.add(id);
                }
            }
        }
        this.checks = new ArrayList<JCheckBox>();
        this.valueFields = new ArrayList<FlatTextField>();

        JPanel body = buildBody();
        JPanel footer = buildFooter();
        if (existing != null) {
            prefill();
        }
        Dialogs.decorate(this, existing == null ? "New expense" : "Edit expense",
                (existing == null ? "Added to " : "In ") + group.getName(), body, footer);
        Dialogs.minWidth(this, 600);
        updatePreview();
    }

    private void prefill() {
        Expense e = existing;
        descField.setText(e.getDescription());
        amountField.setText(String.format("%.2f", e.getAmount()));
        dateField.setDate(e.getDate());
        Person payer = gui.getData().findPerson(e.getPaidBy());
        if (payer != null) {
            paidByBox.setSelectedItem(payer);
        }
        categoryControl.setSelected(e.getCategory());
        extraCards.show(extraPanel, e.getCategory());
        if (e instanceof FoodExpense) {
            tipField.setText(String.format("%.0f", ((FoodExpense) e).getTipPercent()));
        } else if (e instanceof TravelExpense) {
            modeBox.setSelectedItem(((TravelExpense) e).getMode());
            feeField.setText(String.format("%.2f", ((TravelExpense) e).getBookingFee()));
        } else if (e instanceof RentExpense) {
            monthField.setText(((RentExpense) e).getMonth());
            utilitiesField.setText(String.format("%.2f", ((RentExpense) e).getUtilities()));
        } else if (e instanceof OtherExpense) {
            noteField.setText(((OtherExpense) e).getNote());
        }
        Map<String, Double> values = null;
        if (e.getSplitter() instanceof CustomSplit) {
            splitControl.setSelected("Custom amounts");
            values = ((CustomSplit) e.getSplitter()).getAmounts();
        } else if (e.getSplitter() instanceof PercentageSplit) {
            splitControl.setSelected("Percentage");
            values = ((PercentageSplit) e.getSplitter()).getPercents();
        }
        for (int i = 0; i < ids.size(); i++) {
            boolean on = e.getSharedWith().contains(ids.get(i));
            checks.get(i).setSelected(on);
        }
        updatePreview();
        if (values != null) {
            for (int i = 0; i < ids.size(); i++) {
                Double v = values.get(ids.get(i));
                if (v != null && checks.get(i).isSelected()) {
                    valueFields.get(i).setText(String.format("%.2f", v));
                }
            }
        }
    }

    private JPanel buildBody() {
        descField = new FlatTextField("What was it for? e.g. Pizza night", 24);
        amountField = new FlatTextField("0.00", 10).withPrefix(group.getCurrency());
        AppData data = gui.getData();
        paidByBox = new JComboBox<Person>();
        for (String id : ids) {
            Person p = data.findPerson(id);
            if (p != null && group.hasMember(id)) {
                paidByBox.addItem(p);
            }
        }
        if (group.hasMember(data.getSelf().getId())) {
            paidByBox.setSelectedItem(data.getSelf());
        }
        Styles.styleCombo(paidByBox);
        dateField = new DateField(java.time.LocalDate.now());
        categoryControl = new SegmentedControl("Food", "Travel", "Rent", "Other");
        splitControl = new SegmentedControl("Equal", "Custom amounts", "Percentage");

        tipField = new FlatTextField("0", 6);
        modeBox = new JComboBox<String>(new String[] { "Bus", "Metro", "Taxi", "Cab", "Train", "Flight" });
        Styles.styleCombo(modeBox);
        feeField = new FlatTextField("0", 6);
        monthField = new FlatTextField("", 12);
        monthField.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)));
        utilitiesField = new FlatTextField("0", 6);
        noteField = new FlatTextField("Optional note", 20);

        extraCards = new CardLayout();
        extraPanel = new JPanel(extraCards);
        extraPanel.setOpaque(false);
        extraPanel.add(pair(field("Tip (%)", tipField), new JPanel()), "Food");
        extraPanel.add(pair(field("Mode of travel", modeBox), field("Booking fee", feeField)), "Travel");
        extraPanel.add(pair(field("Month", monthField), field("Utilities", utilitiesField)), "Rent");
        extraPanel.add(pair(field("Note", noteField), new JPanel()), "Other");

        categoryControl.addActionListener(e -> {
            extraCards.show(extraPanel, categoryControl.getSelected());
            updatePreview();
        });
        splitControl.addActionListener(e -> splitChanged());

        DocumentListener live = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updatePreview();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updatePreview();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updatePreview();
            }
        };
        amountField.getDocument().addDocumentListener(live);
        tipField.getDocument().addDocumentListener(live);
        feeField.getDocument().addDocumentListener(live);
        utilitiesField.getDocument().addDocumentListener(live);

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.add(left(pair(field("Description", descField), field("Date", dateField))));
        body.add(Box.createVerticalStrut(18));
        body.add(left(pair(field("Amount", amountField), field("Paid by", paidByBox))));
        body.add(Box.createVerticalStrut(18));
        body.add(left(field("Category", wrap(categoryControl))));
        body.add(Box.createVerticalStrut(14));
        body.add(left(extraPanel));
        body.add(Box.createVerticalStrut(18));
        body.add(left(field("How to split", wrap(splitControl))));
        body.add(Box.createVerticalStrut(20));

        RoundedButton fill = new RoundedButton("Fill evenly", RoundedButton.Kind.GHOST).small();
        fill.setForeground(Theme.ACCENT_HOVER);
        fill.addActionListener(e -> fillEvenly());
        JPanel sharedHead = new JPanel(new BorderLayout());
        sharedHead.setOpaque(false);
        sharedHead.add(Theme.fieldLabel("Shared with"), BorderLayout.WEST);
        sharedHead.add(fill, BorderLayout.EAST);
        body.add(left(sharedHead));

        JPanel people = new JPanel();
        people.setLayout(new BoxLayout(people, BoxLayout.Y_AXIS));
        people.setOpaque(false);
        for (String id : ids) {
            Person person = data.findPerson(id);
            JCheckBox check = new JCheckBox();
            check.setSelected(true);
            check.setOpaque(false);
            check.setIcon(new CheckIcon(false));
            check.setSelectedIcon(new CheckIcon(true));
            check.setFocusPainted(false);
            check.addActionListener(e -> updatePreview());
            JLabel who = Theme.label(person == null ? "Unknown" : person.getDisplayName(), Theme.medium(13),
                    person != null && person.isSelf() ? Theme.ACCENT : Theme.TEXT);
            if (person != null) {
                who.setIcon(new AvatarIcon(person, 28));
            }
            who.setIconTextGap(10);
            FlatTextField value = new FlatTextField("", 8);
            value.setHorizontalAlignment(FlatTextField.RIGHT);
            value.setPreferredSize(new Dimension(140, 40));
            checks.add(check);
            valueFields.add(value);

            JPanel leftSide = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            leftSide.setOpaque(false);
            leftSide.add(check);
            leftSide.add(who);
            JPanel row = new JPanel(new BorderLayout());
            row.setOpaque(false);
            row.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 4));
            row.add(leftSide, BorderLayout.CENTER);
            row.add(value, BorderLayout.EAST);
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            people.add(row);
        }
        JScrollPane sp = Styles.scroll(people);
        sp.getViewport().setOpaque(false);
        sp.setPreferredSize(new Dimension(560, Math.min(ids.size() * 52 + 4, 230)));
        body.add(left(sp));
        return body;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(16, 0, 0, 0)));
        JPanel total = new JPanel(new BorderLayout(0, 2));
        total.setOpaque(false);
        total.add(Theme.label("Total to split", Theme.regular(12), Theme.MUTED), BorderLayout.NORTH);
        totalLabel = Theme.label("", Theme.semibold(17), Theme.TEXT);
        total.add(totalLabel, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        RoundedButton cancel = new RoundedButton("Cancel", RoundedButton.Kind.GHOST);
        RoundedButton save = new RoundedButton(existing == null ? "Add expense" : "Save", RoundedButton.Kind.PRIMARY);
        cancel.addActionListener(e -> dispose());
        save.addActionListener(e -> saveExpense());
        buttons.add(cancel);
        buttons.add(save);
        getRootPane().setDefaultButton(save);

        if (existing != null) {
            final RoundedButton delete = new RoundedButton("Delete", RoundedButton.Kind.QUIET_DANGER, LineIcon.Shape.TRASH)
                    .small();
            delete.addActionListener(e -> {
                dispose();
                final Group g = group;
                gui.undoable("Deleted " + existing.getDescription(), () -> g.removeExpense(existing));
            });
            buttons.add(delete, 0);
        }
        footer.add(total, BorderLayout.WEST);
        footer.add(buttons, BorderLayout.EAST);
        return footer;
    }

    private JPanel field(String label, JComponent input) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(Theme.fieldLabel(label), BorderLayout.NORTH);
        p.add(input, BorderLayout.CENTER);
        return p;
    }

    private JPanel pair(JComponent a, JComponent b) {
        JPanel p = new JPanel(new GridLayout(1, 2, 16, 0));
        p.setOpaque(false);
        b.setOpaque(false);
        p.add(a);
        p.add(b);
        return p;
    }

    private JPanel wrap(JComponent c) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        p.setOpaque(false);
        p.add(c);
        return p;
    }

    private JComponent left(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private boolean isEqual() {
        return splitControl.getSelected().equals("Equal");
    }

    private void splitChanged() {
        for (FlatTextField f : valueFields) {
            f.setText("");
        }
        updatePreview();
    }

    private double previewTotal() {
        try {
            double amount = Theme.parseNumber(amountField.getText(), "the amount");
            if (amount <= 0) {
                return 0;
            }
            String cat = categoryControl.getSelected();
            if (cat.equals("Food")) {
                return amount + amount * readOptional(tipField, "the tip") / 100;
            } else if (cat.equals("Travel")) {
                return amount + readOptional(feeField, "the booking fee");
            } else if (cat.equals("Rent")) {
                return amount + readOptional(utilitiesField, "utilities");
            }
            return amount;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void updatePreview() {
        double total = previewTotal();
        totalLabel.setText(Theme.money(group.getCurrency(), total));
        int count = 0;
        for (JCheckBox c : checks) {
            if (c.isSelected()) {
                count++;
            }
        }
        String placeholder = splitControl.getSelected().equals("Percentage") ? "%" : "0.00";
        for (int i = 0; i < checks.size(); i++) {
            boolean on = checks.get(i).isSelected();
            FlatTextField f = valueFields.get(i);
            if (isEqual()) {
                f.setEnabled(false);
                f.setText(on && count > 0 ? String.format("%.2f", total / count) : "");
                f.setPlaceholder("");
            } else {
                f.setEnabled(on);
                f.setPlaceholder(on ? placeholder : "");
                if (!on) {
                    f.setText("");
                }
            }
        }
    }

    private void fillEvenly() {
        if (isEqual()) {
            return;
        }
        List<Integer> rows = new ArrayList<Integer>();
        for (int i = 0; i < checks.size(); i++) {
            if (checks.get(i).isSelected()) {
                rows.add(i);
            }
        }
        if (rows.isEmpty()) {
            return;
        }
        double base = splitControl.getSelected().equals("Percentage") ? 100 : previewTotal();
        double each = Math.floor(base / rows.size() * 100) / 100;
        double last = Math.round((base - each * (rows.size() - 1)) * 100) / 100.0;
        for (int i = 0; i < rows.size(); i++) {
            double v = i == rows.size() - 1 ? last : each;
            valueFields.get(rows.get(i)).setText(String.format("%.2f", v));
        }
    }

    private double readOptional(FlatTextField field, String label) {
        if (field.getText().trim().isEmpty()) {
            return 0;
        }
        return Theme.parseNumber(field.getText(), label);
    }

    private Expense createExpense(String desc, double amount, String paidBy, List<String> people)
            throws SplitterException {
        String cat = categoryControl.getSelected();
        if (cat.equals("Food")) {
            return new FoodExpense(desc, amount, paidBy, people, readOptional(tipField, "the tip"));
        } else if (cat.equals("Travel")) {
            return new TravelExpense(desc, amount, paidBy, people, (String) modeBox.getSelectedItem(),
                    readOptional(feeField, "the booking fee"));
        } else if (cat.equals("Rent")) {
            return new RentExpense(desc, amount, paidBy, people, monthField.getText().trim(),
                    readOptional(utilitiesField, "utilities"));
        }
        return new OtherExpense(desc, amount, paidBy, people, noteField.getText());
    }

    private void saveExpense() {
        try {
            double amount = Theme.parseNumber(amountField.getText(), "the amount");

            List<String> people = new ArrayList<String>();
            Map<String, Double> values = new LinkedHashMap<String, Double>();
            for (int i = 0; i < ids.size(); i++) {
                if (checks.get(i).isSelected()) {
                    String id = ids.get(i);
                    String name = gui.getData().nameOf(id);
                    people.add(id);
                    String text = valueFields.get(i).getText().trim();
                    if (!isEqual()) {
                        if (text.isEmpty()) {
                            throw new NumberFormatException("Please enter a value for " + name + ".");
                        }
                        values.put(id, Theme.parseNumber(text, "the value for " + name));
                    }
                }
            }
            Person payer = (Person) paidByBox.getSelectedItem();
            if (payer == null) {
                throw new IllegalArgumentException("Choose who paid.");
            }
            Expense expense = createExpense(descField.getText(), amount, payer.getId(), people);
            expense.setDate(dateField.getDate());
            Splittable splitter;
            if (isEqual()) {
                splitter = new splitter.split.EqualSplit();
            } else if (splitControl.getSelected().equals("Custom amounts")) {
                splitter = new CustomSplit(values);
            } else {
                splitter = new PercentageSplit(values);
            }
            if (existing == null) {
                group.addExpense(expense, splitter);
            } else {
                group.replaceExpense(existing, expense, splitter);
            }
            saved = true;
            dispose();
        } catch (NumberFormatException e) {
            gui.showError(e.getMessage());
        } catch (IllegalArgumentException e) {
            gui.showError(e.getMessage());
        } catch (SplitterException e) {
            gui.showError(e.getMessage());
        }
    }

    public boolean isSaved() {
        return saved;
    }
}
