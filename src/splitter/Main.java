package splitter;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import splitter.gui.Dialogs;
import splitter.gui.MainGUI;
import splitter.gui.Theme;
import splitter.model.AppData;
import splitter.storage.FileManager;
import splitter.storage.InstanceLock;

public class Main {

    private static MainGUI window;

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        final FileManager fileManager = new FileManager();

        InstanceLock lock = new InstanceLock(fileManager.getFolder());
        if (!lock.acquire()) {
            if (!lock.signalRunningCopy()) {
                JOptionPane.showMessageDialog(null, "Smart Campus Expense Splitter is already open.");
            }
            System.exit(0);
            return;
        }

        AppData loaded;
        try {
            loaded = fileManager.load();
        } catch (Exception e) {
            loaded = new AppData();
        }
        final AppData data = loaded;
        Theme.init(data.isDarkMode());

        SwingUtilities.invokeLater(() -> {
            window = new MainGUI(data, fileManager);
            window.setVisible(true);
            if (fileManager.getRecoveryNote() != null) {
                Dialogs.info(window, "Started fresh", fileManager.getRecoveryNote());
            }
        });
        lock.listen(() -> {
            if (window != null) {
                window.bringToFront();
            }
        });
    }
}
