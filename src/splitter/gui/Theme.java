package splitter.gui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.font.TextAttribute;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.UIManager;
import javax.swing.plaf.metal.DefaultMetalTheme;
import javax.swing.plaf.metal.MetalLookAndFeel;

import splitter.model.ColorTag;

public class Theme {

    public static Color BG;
    public static Color SIDEBAR;
    public static Color SURFACE;
    public static Color SURFACE_2;
    public static Color SURFACE_3;
    public static Color BORDER;
    public static Color DIVIDER;
    public static Color INPUT;
    public static Color INPUT_BORDER;
    public static Color TEXT;
    public static Color MUTED;
    public static Color FAINT;
    public static Color INK;
    public static Color INK_HOVER;
    public static Color INK_TEXT;
    public static Color ACCENT;
    public static Color ACCENT_HOVER;
    public static Color ACCENT_SOFT;
    public static Color GREEN;
    public static Color RED;
    public static Color AMBER;
    public static Color BLUE;
    public static Color BRICK;
    public static Color DEMO;

    private static boolean dark;

    private static Font regular;
    private static Font medium;
    private static Font semibold;
    private static Font bold;

    public static void init(boolean darkMode) {
        try {
            MetalLookAndFeel.setCurrentTheme(new DefaultMetalTheme());
            UIManager.setLookAndFeel(new MetalLookAndFeel());
        } catch (Exception e) {
            System.out.println("Could not set look and feel: " + e.getMessage());
        }
        loadFonts();
        apply(darkMode);
    }

    public static void apply(boolean darkMode) {
        dark = darkMode;
        if (darkMode) {
            BG = new Color(0x2B2623);
            SIDEBAR = new Color(0x25201D);
            SURFACE = new Color(0x342E2A);
            SURFACE_2 = new Color(0x3B3430);
            SURFACE_3 = new Color(0x473F3A);
            BORDER = new Color(0x4A423C);
            DIVIDER = new Color(0x3E3732);
            INPUT = new Color(0x2F2926);
            INPUT_BORDER = new Color(0x5A5048);
            TEXT = new Color(0xEDE6DC);
            MUTED = new Color(0xB5AA9D);
            FAINT = new Color(0x887C70);
            INK = new Color(0xD8C3A2);
            INK_HOVER = new Color(0xE6D3B4);
            INK_TEXT = new Color(0x2B2623);
            ACCENT = new Color(0x93B9A0);
            ACCENT_HOVER = new Color(0xA9CBB4);
            ACCENT_SOFT = new Color(0x3C4A40);
            GREEN = new Color(0x8CC79A);
            RED = new Color(0xE38B7A);
            AMBER = new Color(0xDDAE66);
            BLUE = new Color(0x8DB0D3);
            BRICK = new Color(0xD3937A);
            DEMO = new Color(0xD1A866);
        } else {
            BG = new Color(0xE8E3D9);
            SIDEBAR = new Color(0xDCD5C8);
            SURFACE = new Color(0xF3EFE7);
            SURFACE_2 = new Color(0xEAE5DB);
            SURFACE_3 = new Color(0xDED8CC);
            BORDER = new Color(0xD5CDBF);
            DIVIDER = new Color(0xE1DACE);
            INPUT = new Color(0xFAF7F1);
            INPUT_BORDER = new Color(0xCDC5B6);
            TEXT = new Color(0x2C2A26);
            MUTED = new Color(0x6A665E);
            FAINT = new Color(0x9A948A);
            INK = new Color(0x3F4C41);
            INK_HOVER = new Color(0x4E5D50);
            INK_TEXT = new Color(0xF6F2EA);
            ACCENT = new Color(0x557A64);
            ACCENT_HOVER = new Color(0x648B73);
            ACCENT_SOFT = new Color(0xDAE3D6);
            GREEN = new Color(0x3C7A4B);
            RED = new Color(0xAE4B3D);
            AMBER = new Color(0xA16C1F);
            BLUE = new Color(0x46698A);
            BRICK = new Color(0xA45B44);
            DEMO = new Color(0xB0843C);
        }

        UIManager.put("Panel.background", BG);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("Viewport.background", SURFACE);
        UIManager.put("ScrollPane.background", SURFACE);
        UIManager.put("ComboBox.background", INPUT);
        UIManager.put("ComboBox.foreground", TEXT);
        UIManager.put("ComboBox.selectionBackground", ACCENT_SOFT);
        UIManager.put("ComboBox.selectionForeground", TEXT);
        UIManager.put("List.background", INPUT);
        UIManager.put("List.foreground", TEXT);
        UIManager.put("List.selectionBackground", ACCENT_SOFT);
        UIManager.put("List.selectionForeground", TEXT);
        UIManager.put("PopupMenu.background", SURFACE);
        UIManager.put("PopupMenu.border", BorderFactory.createLineBorder(BORDER));
        UIManager.put("MenuItem.background", SURFACE);
        UIManager.put("MenuItem.foreground", TEXT);
        UIManager.put("MenuItem.selectionBackground", SURFACE_3);
        UIManager.put("MenuItem.selectionForeground", TEXT);
        UIManager.put("PopupMenu.consumeEventOnClose", Boolean.TRUE);
        UIManager.put("ToolTip.background", INK);
        UIManager.put("ToolTip.foreground", INK_TEXT);
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(6, 8, 6, 8));
    }

    public static boolean isDark() {
        return dark;
    }

    public static Color tagColor(ColorTag tag) {
        switch (tag) {
        case SAGE:
            return dark ? new Color(0x86B48F) : new Color(0x5E8A62);
        case SKY:
            return dark ? new Color(0x84AACF) : new Color(0x4C7CA8);
        case SAND:
            return dark ? new Color(0xCDB27E) : new Color(0x9C7F45);
        case ROSE:
            return dark ? new Color(0xD99A9F) : new Color(0xB0646C);
        case SLATE:
            return dark ? new Color(0xA2A9B4) : new Color(0x66707E);
        default:
            return null;
        }
    }

    private static void loadFonts() {
        List<String> families = Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        boolean windows = System.getProperty("os.name", "").toLowerCase().contains("win");
        if (windows && families.contains("Segoe UI")) {
            regular = new Font("Segoe UI", Font.PLAIN, 13);
            medium = regular;
            semibold = families.contains("Segoe UI Semibold") ? new Font("Segoe UI Semibold", Font.PLAIN, 13)
                    : new Font("Segoe UI", Font.BOLD, 13);
            bold = new Font("Segoe UI", Font.BOLD, 13);
            return;
        }
        regular = loadInter("Inter-Regular.otf", Font.PLAIN);
        medium = loadInter("Inter-Medium.otf", Font.PLAIN);
        semibold = loadInter("Inter-SemiBold.otf", Font.BOLD);
        bold = loadInter("Inter-Bold.otf", Font.BOLD);
    }

    private static Font loadInter(String file, int fallbackStyle) {
        try (InputStream in = Theme.class.getResourceAsStream("/splitter/gui/fonts/" + file)) {
            if (in != null) {
                Font f = Font.createFont(Font.TRUETYPE_FONT, in);
                GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);
                return f;
            }
        } catch (Exception e) {
            System.out.println("Could not load font " + file + ", using a system font instead.");
        }
        return new Font("SansSerif", fallbackStyle, 13);
    }

    public static Font regular(float size) {
        return regular.deriveFont(size);
    }

    public static Font medium(float size) {
        return medium.deriveFont(size);
    }

    public static Font semibold(float size) {
        return semibold.deriveFont(size);
    }

    public static Font bold(float size) {
        return bold.deriveFont(size);
    }

    public static Font tracked(Font font, float tracking) {
        Map<TextAttribute, Object> attributes = Collections.<TextAttribute, Object>singletonMap(TextAttribute.TRACKING, tracking);
        return font.deriveFont(attributes);
    }

    public static void smooth(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        Object hints = Toolkit.getDefaultToolkit().getDesktopProperty("awt.font.desktophints");
        if (hints instanceof Map) {
            g.addRenderingHints((Map<?, ?>) hints);
        } else {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        }
    }

    private static boolean hideAmounts;

    public static void setHideAmounts(boolean hide) {
        hideAmounts = hide;
    }

    public static boolean isHideAmounts() {
        return hideAmounts;
    }

    public static String money(String currency, double value) {
        if (hideAmounts) {
            return currency + " \u2022\u2022\u2022\u2022\u2022";
        }
        return String.format("%s %,.2f", currency, value);
    }

    public static String plain(double value) {
        return hideAmounts ? "\u2022\u2022\u2022" : String.format("%,.0f", value);
    }

    private static final int[] PALETTE_LIGHT = { 0x557A64, 0xA16C1F, 0x46698A, 0xA45B44, 0x8C6E4A, 0x6E7B3C, 0xB5545C,
            0x3E7F86, 0x8A7A55, 0x66707E };
    private static final int[] PALETTE_DARK = { 0x93B9A0, 0xDDAE66, 0x8DB0D3, 0xD3937A, 0xC8A27E, 0xB5C27C, 0xE3949A,
            0x86C1C7, 0xC9B98E, 0xA9B0BB };

    public static Color series(int index) {
        int[] p = dark ? PALETTE_DARK : PALETTE_LIGHT;
        return new Color(p[Math.floorMod(index, p.length)]);
    }

    public static String moneyLines(Map<String, Double> values, String empty) {
        if (values.isEmpty()) {
            return empty;
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Double> e : values.entrySet()) {
            sb.append(sb.length() == 0 ? "" : ", ").append(money(e.getKey(), Math.abs(e.getValue())));
        }
        return sb.toString();
    }

    public static double parseNumber(String text, String label) {
        String cleaned = text.trim().replace(",", "");
        if (cleaned.isEmpty()) {
            throw new NumberFormatException("Please enter " + label + ".");
        }
        try {
            double v = Double.parseDouble(cleaned);
            if (Double.isNaN(v) || Double.isInfinite(v)) {
                throw new NumberFormatException();
            }
            return v;
        } catch (NumberFormatException e) {
            throw new NumberFormatException(capitalise(label) + " must be a number, for example 250 or 99.50.");
        }
    }

    private static String capitalise(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    public static Color categoryColor(String category) {
        if (category.equals("Food")) {
            return AMBER;
        } else if (category.equals("Travel") || category.equals("Transport")) {
            return BLUE;
        } else if (category.equals("Rent") || category.equals("Bills")) {
            return ACCENT;
        } else if (category.equals("Allowance")) {
            return GREEN;
        } else if (category.equals("Shopping") || category.equals("Entertainment")) {
            return BRICK;
        }
        return MUTED;
    }

    public static Color mix(Color c, Color base, double amount) {
        int r = (int) (c.getRed() * amount + base.getRed() * (1 - amount));
        int g = (int) (c.getGreen() * amount + base.getGreen() * (1 - amount));
        int b = (int) (c.getBlue() * amount + base.getBlue() * (1 - amount));
        return new Color(r, g, b);
    }

    public static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }

    public static JLabel fieldLabel(String text) {
        JLabel l = label(text, medium(12.5f), MUTED);
        l.setBorder(BorderFactory.createEmptyBorder(0, 1, 7, 0));
        return l;
    }
}
