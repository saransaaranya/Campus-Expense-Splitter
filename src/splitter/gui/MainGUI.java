package splitter.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import splitter.exception.SplitterException;
import splitter.gui.widgets.AvatarIcon;
import splitter.gui.widgets.LineIcon;
import splitter.gui.widgets.LogoIcon;
import splitter.gui.widgets.NavItem;
import splitter.gui.widgets.RoundedButton;
import splitter.gui.widgets.RoundedPanel;
import splitter.gui.widgets.BackdropPanel;
import splitter.model.AppData;
import splitter.model.Debt;
import splitter.model.Group;
import splitter.model.Iou;
import splitter.model.Person;
import splitter.model.Summary;
import splitter.storage.AutoSaver;
import splitter.storage.FileManager;
import splitter.storage.PinLock;
import splitter.storage.SampleData;

public class MainGUI extends JFrame {
    private static final long serialVersionUID = 1L;

    private AppData data;
    private FileManager fileManager;
    private AutoSaver autoSaver;
    private Summary summary;
    private String pageKey;
    private Group currentGroup;

    private HomePage homePage;
    private PersonalPage personalPage;
    private IousPage iousPage;
    private GroupPage groupPage;
    private SavingsPage savingsPage;
    private InsightsPage insightsPage;
    private RepeatingPage repeatingPage;
    private Page current;
    private PinLock pinLock;
    private UndoBar undoBar;
    private byte[] undoSnapshot;
    private javax.swing.Timer undoTimer;

    private JPanel groupList;
    private NavItem homeItem;
    private NavItem personalItem;
    private NavItem iousItem;
    private NavItem savingsItem;
    private NavItem insightsItem;
    private NavItem repeatingItem;
    private NavItem demoItem;
    private JLabel statusLabel;
    private JLabel titleLabel;
    private JLabel subtitleLabel;
    private JPanel actionsSlot;
    private CardLayout pageCards;
    private JPanel pageArea;

    public MainGUI(AppData data, FileManager fileManager) {
        super("Smart Campus Expense Splitter");
        this.data = data;
        this.fileManager = fileManager;
        this.pageKey = "home";

        setSize(1320, 840);
        setMinimumSize(new Dimension(1140, 720));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setIconImages(LogoIcon.windowImages());
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitApp();
            }
        });
        pinLock = new PinLock(fileManager.getFolder());
        Theme.setHideAmounts(data.isHideAmounts());
        final int made = data.runRecurring(LocalDate.now());
        if (pinLock.isSet()) {
            showLock(made);
        } else {
            build();
            reportRepeats(made);
        }
        autoSaver = new AutoSaver(() -> SwingUtilities.invokeLater(() -> saveData(true)), 60000);
        autoSaver.start();
    }

    private void build() {
        getContentPane().removeAll();
        JPanel root = new BackdropPanel(new BorderLayout(), false);
        setContentPane(root);
        root.add(buildSidebar(), BorderLayout.WEST);
        root.add(buildMain(), BorderLayout.CENTER);

        JComponent rp = getRootPane();
        rp.registerKeyboardAction(e -> saveData(false), KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        rp.registerKeyboardAction(e -> exportReport(), KeyStroke.getKeyStroke(KeyEvent.VK_E, InputEvent.CTRL_DOWN_MASK),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        rp.registerKeyboardAction(e -> {
            if (pinLock.isSet()) {
                lockNow();
            }
        }, KeyStroke.getKeyStroke(KeyEvent.VK_L, InputEvent.CTRL_DOWN_MASK), JComponent.WHEN_IN_FOCUSED_WINDOW);
        if (undoBar != null) {
            getLayeredPane().remove(undoBar);
        }
        undoSnapshot = null;
        undoBar = new UndoBar();
        getLayeredPane().add(undoBar, javax.swing.JLayeredPane.POPUP_LAYER);
        undoBar.setVisible(false);

        if (pageKey.equals("group") && (currentGroup == null || !data.getGroups().contains(currentGroup))) {
            pageKey = "home";
        }
        showKey(pageKey);
        root.revalidate();
        root.repaint();
    }

    private JPanel buildSidebar() {
        JPanel side = new BackdropPanel(new BorderLayout(), true);
        side.setPreferredSize(new Dimension(262, 0));
        side.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER),
                BorderFactory.createEmptyBorder(24, 14, 18, 14)));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);

        JPanel brand = new JPanel(new BorderLayout(12, 0));
        brand.setOpaque(false);
        brand.setBorder(BorderFactory.createEmptyBorder(0, 10, 26, 0));
        brand.add(new JLabel(new LogoIcon(32)), BorderLayout.WEST);
        JPanel brandText = new JPanel(new GridLayout(2, 1, 0, 1));
        brandText.setOpaque(false);
        brandText.add(Theme.label("Expense Splitter", Theme.semibold(14.5f), Theme.TEXT));
        brandText.add(Theme.label("Smart Campus", Theme.regular(12), Theme.FAINT));
        brand.add(brandText, BorderLayout.CENTER);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        top.add(left(brand));

        homeItem = new NavItem("Home", null, LineIcon.Shape.HOME, () -> showKey("home"));
        personalItem = new NavItem("Personal", null, LineIcon.Shape.WALLET, () -> showKey("personal"));
        iousItem = new NavItem("IOUs", null, LineIcon.Shape.ARROWS, () -> showKey("ious"));
        top.add(left(homeItem));
        top.add(Box.createVerticalStrut(2));
        top.add(left(personalItem));
        top.add(Box.createVerticalStrut(2));
        top.add(left(iousItem));
        savingsItem = new NavItem("Savings", null, LineIcon.Shape.TARGET, () -> showKey("savings"));
        insightsItem = new NavItem("Insights", null, LineIcon.Shape.PIE, () -> showKey("insights"));
        repeatingItem = new NavItem("Repeating", null, LineIcon.Shape.REPEAT, () -> showKey("repeating"));
        top.add(Box.createVerticalStrut(2));
        top.add(left(savingsItem));
        top.add(Box.createVerticalStrut(2));
        top.add(left(insightsItem));
        top.add(Box.createVerticalStrut(2));
        top.add(left(repeatingItem));
        top.add(Box.createVerticalStrut(26));
        top.add(left(sectionLabel("Groups")));
        groupList = new JPanel();
        groupList.setLayout(new BoxLayout(groupList, BoxLayout.Y_AXIS));
        groupList.setOpaque(false);
        top.add(left(groupList));
        top.add(left(new NavItem("New group", null, LineIcon.Shape.PLUS, () -> createGroup())));

        JPanel bottom = new JPanel();
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.setOpaque(false);
        bottom.add(left(new NavItem("Export report", null, LineIcon.Shape.DOWNLOAD, () -> exportReport())));
        bottom.add(Box.createVerticalStrut(2));
        demoItem = new NavItem("Add demo data", null, LineIcon.Shape.SPARK, () -> toggleDemo());
        bottom.add(left(demoItem));
        statusLabel = Theme.label("Saved on this computer", Theme.regular(12), Theme.FAINT);
        statusLabel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(14, 14, 0, 0)));
        statusLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        bottom.add(Box.createVerticalStrut(14));
        bottom.add(left(statusLabel));

        side.add(top, BorderLayout.NORTH);
        side.add(bottom, BorderLayout.SOUTH);
        return side;
    }

    private JPanel buildMain() {
        JPanel main = new JPanel(new BorderLayout(0, 26));
        main.setOpaque(false);
        main.setBorder(BorderFactory.createEmptyBorder(28, 40, 30, 40));

        JPanel head = new JPanel(new BorderLayout(24, 0));
        head.setOpaque(false);
        JPanel titles = new JPanel();
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.setOpaque(false);
        titleLabel = Theme.label(" ", Theme.bold(27), Theme.TEXT);
        subtitleLabel = Theme.label(" ", Theme.regular(13.5f), Theme.MUTED);
        subtitleLabel.setBorder(BorderFactory.createEmptyBorder(5, 0, 0, 0));
        titles.add(titleLabel);
        titles.add(subtitleLabel);

        actionsSlot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionsSlot.setOpaque(false);
        RoundedButton themeButton = new RoundedButton("", RoundedButton.Kind.GHOST,
                Theme.isDark() ? LineIcon.Shape.SUN : LineIcon.Shape.MOON)
                .iconOnly(Theme.isDark() ? "Switch to the light theme" : "Switch to the dark theme");
        themeButton.addActionListener(e -> toggleTheme());
        RoundedButton eyeButton = new RoundedButton("", RoundedButton.Kind.GHOST,
                Theme.isHideAmounts() ? LineIcon.Shape.EYE_OFF : LineIcon.Shape.EYE)
                .iconOnly(Theme.isHideAmounts() ? "Show amounts" : "Hide amounts");
        eyeButton.addActionListener(e -> toggleHidden());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);
        right.add(actionsSlot);
        right.add(Box.createHorizontalStrut(18));
        right.add(divider());
        right.add(Box.createHorizontalStrut(10));
        right.add(eyeButton);
        right.add(Box.createHorizontalStrut(2));
        right.add(themeButton);
        right.add(Box.createHorizontalStrut(6));
        right.add(new ProfileButton());
        JPanel rightWrap = new JPanel(new BorderLayout());
        rightWrap.setOpaque(false);
        rightWrap.add(right, BorderLayout.NORTH);
        head.add(titles, BorderLayout.WEST);
        head.add(rightWrap, BorderLayout.EAST);

        homePage = new HomePage(this);
        personalPage = new PersonalPage(this);
        iousPage = new IousPage(this);
        groupPage = new GroupPage(this);
        pageCards = new CardLayout();
        pageArea = new JPanel(pageCards);
        pageArea.setOpaque(false);
        pageArea.add(homePage, "home");
        pageArea.add(personalPage, "personal");
        pageArea.add(iousPage, "ious");
        pageArea.add(groupPage, "group");
        savingsPage = new SavingsPage(this);
        insightsPage = new InsightsPage(this);
        repeatingPage = new RepeatingPage(this);
        pageArea.add(savingsPage, "savings");
        pageArea.add(insightsPage, "insights");
        pageArea.add(repeatingPage, "repeating");

        JPanel north = new JPanel(new BorderLayout(0, 18));
        north.setOpaque(false);
        JPanel warning = oldJavaWarning();
        if (warning != null) {
            north.add(warning, BorderLayout.NORTH);
        }
        north.add(head, BorderLayout.CENTER);
        main.add(north, BorderLayout.NORTH);
        main.add(pageArea, BorderLayout.CENTER);
        return main;
    }

    private JComponent divider() {
        JPanel d = new JPanel() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(Theme.BORDER);
                g.fillRect(0, 8, 1, getHeight() - 16);
            }
        };
        d.setOpaque(false);
        d.setPreferredSize(new Dimension(1, 40));
        return d;
    }

    private JPanel oldJavaWarning() {
        String version = System.getProperty("java.specification.version", "");
        boolean windows = System.getProperty("os.name", "").toLowerCase().contains("win");
        if (!windows || !version.startsWith("1.")) {
            return null;
        }
        final RoundedPanel banner = new RoundedPanel(new BorderLayout(14, 0), Theme.mix(Theme.AMBER, Theme.SURFACE, 0.12),
                Theme.mix(Theme.AMBER, Theme.SURFACE, 0.35), 12);
        banner.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 10));
        JLabel text = Theme.label("<html>Running on <b>Java " + version + "</b>, so Windows stretches this window and text looks "
                + "blurry. Open the app with <b>Start.bat</b>, or install Java 17 or newer.</html>", Theme.regular(13), Theme.TEXT);
        RoundedButton dismiss = new RoundedButton("Dismiss", RoundedButton.Kind.GHOST).small();
        dismiss.addActionListener(e -> {
            banner.setVisible(false);
            revalidate();
        });
        banner.add(text, BorderLayout.CENTER);
        banner.add(dismiss, BorderLayout.EAST);
        return banner;
    }

    private JComponent left(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private JLabel sectionLabel(String text) {
        JLabel l = Theme.label(text.toUpperCase(), Theme.tracked(Theme.semibold(11), 0.08f), Theme.FAINT);
        l.setBorder(BorderFactory.createEmptyBorder(0, 14, 10, 0));
        return l;
    }

    private void showKey(String key) {
        pageKey = key;
        if (key.equals("home")) {
            current = homePage;
        } else if (key.equals("personal")) {
            current = personalPage;
        } else if (key.equals("ious")) {
            current = iousPage;
        } else if (key.equals("savings")) {
            current = savingsPage;
        } else if (key.equals("insights")) {
            current = insightsPage;
        } else if (key.equals("repeating")) {
            current = repeatingPage;
        } else {
            current = groupPage;
        }
        pageCards.show(pageArea, key);
        actionsSlot.removeAll();
        for (JComponent c : current.actions()) {
            actionsSlot.add(c);
        }
        actionsSlot.revalidate();
        actionsSlot.repaint();
        refreshAll();
    }

    public void showGroup(Group g) {
        currentGroup = g;
        groupPage.setGroup(g);
        showKey("group");
    }

    public void refreshAll() {
        groupList.removeAll();
        for (final Group g : data.getGroups()) {
            java.awt.Color dot = Theme.tagColor(g.getColorTag());
            if (dot == null) {
                dot = g.isDemo() ? Theme.DEMO : Theme.ACCENT;
            }
            NavItem item = new NavItem(g.getLabel(), dot, null, () -> showGroup(g));
            item.setSelected(pageKey.equals("group") && g == currentGroup);
            item.setAlignmentX(Component.LEFT_ALIGNMENT);
            groupList.add(item);
            groupList.add(Box.createVerticalStrut(2));
        }
        groupList.revalidate();
        groupList.repaint();
        homeItem.setSelected(pageKey.equals("home"));
        personalItem.setSelected(pageKey.equals("personal"));
        iousItem.setSelected(pageKey.equals("ious"));
        savingsItem.setSelected(pageKey.equals("savings"));
        insightsItem.setSelected(pageKey.equals("insights"));
        repeatingItem.setSelected(pageKey.equals("repeating"));
        int open = 0;
        for (Iou i : data.getIous()) {
            if (!i.isPaid()) {
                open++;
            }
        }
        iousItem.setBadge(open == 0 ? "" : String.valueOf(open));
        demoItem.setText(data.hasDemoData() ? "Remove demo data" : "Add demo data");

        current.refresh();
        titleLabel.setText(current.title());
        subtitleLabel.setText(current.subtitle());
    }

    public void changed() {
        summary = null;
        saveData(true);
        refreshAll();
    }

    public AppData getData() {
        return data;
    }

    public void showKeyPublic(String key) {
        showKey(key);
    }

    private void reportRepeats(int made) {
        if (made > 0) {
            saveData(true);
            setStatus(made + (made == 1 ? " repeating item added" : " repeating items added"));
        }
    }

    public interface Change {
        void run() throws Exception;
    }

    public boolean undoable(String message, Change change) {
        byte[] snap = snapshot();
        try {
            change.run();
        } catch (Dialogs.Cancelled c) {
            restore(snap);
            return false;
        } catch (Exception e) {
            if (snap != null) {
                restore(snap);
            }
            showError(e.getMessage());
            refreshAll();
            return false;
        }
        changed();
        offerUndo(message, snap);
        return true;
    }

    public Object checkpoint() {
        return snapshot();
    }

    public void committed(String message, Object snap) {
        changed();
        offerUndo(message, (byte[]) snap);
    }

    private byte[] snapshot() {
        try {
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
            try (java.io.ObjectOutputStream out = new java.io.ObjectOutputStream(bytes)) {
                out.writeObject(data);
            }
            return bytes.toByteArray();
        } catch (IOException e) {
            return null;
        }
    }

    private void restore(byte[] snap) {
        if (snap == null) {
            return;
        }
        try (java.io.ObjectInputStream in = new java.io.ObjectInputStream(new java.io.ByteArrayInputStream(snap))) {
            AppData restored = (AppData) in.readObject();
            String groupId = currentGroup == null ? null : currentGroup.getId();
            data = restored;
            summary = null;
            currentGroup = null;
            for (Group g : data.getGroups()) {
                if (g.getId().equals(groupId)) {
                    currentGroup = g;
                }
            }
            if (pageKey.equals("group")) {
                if (currentGroup == null) {
                    pageKey = "home";
                } else {
                    groupPage.setGroup(currentGroup);
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            showError("Could not undo: " + e.getMessage());
        }
    }

    private void offerUndo(String message, byte[] snap) {
        if (snap == null || undoBar == null) {
            return;
        }
        undoSnapshot = snap;
        undoBar.show(message);
        if (undoTimer != null) {
            undoTimer.stop();
        }
        undoTimer = new javax.swing.Timer(9000, e -> hideUndo());
        undoTimer.setRepeats(false);
        undoTimer.start();
    }

    private void hideUndo() {
        undoSnapshot = null;
        if (undoBar != null) {
            undoBar.setVisible(false);
        }
    }

    private void undo() {
        byte[] snap = undoSnapshot;
        hideUndo();
        if (snap != null) {
            restore(snap);
            showKey(pageKey);
            changed();
            setStatus("Undone");
        }
    }

    private class UndoBar extends JPanel {
        private static final long serialVersionUID = 1L;
        private JLabel text;

        UndoBar() {
            super(new BorderLayout(18, 0));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 8));
            text = Theme.label("", Theme.medium(13), Theme.INK_TEXT);
            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
            buttons.setOpaque(false);
            JLabel undoLink = Theme.label("Undo", Theme.bold(13), Theme.isDark() ? Theme.BG : Theme.mix(Theme.ACCENT, Theme.INK_TEXT, 0.35));
            undoLink.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            undoLink.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
            undoLink.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    undo();
                }
            });
            JLabel close = new JLabel(new LineIcon(LineIcon.Shape.CLOSE, 14, Theme.INK_TEXT));
            close.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            close.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            close.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    hideUndo();
                }
            });
            buttons.add(undoLink);
            buttons.add(close);
            add(text, BorderLayout.CENTER);
            add(buttons, BorderLayout.EAST);
            addMouseListener(new MouseAdapter() {
            });
        }

        void show(String message) {
            text.setText(message);
            Dimension pref = getPreferredSize();
            int w = Math.max(pref.width, 320);
            JComponent lp = getLayeredPane();
            setBounds((lp.getWidth() - w) / 2 + 131, lp.getHeight() - pref.height - 30, w, pref.height);
            setVisible(true);
            revalidate();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            for (int i = 0; i < 6; i++) {
                g2.setColor(new java.awt.Color(0, 0, 0, 6));
                g2.fillRoundRect(i - 2, i, getWidth() - i * 2 + 4, getHeight() - i * 2 + 4, getHeight(), getHeight());
            }
            g2.setColor(Theme.INK);
            g2.fillRoundRect(0, 0, getWidth(), getHeight() - 2, getHeight() - 2, getHeight() - 2);
            g2.dispose();
        }
    }

    private void toggleHidden() {
        data.setHideAmounts(!data.isHideAmounts());
        Theme.setHideAmounts(data.isHideAmounts());
        build();
        changed();
    }

    public PinLock getPinLock() {
        return pinLock;
    }

    public void lockNow() {
        saveData(true);
        hideUndo();
        showLock(0);
    }

    private void showLock(final int madeOnUnlock) {
        if (undoBar != null) {
            getLayeredPane().remove(undoBar);
            undoBar = null;
        }
        getContentPane().removeAll();
        JPanel root = new BackdropPanel(new java.awt.GridBagLayout(), false);
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 18));
        card.setBorder(BorderFactory.createEmptyBorder(34, 40, 30, 40));
        JPanel head = new JPanel();
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.setOpaque(false);
        JLabel logo = new JLabel(new LogoIcon(44));
        logo.setAlignmentX(0.5f);
        JLabel title = Theme.label("Enter your PIN", Theme.semibold(18), Theme.TEXT);
        title.setAlignmentX(0.5f);
        title.setBorder(BorderFactory.createEmptyBorder(16, 0, 4, 0));
        JLabel sub = Theme.label("Smart Campus Expense Splitter is locked.", Theme.regular(13), Theme.MUTED);
        sub.setAlignmentX(0.5f);
        head.add(logo);
        head.add(title);
        head.add(sub);
        final javax.swing.JPasswordField field = new javax.swing.JPasswordField(8);
        field.setFont(Theme.semibold(20));
        field.setHorizontalAlignment(javax.swing.JTextField.CENTER);
        field.setForeground(Theme.TEXT);
        field.setCaretColor(Theme.TEXT);
        field.setBackground(Theme.INPUT);
        field.setEchoChar('\u2022');
        field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.INPUT_BORDER),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        final JLabel message = Theme.label(" ", Theme.medium(12.5f), Theme.RED);
        message.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        final RoundedButton unlock = new RoundedButton("Unlock", RoundedButton.Kind.PRIMARY, LineIcon.Shape.LOCK);
        final int[] wrong = { 0 };
        unlock.addActionListener(e -> {
            String pin = new String(field.getPassword());
            if (pinLock.check(pin)) {
                build();
                reportRepeats(madeOnUnlock);
                return;
            }
            wrong[0]++;
            field.setText("");
            if (wrong[0] >= 5) {
                field.setEnabled(false);
                unlock.setEnabled(false);
                final int[] left = { 30 };
                message.setText("Too many tries. Wait 30 seconds.");
                final javax.swing.Timer t = new javax.swing.Timer(1000, null);
                t.addActionListener(ev -> {
                    left[0]--;
                    if (left[0] <= 0) {
                        t.stop();
                        wrong[0] = 0;
                        field.setEnabled(true);
                        unlock.setEnabled(true);
                        message.setText(" ");
                        field.requestFocusInWindow();
                    } else {
                        message.setText("Too many tries. Wait " + left[0] + " seconds.");
                    }
                });
                t.start();
            } else {
                message.setText("That PIN isn't right.");
            }
        });
        JLabel forgot = Theme.label("Forgot your PIN?", Theme.medium(12.5f), Theme.ACCENT);
        forgot.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        forgot.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        forgot.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                Dialogs.info(MainGUI.this, "Forgot your PIN?", "The PIN only keeps other people from glancing at the "
                        + "app. To remove it, close the app, delete this file and open the app again. Your data is "
                        + "not affected.\n\n" + pinLock.getFile().getAbsolutePath());
            }
        });
        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setOpaque(false);
        center.add(field, BorderLayout.CENTER);
        center.add(message, BorderLayout.SOUTH);
        JPanel bottom = new JPanel(new BorderLayout(0, 14));
        bottom.setOpaque(false);
        bottom.add(unlock, BorderLayout.CENTER);
        bottom.add(forgot, BorderLayout.SOUTH);
        card.add(head, BorderLayout.NORTH);
        card.add(center, BorderLayout.CENTER);
        card.add(bottom, BorderLayout.SOUTH);
        card.setPreferredSize(new Dimension(380, card.getPreferredSize().height));
        root.add(card);
        setContentPane(root);
        getRootPane().setDefaultButton(unlock);
        root.revalidate();
        root.repaint();
        SwingUtilities.invokeLater(() -> field.requestFocusInWindow());
    }

    public Summary summary() {
        if (summary == null) {
            summary = new Summary(data);
        }
        return summary;
    }

    public FileManager getFileManager() {
        return fileManager;
    }

    private void toggleTheme() {
        data.setDarkMode(!data.isDarkMode());
        Theme.apply(data.isDarkMode());
        build();
        changed();
    }

    public void createGroup() {
        Group g = GroupDialog.create(this);
        if (g != null) {
            showGroup(g);
            changed();
            setStatus("Created " + g.getName());
        }
    }

    public void deleteGroup(Group g) {
        String message = "\"" + g.getName() + "\" and all of its expenses and payments will be removed. This cannot be undone.";
        double left = g.getOutstanding();
        if (left > 0.009) {
            message = "This group still has " + Theme.money(g.getCurrency(), left)
                    + " that hasn't been paid back.\n\n" + message;
        }
        if (Dialogs.confirm(this, "Delete this group?", message.replace(" This cannot be undone.", ""), "Delete group",
                true)) {
            pageKey = "home";
            final String name = g.getName();
            undoable("Deleted " + name, () -> data.removeGroup(g));
            showKey("home");
        }
    }

    public void openPerson(Person p) {
        if (p.isSelf()) {
            ProfileDialog.open(this);
        } else {
            PersonDialog.open(this, p);
        }
    }

    public String describeSettle(List<Person> people) {
        StringBuilder sb = new StringBuilder();
        for (Person p : people) {
            if (p.isSelf()) {
                continue;
            }
            String text = Format.withYouText(summary().withMe(p.getId()), p.getDisplayName());
            sb.append(sb.length() == 0 ? "" : "\n").append(text);
        }
        return sb.toString();
    }

    public void settleUp(List<Person> people) {
        List<Person> others = new ArrayList<Person>();
        for (Person p : people) {
            if (!p.isSelf() && !summary().withMe(p.getId()).isEmpty()) {
                others.add(p);
            }
        }
        if (others.isEmpty()) {
            Dialogs.info(this, "Nothing to settle", "Nothing is owed between you and "
                    + (people.size() == 1 ? people.get(0).getDisplayName() : "the selected people") + ".");
            return;
        }
        String message = describeSettle(others) + "\n\nEverything above will be marked as paid today: open IOUs are "
                + "paid in full and group debts are recorded as paid back.";
        if (!Dialogs.confirm(this, "Settle up?", message, "Mark all as paid", false)) {
            return;
        }
        final String me = data.getSelf().getId();
        final LocalDate today = LocalDate.now();
        undoable("Settled up with " + (others.size() == 1 ? others.get(0).getDisplayName() : others.size() + " people"), () -> {
            for (Person p : others) {
                for (Iou i : data.iousWith(p.getId())) {
                    i.payInFull(today);
                }
                for (Group g : data.getGroups()) {
                    for (Debt d : g.getSettlementPlan()) {
                        boolean mine = (d.getFrom().equals(me) && d.getTo().equals(p.getId()))
                                || (d.getTo().equals(me) && d.getFrom().equals(p.getId()));
                        if (mine) {
                            g.recordPayment(d.getFrom(), d.getTo(), d.getAmount(), today);
                        }
                    }
                }
            }
        });
    }

    public void deletePeople(List<Person> people) {
        List<Person> targets = new ArrayList<Person>();
        for (Person p : people) {
            if (!p.isSelf()) {
                targets.add(p);
            }
        }
        if (targets.isEmpty()) {
            showError("You can't remove yourself.");
            return;
        }
        String who = targets.size() == 1 ? targets.get(0).getDisplayName() : targets.size() + " people";
        if (!Dialogs.confirm(this, "Remove " + who + "?", "People with IOUs or group expenses are kept, since removing "
                + "them would change balances. Everyone else is removed for good.", "Remove", true)) {
            return;
        }
        final List<String> kept = new ArrayList<String>();
        undoable("Removed " + who, () -> {
            for (Person p : targets) {
                try {
                    data.removePerson(p);
                } catch (SplitterException e) {
                    kept.add(p.getDisplayName());
                }
            }
        });
        if (!kept.isEmpty()) {
            Dialogs.info(this, "Some people were kept", String.join(", ", kept)
                    + (kept.size() == 1 ? " still has" : " still have")
                    + " IOUs or group expenses. Delete those first if you want to remove them.");
        }
    }

    public Person commitPerson(Person p) {
        if (data.findPerson(p.getId()) == null) {
            data.addPerson(p);
        }
        return p;
    }

    private void toggleDemo() {
        if (data.hasDemoData()) {
            if (!Dialogs.confirm(this, "Remove demo data?", "Everything marked (Demo) is removed. Your own data stays "
                    + "exactly as it is.", "Remove demo data", true)) {
                return;
            }
            undoable("Demo data removed", () -> {
                data.removeDemoData();
                if (currentGroup != null && !data.getGroups().contains(currentGroup)) {
                    pageKey = "home";
                }
            });
            showKey(pageKey);
            return;
        }
        if (!Dialogs.confirm(this, "Add demo data?", "Sample people, two groups, IOUs and personal entries are added "
                + "next to your own data. Every demo item is marked (Demo) and can be removed in one click later.",
                "Add demo data", false)) {
            return;
        }
        try {
            SampleData.addTo(data);
            data.runRecurring(LocalDate.now());
            changed();
            setStatus("Demo data added");
        } catch (SplitterException e) {
            showError(e.getMessage());
        }
    }

    public void saveData(boolean auto) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        try {
            fileManager.save(data);
            setStatus("Saved at " + time);
        } catch (IOException ex) {
            if (auto) {
                setStatus("Saving failed at " + time);
            } else {
                showError("Could not save data: " + ex.getMessage());
            }
        }
    }

    private void exportReport() {
        final int[] choice = { 0 };
        final javax.swing.JDialog d = new javax.swing.JDialog(this, "Export", javax.swing.JDialog.DEFAULT_MODALITY_TYPE);
        JPanel options = new JPanel(new java.awt.GridLayout(1, 2, 14, 0));
        options.setOpaque(false);
        options.add(exportOption(d, choice, 1, LineIcon.Shape.RECEIPT, "Readable report",
                "One text file with people, IOUs, personal entries, budgets, savings and every group."));
        options.add(exportOption(d, choice, 2, LineIcon.Shape.LIST, "Spreadsheet files",
                "CSV files you can open in Excel or Google Sheets, one per section."));
        RoundedButton cancel = new RoundedButton("Cancel", RoundedButton.Kind.GHOST);
        cancel.addActionListener(e -> d.dispose());
        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        foot.setOpaque(false);
        foot.add(cancel);
        Dialogs.decorate(d, "Export", "Everything is saved into the reports folder next to your data.", options, foot);
        Dialogs.present(d);
        if (choice[0] == 2) {
            try {
                File dir = fileManager.exportCsv(data);
                setStatus("Spreadsheets exported");
                if (Dialogs.confirm(this, "Spreadsheets exported", "Saved to\n" + dir.getAbsolutePath(), "Open folder",
                        false)) {
                    Desktop.getDesktop().open(dir);
                }
            } catch (IOException | UnsupportedOperationException ex) {
                showError("Could not export or open the files: " + ex.getMessage());
            }
            return;
        }
        if (choice[0] != 1) {
            return;
        }
        try {
            final File file = fileManager.exportReport(data);
            setStatus("Report exported");
            JLabel body = Theme.label("<html><div style='width:360px'>The report covers your people, IOUs, personal "
                    + "entries and every group.<br><br>Saved to<br>" + file.getAbsolutePath() + "</div></html>",
                    Theme.regular(13.5f), Theme.TEXT);
            if (Dialogs.show(this, "Report exported", null, body, "Open report", "Close", false)) {
                Desktop.getDesktop().open(file);
            }
        } catch (IOException | UnsupportedOperationException ex) {
            showError("Could not export or open the report: " + ex.getMessage());
        }
    }

    private JComponent exportOption(final javax.swing.JDialog d, final int[] choice, final int value,
            LineIcon.Shape icon, String title, String text) {
        final RoundedPanel p = new RoundedPanel(new BorderLayout(0, 8), Theme.INPUT, Theme.BORDER, 14);
        p.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        JLabel t = Theme.label(title, Theme.semibold(14), Theme.TEXT);
        t.setIcon(new LineIcon(icon, 20, Theme.ACCENT));
        t.setIconTextGap(10);
        p.add(t, BorderLayout.NORTH);
        p.add(Theme.label("<html><div style='width:190px'>" + text + "</div></html>", Theme.regular(12.5f), Theme.MUTED),
                BorderLayout.CENTER);
        p.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        p.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                choice[0] = value;
                d.dispose();
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                p.setFill(Theme.SURFACE_2);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                p.setFill(Theme.INPUT);
            }
        });
        return p;
    }

    public void openDataFolder() {
        try {
            Desktop.getDesktop().open(fileManager.getFolder());
        } catch (IOException | UnsupportedOperationException ex) {
            showError("Could not open the folder: " + ex.getMessage());
        }
    }

    public void bringToFront() {
        SwingUtilities.invokeLater(() -> {
            if ((getExtendedState() & Frame.ICONIFIED) != 0) {
                setExtendedState(getExtendedState() & ~Frame.ICONIFIED);
            }
            setVisible(true);
            setAlwaysOnTop(true);
            toFront();
            requestFocus();
            setAlwaysOnTop(false);
        });
    }

    private void exitApp() {
        autoSaver.stopSaving();
        saveData(false);
        dispose();
        System.exit(0);
    }

    public void setStatus(String text) {
        if (statusLabel != null) {
            statusLabel.setText(text);
        }
    }

    public void showError(String message) {
        Dialogs.error(this, message);
    }

    private class ProfileButton extends JComponent {
        private static final long serialVersionUID = 1L;
        private boolean hover;

        ProfileButton() {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Your profile");
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    ProfileDialog.open(MainGUI.this);
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(40, 40);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.smooth(g2);
            if (hover) {
                g2.setColor(Theme.mix(Theme.ACCENT, Theme.BG, 0.35));
                g2.fillOval(0, 0, 40, 40);
            }
            new AvatarIcon(data.getSelf(), 34).paintIcon(this, g2, 3, 3);
            g2.dispose();
        }
    }
}
