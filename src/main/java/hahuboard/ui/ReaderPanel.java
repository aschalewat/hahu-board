package hahuboard.ui;

import hahuboard.speech.SampleText;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultHighlighter;

/** Paste, type or open Amharic text and have it read aloud. */
final class ReaderPanel extends JPanel {

    private final JTextArea text = new JTextArea();

    ReaderPanel(ReadAloudService reading) {
        super(new BorderLayout(0, 12));
        setOpaque(false);
        setBorder(new EmptyBorder(0, 16, 16, 16));

        JLabel heading = new JLabel("Read Amharic text aloud");
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 20f));
        JLabel sub = new JLabel("<html>Paste or type Amharic, open a text file, or build text on the Board tab. "
                + "Only the letters of the chart have recordings; anything else is skipped and listed below the "
                + "buttons.</html>");
        sub.setForeground(Theme.TEXT_DIM);
        JPanel top = new JPanel(new BorderLayout(0, 4));
        top.setOpaque(false);
        top.add(heading, BorderLayout.NORTH);
        top.add(sub, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        text.setFont(Fonts.ethiopic(34f));
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setMargin(new java.awt.Insets(12, 14, 12, 14));
        text.setText(SampleText.AMHARIC);
        JScrollPane scroll = new JScrollPane(text);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.OUTLINE));
        add(scroll, BorderLayout.CENTER);

        JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        tools.setOpaque(false);
        JButton open = new JButton("Open text file\u2026");
        open.addActionListener(e -> openFile());
        JButton sample = new JButton("Sample");
        sample.addActionListener(e -> text.setText(SampleText.AMHARIC));
        JButton clear = new JButton("Clear");
        clear.addActionListener(e -> text.setText(""));
        tools.add(open);
        tools.add(sample);
        tools.add(clear);

        ReadBar bar = new ReadBar(reading, text::getText, this::highlight,
                () -> text.getHighlighter().removeAllHighlights());
        JPanel south = new JPanel(new BorderLayout(0, 10));
        south.setOpaque(false);
        south.add(tools, BorderLayout.NORTH);
        south.add(bar, BorderLayout.SOUTH);
        add(south, BorderLayout.SOUTH);
    }

    private void openFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Text files (UTF-8)", "txt", "text"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path path = chooser.getSelectedFile().toPath();
        try {
            text.setText(Files.readString(path, StandardCharsets.UTF_8));
            text.setCaretPosition(0);
        } catch (IOException | RuntimeException e) {
            JOptionPane.showMessageDialog(this, "Could not read the file as UTF-8 text:\n" + e.getMessage(),
                    "Open text file", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void highlight(int index) {
        text.getHighlighter().removeAllHighlights();
        try {
            text.getHighlighter().addHighlight(index, Math.min(index + 1, text.getText().length()),
                    new DefaultHighlighter.DefaultHighlightPainter(
                            new Color(Theme.YELLOW.getRed(), Theme.YELLOW.getGreen(), Theme.YELLOW.getBlue(), 110)));
            text.setCaretPosition(Math.min(index, text.getText().length()));
        } catch (BadLocationException | IllegalArgumentException e) {
            // The text changed while reading; the highlight is cosmetic.
        }
    }
}
