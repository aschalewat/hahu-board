package hahuboard.ui;

import hahuboard.chart.FidelChart;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;

/**
 * Supplies a font that really contains the Ethiopic letters. Many machines have none (or a
 * poor one) for this script, so Abyssinica SIL (SIL Open Font License, see
 * {@code /fonts/OFL-AbyssinicaSIL.txt}) is bundled and registered at startup. If loading it fails
 * the code falls back to the first installed font that can display the whole chart.
 */
public final class Fonts {

    private static final String BUNDLED = "/fonts/AbyssinicaSIL-Regular.ttf";
    private static final String[] SYSTEM_CANDIDATES = {"Nyala", "Abyssinica SIL", "Noto Sans Ethiopic",
            "Noto Serif Ethiopic", "Segoe UI Historic", "Kefa", "Ebrima"};

    private static Font base;

    private Fonts() {
    }

    /** An Ethiopic-capable font of the given pixel size. */
    public static synchronized Font ethiopic(float size) {
        if (base == null) {
            base = load();
        }
        return base.deriveFont(Font.PLAIN, size);
    }

    /** The look-and-feel's normal text font in the given style and size (never null, even without a LaF). */
    public static Font ui(int style, float size) {
        Font f = javax.swing.UIManager.getFont("Label.font");
        return (f == null ? new Font(Font.DIALOG, Font.PLAIN, 12) : f).deriveFont(style, size);
    }

    /** Whether the font returned by {@link #ethiopic(float)} can draw every letter of the chart. */
    public static boolean coversChart() {
        Font f = ethiopic(12f);
        return FidelChart.all().stream().allMatch(l -> f.canDisplay(l.glyph().charAt(0)));
    }

    private static Font load() {
        try (InputStream in = Fonts.class.getResourceAsStream(BUNDLED)) {
            if (in != null) {
                Font font = Font.createFont(Font.TRUETYPE_FONT, in);
                GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
                return font;
            }
        } catch (IOException | FontFormatException e) {
            System.getLogger(Fonts.class.getName()).log(System.Logger.Level.WARNING,
                    "Bundled Ethiopic font could not be loaded; trying installed fonts", e);
        }
        for (String name : SYSTEM_CANDIDATES) {
            Font candidate = new Font(name, Font.PLAIN, 12);
            if (candidate.getFamily().equalsIgnoreCase(name) && candidate.canDisplay('\u1200')) {
                return candidate;
            }
        }
        return new Font(Font.DIALOG, Font.PLAIN, 12);
    }
}
