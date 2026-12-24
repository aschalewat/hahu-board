package hahuboard.ui;

import hahuboard.chart.Fidel;
import hahuboard.game.GameEngine;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.swing.JComponent;

/** Draws the falling letters, the pile, the game-over line and a few short-lived effects. */
final class FieldView extends JComponent {

    /** A floating text such as "+12" that rises and fades. */
    private static final class Effect {
        final String text;
        final double x;
        double y;
        final Color colour;
        double age;

        Effect(String text, double x, double y, Color colour) {
            this.text = text;
            this.x = x;
            this.y = y;
            this.colour = colour;
        }
    }

    private static final double EFFECT_SECONDS = 0.9;

    private GameEngine engine;
    private final List<Effect> effects = new ArrayList<>();
    private double clock;
    private String overlayTitle = "";
    private String overlayLine = "";

    FieldView() {
        setOpaque(false);
        setPreferredSize(new Dimension(560, 720));
        setMinimumSize(new Dimension(360, 480));
    }

    void setEngine(GameEngine engine) {
        this.engine = engine;
        effects.clear();
        repaint();
    }

    /** Text drawn over the field (start screen, pause, game over). Empty title hides the overlay. */
    void setOverlay(String title, String line) {
        this.overlayTitle = title;
        this.overlayLine = line;
        repaint();
    }

    void advance(double seconds) {
        clock += seconds;
        for (Iterator<Effect> it = effects.iterator(); it.hasNext();) {
            Effect e = it.next();
            e.age += seconds;
            e.y -= seconds * 40;
            if (e.age > EFFECT_SECONDS) {
                it.remove();
            }
        }
        repaint();
    }

    /** Adds a "+points" effect where a letter was cleared. */
    void popup(String text, int column, double row, Color colour) {
        Geometry g = geometry();
        if (g != null) {
            effects.add(new Effect(text, g.x0 + (column + 0.5) * g.cell, g.y0 + (row + 0.5) * g.cell, colour));
        }
    }

    private record Geometry(double x0, double y0, double cell, int cols, int rows) {
    }

    private Geometry geometry() {
        if (engine == null) {
            return null;
        }
        int cols = engine.config().columns();
        int rows = engine.config().rows();
        double cell = Math.min((getWidth() - 20.0) / cols, (getHeight() - 20.0) / rows);
        if (cell <= 0) {
            return null;
        }
        double x0 = (getWidth() - cell * cols) / 2;
        double y0 = (getHeight() - cell * rows) / 2;
        return new Geometry(x0, y0, cell, cols, rows);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Geometry geo = geometry();
        if (geo == null) {
            g.dispose();
            return;
        }
        paintField(g, geo);
        paintPile(g, geo);
        paintFalling(g, geo);
        paintEffects(g);
        paintOverlay(g, geo);
        g.dispose();
    }

    private void paintField(Graphics2D g, Geometry geo) {
        Rectangle2D field = new Rectangle2D.Double(geo.x0, geo.y0, geo.cell * geo.cols, geo.cell * geo.rows);
        g.setPaint(new GradientPaint(0, (float) geo.y0, new Color(0x1E2533), 0, (float) (geo.y0 + field.getHeight()),
                new Color(0x141922)));
        g.fill(new RoundRectangle2D.Double(field.getX(), field.getY(), field.getWidth(), field.getHeight(), 20, 20));
        g.setColor(new Color(255, 255, 255, 10));
        for (int c = 1; c < geo.cols; c++) {
            g.draw(new java.awt.geom.Line2D.Double(geo.x0 + c * geo.cell, geo.y0 + 8, geo.x0 + c * geo.cell,
                    geo.y0 + field.getHeight() - 8));
        }
        // danger zone: the pile may not grow into this band
        double lineY = geo.y0 + (geo.rows - engine.config().pileLimit()) * geo.cell;
        g.setColor(new Color(Theme.RED.getRed(), Theme.RED.getGreen(), Theme.RED.getBlue(), 28));
        g.fill(new Rectangle2D.Double(geo.x0, lineY, field.getWidth(), geo.y0 + field.getHeight() - lineY));
        g.setColor(Theme.RED);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[] {8f, 6f}, 0));
        g.draw(new java.awt.geom.Line2D.Double(geo.x0 + 6, lineY, geo.x0 + field.getWidth() - 6, lineY));
        g.setStroke(new BasicStroke(1f));
        g.setFont(Fonts.ui(Font.BOLD, 11f));
        g.drawString("GAME OVER LINE", (float) (geo.x0 + 12), (float) (lineY - 5));
    }

    private void paintPile(Graphics2D g, Geometry geo) {
        int limit = engine.config().pileLimit();
        for (int c = 0; c < geo.cols; c++) {
            List<Fidel> column = engine.pileColumn(c);
            for (int i = 0; i < column.size(); i++) {
                double row = geo.rows - 1 - i;
                boolean critical = column.size() >= limit - 1;
                paintTile(g, geo, column.get(i), c, row, false, true, critical);
            }
        }
    }

    private void paintFalling(Graphics2D g, Geometry geo) {
        GameEngine.Letter target = engine.target();
        for (GameEngine.Letter l : engine.falling()) {
            paintTile(g, geo, l.fidel(), l.column(), l.y(), l == target, false, false);
        }
    }

    private void paintTile(Graphics2D g, Geometry geo, Fidel f, int column, double row, boolean isTarget,
                           boolean fallen, boolean critical) {
        double pad = geo.cell * 0.06;
        double x = geo.x0 + column * geo.cell + pad;
        double y = geo.y0 + row * geo.cell + pad;
        double size = geo.cell - 2 * pad;
        Color tint = Theme.orderColour(f.order());
        RoundRectangle2D tile = new RoundRectangle2D.Double(x, y, size, size, size * 0.26, size * 0.26);
        if (isTarget) {
            g.setColor(new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), 60));
            g.fill(new RoundRectangle2D.Double(x - 5, y - 5, size + 10, size + 10, size * 0.34, size * 0.34));
        }
        Color top = fallen ? ChartView.mix(Theme.SURFACE_HIGH, tint, 0.18) : ChartView.mix(Theme.SURFACE_HIGH, tint, 0.55);
        Color bottom = fallen ? ChartView.mix(Theme.SURFACE, tint, 0.10) : ChartView.mix(Theme.SURFACE, tint, 0.30);
        g.setPaint(new GradientPaint(0, (float) y, top, 0, (float) (y + size), bottom));
        g.fill(tile);
        g.setStroke(new BasicStroke(isTarget ? 2.5f : 1.2f));
        g.setColor(critical ? Theme.RED : isTarget ? Color.WHITE : ChartView.mix(Theme.OUTLINE, tint, fallen ? 0.2 : 0.7));
        g.draw(tile);
        g.setFont(Fonts.ethiopic((float) (size * 0.62)));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(fallen ? new Color(255, 255, 255, 170) : Color.WHITE);
        g.drawString(f.glyph(), (float) (x + (size - fm.stringWidth(f.glyph())) / 2.0),
                (float) (y + (size - fm.getHeight()) / 2.0 + fm.getAscent()));
    }

    private void paintEffects(Graphics2D g) {
        g.setFont(Fonts.ui(Font.BOLD, 20f));
        FontMetrics fm = g.getFontMetrics();
        for (Effect e : effects) {
            float alpha = (float) Math.max(0, 1 - e.age / EFFECT_SECONDS);
            g.setColor(new Color(e.colour.getRed(), e.colour.getGreen(), e.colour.getBlue(), (int) (alpha * 255)));
            g.drawString(e.text, (float) (e.x - fm.stringWidth(e.text) / 2.0), (float) e.y);
        }
    }

    private void paintOverlay(Graphics2D g, Geometry geo) {
        if (overlayTitle.isEmpty()) {
            return;
        }
        double w = geo.cell * geo.cols;
        double h = geo.cell * geo.rows;
        g.setColor(new Color(10, 12, 18, 205));
        g.fill(new RoundRectangle2D.Double(geo.x0, geo.y0, w, h, 20, 20));
        g.setColor(Theme.YELLOW);
        g.setFont(Fonts.ui(Font.BOLD, 34f));
        drawCentered(g, overlayTitle, geo.x0 + w / 2, geo.y0 + h * 0.36);
        g.setColor(Theme.TEXT);
        g.setFont(Fonts.ui(Font.PLAIN, 15f));
        String[] lines = overlayLine.split("\n");
        double y = geo.y0 + h * 0.36 + 34;
        for (String line : lines) {
            drawCentered(g, line, geo.x0 + w / 2, y);
            y += 24;
        }
    }

    private static void drawCentered(Graphics2D g, String s, double cx, double baseline) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(s, (float) (cx - fm.stringWidth(s) / 2.0), (float) baseline);
    }
}
