package hahuboard.ui;

import hahuboard.audio.AudioPlayer;
import hahuboard.chart.Fidel;
import hahuboard.chart.Romanization;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.text.BadLocationException;

/**
 * The original HahuBoard: click a letter to hear it and add it to the text line; read the line
 * back aloud. The chart is on the left, the selected letter and the text line on the right.
 */
final class BoardPanel extends JPanel {

    private final AudioPlayer player;
    private final ChartView chart;
    private final JLabel bigGlyph = new JLabel("\u1200", SwingConstants.CENTER);
    private final JLabel bigLabel = new JLabel("Click a letter", SwingConstants.CENTER);
    private final JLabel bigHint = new JLabel(" ", SwingConstants.CENTER);
    private final JTextArea line = new JTextArea(4, 14);

    BoardPanel(AudioPlayer player, ReadAloudService reading) {
        super(new BorderLayout(16, 0));
        this.player = player;
        setOpaque(false);
        setBorder(new EmptyBorder(0, 8, 8, 8));

        chart = new ChartView(this::pick);
        add(chart, BorderLayout.CENTER);

        JPanel side = new JPanel();
        side.setOpaque(false);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setPreferredSize(new Dimension(340, 100));

        side.add(previewCard());
        side.add(Box.createVerticalStrut(14));
        side.add(composer(reading));
        add(side, BorderLayout.EAST);
    }

    private JPanel previewCard() {
        JPanel card = card();
        card.setLayout(new BorderLayout(0, 4));
        bigGlyph.setFont(Fonts.ethiopic(120f));
        bigGlyph.setForeground(Theme.YELLOW);
        bigLabel.setFont(bigLabel.getFont().deriveFont(Font.BOLD, 20f));
        bigHint.setForeground(Theme.TEXT_DIM);
        card.add(bigGlyph, BorderLayout.CENTER);
        JPanel labels = new JPanel(new GridLayout(2, 1));
        labels.setOpaque(false);
        labels.add(bigLabel);
        labels.add(bigHint);
        card.add(labels, BorderLayout.SOUTH);
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 240));
        return card;
    }

    private JPanel composer(ReadAloudService reading) {
        JPanel card = card();
        card.setLayout(new BorderLayout(0, 10));
        JLabel title = new JLabel("Your text");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        card.add(title, BorderLayout.NORTH);

        line.setFont(Fonts.ethiopic(30f));
        line.setLineWrap(true);
        line.setWrapStyleWord(true);
        line.getAccessibleContext().setAccessibleName("Text line");
        line.putClientProperty("JTextField.placeholderText", "Click letters, or type Amharic here");
        JScrollPane scroll = new JScrollPane(line);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.OUTLINE));
        card.add(scroll, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.setOpaque(false);
        JButton space = new JButton("Space");
        space.addActionListener(e -> line.append(" "));
        JButton back = new JButton("\u232B");
        back.setToolTipText("Delete the last letter");
        back.addActionListener(e -> backspace());
        JButton clear = new JButton("Clear");
        clear.addActionListener(e -> line.setText(""));
        buttons.add(space);
        buttons.add(back);
        buttons.add(clear);

        ReadBar bar = new ReadBar(reading, line::getText, this::highlight, () -> line.getHighlighter().removeAllHighlights());

        JPanel south = new JPanel(new BorderLayout(0, 10));
        south.setOpaque(false);
        south.add(buttons, BorderLayout.NORTH);
        south.add(bar, BorderLayout.SOUTH);
        card.add(south, BorderLayout.SOUTH);
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        return card;
    }

    private void pick(Fidel letter) {
        player.playKey(letter.soundKey());
        line.append(letter.glyph());
        bigGlyph.setText(letter.glyph());
        bigLabel.setText(Romanization.label(letter));
        bigHint.setText("sounds like \u201C" + Romanization.label(letter) + "\u201D");
    }

    private void backspace() {
        String text = line.getText();
        if (!text.isEmpty()) {
            line.setText(text.substring(0, text.length() - 1));
        }
    }

    private void highlight(int index) {
        line.getHighlighter().removeAllHighlights();
        try {
            line.getHighlighter().addHighlight(index, Math.min(index + 1, line.getText().length()),
                    new javax.swing.text.DefaultHighlighter.DefaultHighlightPainter(
                            new Color(Theme.YELLOW.getRed(), Theme.YELLOW.getGreen(), Theme.YELLOW.getBlue(), 110)));
        } catch (BadLocationException e) {
            // The text changed while reading; the highlight is cosmetic.
        }
    }

    static JPanel card() {
        JPanel p = new JPanel();
        p.setBackground(Theme.SURFACE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.OUTLINE, 1, true), new EmptyBorder(14, 14, 14, 14)));
        return p;
    }
}
