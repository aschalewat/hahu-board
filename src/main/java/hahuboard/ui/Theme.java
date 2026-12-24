package hahuboard.ui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import java.awt.Color;
import java.util.Map;
import javax.swing.UIManager;

/** Colours and look-and-feel setup. The palette borrows the Ethiopian flag: green, yellow, red. */
public final class Theme {

    public static final Color BACKGROUND = new Color(0x12151C);
    public static final Color SURFACE = new Color(0x1B2029);
    public static final Color SURFACE_HIGH = new Color(0x252B37);
    public static final Color OUTLINE = new Color(0x343C4B);
    public static final Color TEXT = new Color(0xE8ECF3);
    public static final Color TEXT_DIM = new Color(0x8E98AB);
    public static final Color GREEN = new Color(0x2FBF71);
    public static final Color YELLOW = new Color(0xFCC93B);
    public static final Color RED = new Color(0xEF4B4B);

    /** One colour per vowel order (first to seventh), to help the eye learn the columns. */
    private static final Color[] ORDER_COLOURS = {
        new Color(0x4C8DFF), new Color(0x2FBF71), new Color(0xFCC93B), new Color(0xFF8A4C),
        new Color(0xE262A8), new Color(0x9B7BFF), new Color(0x35C4D6)};

    private Theme() {
    }

    public static Color orderColour(int order) {
        return ORDER_COLOURS[order];
    }

    /** Installs FlatLaf dark with rounded controls. Call once, before creating any component. */
    public static void install() {
        FlatLaf.setGlobalExtraDefaults(Map.of("@accentColor", "#FCC93B"));
        FlatDarkLaf.setup();
        UIManager.put("Component.arc", 12);
        UIManager.put("Button.arc", 12);
        UIManager.put("TextComponent.arc", 12);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("TextArea.background", SURFACE);
        UIManager.put("TextField.background", SURFACE);
        UIManager.put("Button.background", SURFACE_HIGH);
        UIManager.put("ComboBox.background", SURFACE_HIGH);
        UIManager.put("Button.default.foreground", Color.BLACK);
    }
}
