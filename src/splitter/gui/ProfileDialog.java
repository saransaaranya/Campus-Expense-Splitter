package splitter.gui;

import java.awt.BorderLayout;
import java.awt.Component;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;

import splitter.gui.widgets.AvatarIcon;
import splitter.gui.widgets.FlatTextField;
import splitter.gui.widgets.LineIcon;
import splitter.gui.widgets.RoundedButton;
import splitter.gui.widgets.RoundedPanel;
import splitter.model.AppData;
import splitter.model.Person;
import splitter.model.Summary;

public class ProfileDialog {

    public static void open(final MainGUI gui) {
        AppData data = gui.getData();
        final Person self = data.getSelf();
        Summary s = gui.summary();
        final FlatTextField name = new FlatTextField("Leave empty to show (You)", 24);
        name.setText(self.getName());

        JPanel body = PersonDialog.column();
        JLabel head = Theme.label(self.getDisplayName(), Theme.semibold(16), Theme.TEXT);
        head.setIcon(new AvatarIcon(self, 46));
        head.setIconTextGap(14);
        body.add(PersonDialog.left(head));
        body.add(Box.createVerticalStrut(18));
        body.add(PersonDialog.left(Theme.fieldLabel("Your name (optional)")));
        body.add(PersonDialog.left(name));
        JLabel note = Theme.label("<html><div style='width:380px'>You always appear at the top of every list, highlighted, "
                + "as <b>(You)</b> or <b>Name (You)</b>. The name only helps tell you apart from someone else with the "
                + "same name.</div></html>", Theme.regular(12.5f), Theme.MUTED);
        note.setBorder(BorderFactory.createEmptyBorder(8, 1, 0, 0));
        body.add(PersonDialog.left(note));
        body.add(Box.createVerticalStrut(18));

        RoundedPanel facts = new RoundedPanel(new BorderLayout(), Theme.SURFACE_2, Theme.BORDER, 14);
        facts.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JPanel list = PersonDialog.column();
        list.add(PersonDialog.left(PersonDialog.fact("Owed to you", Theme.moneyLines(s.owedToMe(), "Nothing"))));
        list.add(Box.createVerticalStrut(8));
        list.add(PersonDialog.left(PersonDialog.fact("You owe", Theme.moneyLines(s.iOwe(), "Nothing"))));
        list.add(Box.createVerticalStrut(8));
        list.add(PersonDialog.left(PersonDialog.fact("Tracking", (data.getPeople().size() - 1) + " people, "
                + data.getGroups().size() + " groups, " + data.getIous().size() + " IOUs, " + data.getEntries().size()
                + " personal entries")));
        list.add(Box.createVerticalStrut(8));
        list.add(PersonDialog.left(PersonDialog.fact("Stored at", gui.getFileManager().getDataFile().getAbsolutePath()
                + "  (only on this computer)")));
        facts.add(list, BorderLayout.CENTER);
        facts.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(facts);

        body.add(Box.createVerticalStrut(18));
        body.add(PersonDialog.left(Theme.fieldLabel("App lock (optional)")));
        final boolean locked = gui.getPinLock().isSet();
        JLabel lockNote = Theme.label("<html><div style='width:400px'>" + (locked
                ? "The app asks for your PIN every time it opens. Press Ctrl+L to lock it straight away."
                : "Off. You can set a PIN if other people use this laptop. If your laptop already has a password, "
                        + "you probably don't need one.") + "</div></html>", Theme.regular(12.5f), Theme.MUTED);
        body.add(PersonDialog.left(lockNote));
        body.add(Box.createVerticalStrut(10));
        JPanel lockButtons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        lockButtons.setOpaque(false);
        if (locked) {
            final RoundedButton change = new RoundedButton("Change PIN", RoundedButton.Kind.SECONDARY, LineIcon.Shape.EDIT)
                    .small();
            change.addActionListener(e -> {
                Dialogs.closeWindowOf(change);
                setPin(gui, true);
            });
            final RoundedButton remove = new RoundedButton("Turn off", RoundedButton.Kind.GHOST, LineIcon.Shape.CLOSE)
                    .small();
            remove.addActionListener(e -> {
                Dialogs.closeWindowOf(remove);
                removePin(gui);
            });
            final RoundedButton lockNow = new RoundedButton("Lock now", RoundedButton.Kind.GHOST, LineIcon.Shape.LOCK)
                    .small();
            lockNow.addActionListener(e -> {
                Dialogs.closeWindowOf(lockNow);
                gui.lockNow();
            });
            lockButtons.add(change);
            lockButtons.add(Box.createHorizontalStrut(8));
            lockButtons.add(remove);
            lockButtons.add(lockNow);
        } else {
            final RoundedButton set = new RoundedButton("Set a PIN", RoundedButton.Kind.SECONDARY, LineIcon.Shape.LOCK)
                    .small();
            set.addActionListener(e -> {
                Dialogs.closeWindowOf(set);
                setPin(gui, false);
            });
            lockButtons.add(set);
        }
        body.add(PersonDialog.left(lockButtons));

        RoundedButton folder = new RoundedButton("Open data folder", RoundedButton.Kind.GHOST, LineIcon.Shape.FOLDER).small();
        folder.addActionListener(e -> gui.openDataFolder());

        if (Dialogs.edit(gui, "Your profile", "This app is a private tracker. Nothing leaves this computer.", body, "Save",
                folder, () -> self.setName(name.getText()))) {
            gui.changed();
        }
    }

    static javax.swing.JPasswordField pinField() {
        javax.swing.JPasswordField f = new javax.swing.JPasswordField(8);
        f.setFont(Theme.semibold(16));
        f.setForeground(Theme.TEXT);
        f.setCaretColor(Theme.TEXT);
        f.setBackground(Theme.INPUT);
        f.setEchoChar('\u2022');
        f.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.INPUT_BORDER),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        return f;
    }

    private static void setPin(final MainGUI gui, final boolean change) {
        final javax.swing.JPasswordField current = pinField();
        final javax.swing.JPasswordField pin = pinField();
        final javax.swing.JPasswordField again = pinField();
        JPanel body = PersonDialog.column();
        if (change) {
            body.add(PersonDialog.left(GoalDialog.field("Current PIN", current)));
            body.add(Box.createVerticalStrut(14));
        }
        body.add(PersonDialog.left(GoalDialog.field("New PIN (4 to 8 digits)", pin)));
        body.add(Box.createVerticalStrut(14));
        body.add(PersonDialog.left(GoalDialog.field("Type it again", again)));
        body.add(Box.createVerticalStrut(12));
        body.add(PersonDialog.left(Theme.label("<html><div style='width:340px'>This keeps people from opening the app on "
                + "your laptop. It doesn't encrypt your data file.</div></html>", Theme.regular(12.5f), Theme.MUTED)));
        if (Dialogs.edit(gui, change ? "Change PIN" : "Set a PIN", null, body, "Save PIN", null, () -> {
            if (change && !gui.getPinLock().check(new String(current.getPassword()))) {
                throw new IllegalArgumentException("The current PIN isn't right.");
            }
            String a = new String(pin.getPassword());
            splitter.storage.PinLock.checkFormat(a);
            if (!a.equals(new String(again.getPassword()))) {
                throw new IllegalArgumentException("The two PINs don't match.");
            }
            gui.getPinLock().set(a);
        })) {
            gui.setStatus(change ? "PIN changed" : "PIN set. The app will ask for it next time.");
        }
    }

    private static void removePin(final MainGUI gui) {
        final javax.swing.JPasswordField current = pinField();
        JPanel body = PersonDialog.column();
        body.add(PersonDialog.left(GoalDialog.field("Current PIN", current)));
        if (Dialogs.edit(gui, "Turn off the PIN", "The app will open without asking.", body, "Turn off", null, () -> {
            if (!gui.getPinLock().check(new String(current.getPassword()))) {
                throw new IllegalArgumentException("That PIN isn't right.");
            }
            gui.getPinLock().clear();
        })) {
            gui.setStatus("PIN turned off");
        }
    }
}
