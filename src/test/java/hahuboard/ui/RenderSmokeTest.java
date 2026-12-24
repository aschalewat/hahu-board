package hahuboard.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hahuboard.chart.Fidel;
import hahuboard.chart.FidelChart;
import hahuboard.game.Difficulty;
import hahuboard.game.GameEngine;
import hahuboard.game.GameListener;
import hahuboard.game.LetterPool;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Headless checks that the custom-painted views draw something and map clicks correctly. */
class RenderSmokeTest {

    private static BufferedImage paint(javax.swing.JComponent c, int w, int h) {
        c.setSize(w, h);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Theme.BACKGROUND);
        g.fillRect(0, 0, w, h);
        c.paint(g);
        g.dispose();
        return img;
    }

    private static int distinctColours(BufferedImage img) {
        Set<Integer> colours = new HashSet<>();
        for (int y = 0; y < img.getHeight(); y += 2) {
            for (int x = 0; x < img.getWidth(); x += 2) {
                colours.add(img.getRGB(x, y));
            }
        }
        return colours.size();
    }

    @Test
    void bundledFontDrawsTheWholeChart() {
        assertTrue(Fonts.coversChart());
        assertTrue(Fonts.ethiopic(20f).getFamily().toLowerCase().contains("abyssinica"));
    }

    @Test
    void chartViewDrawsAndMapsClicksToLetters() {
        Fidel[] picked = new Fidel[1];
        ChartView view = new ChartView(f -> picked[0] = f);
        BufferedImage img = paint(view, 800, 760);
        assertTrue(distinctColours(img) > 20, "chart looks blank");

        // every letter must be reachable by some point of the view, and only by its own cell
        Set<Fidel> found = new HashSet<>();
        for (int y = 0; y < 760; y += 3) {
            for (int x = 0; x < 800; x += 3) {
                Fidel f = view.letterAt(x, y);
                if (f != null) {
                    found.add(f);
                }
            }
        }
        assertEquals(FidelChart.all().size(), found.size());
        assertNull(view.letterAt(0, 0));
    }

    @Test
    void fieldViewDrawsFallingAndFallenLetters() {
        GameEngine engine = new GameEngine(Difficulty.NORMAL.config(), LetterPool.FIRST_ORDER.letters(),
                new Random(4), new GameListener() { });
        engine.start();
        for (int i = 0; i < 400; i++) {
            engine.tick(0.1);
        }
        FieldView view = new FieldView();
        view.setEngine(engine);
        BufferedImage img = paint(view, 560, 720);
        assertNotNull(img);
        assertTrue(distinctColours(img) > 30, "field looks blank");
    }
}
