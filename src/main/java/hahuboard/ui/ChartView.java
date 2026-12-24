package hahuboard.ui;

import hahuboard.chart.Fidel;
import hahuboard.chart.FidelChart;
import hahuboard.chart.Romanization;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;
import javax.swing.JComponent;

/**
 * The syllable chart: two blocks of 17 consonant families by 7 vowel orders. Cells scale with the
 * window; hovering highlights, clicking selects. Columns are tinted by vowel order.
 */
final class ChartView extends JComponent {

    private static final String[] ORDER_HEADERS = {"e", "u", "i", "a", "ie", "\u0259", "o"};
    private static final int HEADER = 1; // header rows above the grid, in cell heights

    private final Consumer<Fidel> onPick;
    private Fidel hover;
    private Fidel active;
    private Fidel pressed;

    ChartView(Consumer<Fidel> onPick) {
        this.onPick = onPick;
        setOpaque(false);
        setPreferredSize(new Dimension(760, 760));
        setMinimumSize(new Dimension(520, 560));
        setToolTipText("");
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                setHover(letterAt(e.getX(), e.getY()));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                setHover(null);
            }

            @Override
            public void mousePressed(MouseEvent e) {
                pressed = letterAt(e.getX(), e.getY());
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                Fidel under = letterAt(e.getX(), e.getY());
                if (under != null && under == pressed) {
                    active = under;
                    onPick.accept(under);
                }
                pressed = null;
                repaint();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    void setActive(Fidel letter) {
        active = letter;
        repaint();
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        Fidel f = letterAt(e.getX(), e.getY());
        return f == null ? null : f.glyph() + "  \u2192  " + Romanization.label(f);
    }

    private void setHover(Fidel f) {
        if (f != hover) {
            hover = f;
            repaint();
        }
    }

    // ---- geometry --------------------------------------------------------------------------

    /** Cell size, chosen so that 2 blocks + gutter fit the width and 17 rows + header the height. */
    private double cell() {
        double byWidth = (getWidth() - 24.0) / (2 * FidelChart.ORDERS + 1.6 + 1.2);
        double byHeight = (getHeight() - 8.0) / (FidelChart.ROWS + HEADER + 0.2);
        return Math.max(20, Math.min(byWidth, byHeight));
    }

    private double blockX(int block, double cell) {
        double rowLabel = cell * 0.6;
        double blockWidth = FidelChart.ORDERS * cell;
        double total = 2 * (rowLabel + blockWidth) + cell * 0.6;
        double left = (getWidth() - total) / 2;
        return left + block * (rowLabel + blockWidth + cell * 0.6) + rowLabel;
    }

    private double gridTop(double cell) {
        double total = (FidelChart.ROWS + HEADER) * cell;
        return Math.max(4, (getHeight() - total) / 2) + HEADER * cell;
    }

    Fidel letterAt(int px, int py) {
        double cell = cell();
        double top = gridTop(cell);
        int row = (int) Math.floor((py - top) / cell);
        if (row < 0 || row >= FidelChart.ROWS) {
            return null;
        }
        for (int block = 0; block < FidelChart.BLOCKS; block++) {
            double x0 = blockX(block, cell);
            int order = (int) Math.floor((px - x0) / cell);
            if (px >= x0 && order >= 0 && order < FidelChart.ORDERS) {
                return FidelChart.at(block, row, order);
            }
        }
        return null;
    }

    // ---- painting --------------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        double cell = cell();
        double top = gridTop(cell);
        float glyphSize = (float) (cell * 0.58);
        g.setFont(Fonts.ethiopic(glyphSize));
        FontMetrics glyphMetrics = g.getFontMetrics();
        java.awt.Font small = Fonts.ui(java.awt.Font.PLAIN, (float) Math.max(9, cell * 0.28));

        for (int block = 0; block < FidelChart.BLOCKS; block++) {
            double x0 = blockX(block, cell);
            // column headers: the vowel of each order
            g.setFont(small.deriveFont(java.awt.Font.BOLD));
            for (int order = 0; order < FidelChart.ORDERS; order++) {
                g.setColor(Theme.orderColour(order));
                drawCentered(g, ORDER_HEADERS[order], x0 + order * cell, top - cell, cell, cell * 0.85);
            }
            for (int row = 0; row < FidelChart.ROWS; row++) {
                double y = top + row * cell;
                // row label: transliteration of the first-order letter
                g.setFont(small);
                g.setColor(Theme.TEXT_DIM);
                String label = Romanization.label(FidelChart.at(block, row, 0));
                drawCentered(g, label, x0 - cell * 0.6, y, cell * 0.6, cell);
                for (int order = 0; order < FidelChart.ORDERS; order++) {
                    Fidel f = FidelChart.at(block, row, order);
                    paintCell(g, f, x0 + order * cell, y, cell, glyphMetrics);
                }
            }
        }
        g.dispose();
    }

    private void paintCell(Graphics2D g, Fidel f, double x, double y, double cell, FontMetrics glyphMetrics) {
        double pad = Math.max(1.5, cell * 0.05);
        RoundRectangle2D box = new RoundRectangle2D.Double(x + pad, y + pad, cell - 2 * pad, cell - 2 * pad,
                cell * 0.22, cell * 0.22);
        Color tint = Theme.orderColour(f.order());
        boolean isActive = f == active;
        boolean isHover = f == hover;
        boolean isPressed = f == pressed;
        Color fill = Theme.SURFACE;
        if (isHover) {
            fill = mix(Theme.SURFACE_HIGH, tint, 0.28);
        }
        if (isPressed) {
            fill = mix(Theme.SURFACE_HIGH, tint, 0.5);
        }
        if (isActive) {
            fill = mix(Theme.SURFACE_HIGH, tint, 0.45);
        }
        g.setColor(fill);
        g.fill(box);
        g.setColor(isActive ? tint : isHover ? mix(Theme.OUTLINE, tint, 0.6) : Theme.OUTLINE);
        g.setStroke(new BasicStroke(isActive ? 2f : 1f));
        g.draw(box);
        g.setFont(Fonts.ethiopic((float) (cell * 0.58)));
        g.setColor(isActive || isHover ? Color.WHITE : Theme.TEXT);
        int w = glyphMetrics.stringWidth(f.glyph());
        double baseline = y + (cell - glyphMetrics.getHeight()) / 2.0 + glyphMetrics.getAscent();
        g.drawString(f.glyph(), (float) (x + (cell - w) / 2.0), (float) baseline);
    }

    private static void drawCentered(Graphics2D g, String s, double x, double y, double w, double h) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(s, (float) (x + (w - fm.stringWidth(s)) / 2.0),
                (float) (y + (h - fm.getHeight()) / 2.0 + fm.getAscent()));
    }

    static Color mix(Color a, Color b, double t) {
        return new Color(
                (int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }
}
