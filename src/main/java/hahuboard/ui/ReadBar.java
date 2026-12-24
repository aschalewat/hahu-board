package hahuboard.ui;

import hahuboard.speech.AmharicText;
import hahuboard.speech.Pacing;
import hahuboard.speech.SpeechEngine;
import hahuboard.speech.SyllableSpeechEngine;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingConstants;

/** Read / Stop buttons, engine choice and pace, plus a status line. Used by two screens. */
final class ReadBar extends JPanel {

    private final ReadAloudService service;
    private final Supplier<String> text;
    private final IntConsumer onProgress;
    private final Runnable onStopped;

    private final JButton read = new JButton("\u25B6  Read aloud");
    private final JButton stop = new JButton("\u25A0  Stop");
    private final JComboBox<SpeechEngine> engine = new JComboBox<>();
    private final JSlider pace = new JSlider(5, 30, 10);
    private final JLabel status = new JLabel(" ");
    private boolean refreshing;

    ReadBar(ReadAloudService service, Supplier<String> text, IntConsumer onProgress, Runnable onStopped) {
        super();
        this.service = service;
        this.text = text;
        this.onProgress = onProgress;
        this.onStopped = onStopped;
        setOpaque(false);

        read.putClientProperty("JButton.buttonType", "roundRect");
        read.putClientProperty("FlatLaf.style", "background: #FCC93B; foreground: #000000");
        read.addActionListener(this::startReading);
        stop.addActionListener(e -> stopReading());
        stop.setEnabled(false);

        engine.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value,
                    int index, boolean selected, boolean focus) {
                String name = value instanceof SpeechEngine e ? e.name() : String.valueOf(value);
                return super.getListCellRendererComponent(list, name, index, selected, focus);
            }
        });
        engine.addActionListener(e -> {
            if (!refreshing && engine.getSelectedItem() instanceof SpeechEngine chosen) {
                service.select(chosen);
                showEngineHint();
            }
        });

        pace.setToolTipText("Length of the pauses between syllables and words: left is slower, right is faster");
        pace.setInverted(true);
        pace.setValue((int) Math.round(service.slowness() * 10));
        pace.addChangeListener(e -> service.setSlowness(pace.getValue() / 10.0));

        status.setHorizontalAlignment(SwingConstants.LEFT);
        status.setForeground(Theme.TEXT_DIM);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttons.setOpaque(false);
        buttons.add(read);
        buttons.add(javax.swing.Box.createHorizontalStrut(8));
        buttons.add(stop);

        JPanel voice = labelled("Voice", engine);
        JPanel paceRow = labelled("Pace", pace);

        setLayout(new javax.swing.BoxLayout(this, javax.swing.BoxLayout.Y_AXIS));
        for (JPanel row : new JPanel[] {buttons, voice, paceRow}) {
            row.setAlignmentX(LEFT_ALIGNMENT);
            add(row);
            add(javax.swing.Box.createVerticalStrut(8));
        }
        status.setAlignmentX(LEFT_ALIGNMENT);
        add(status);

        service.addChangeListener(this::refreshEngines);
        refreshEngines();
    }

    private static JPanel labelled(String caption, java.awt.Component component) {
        JPanel row = new JPanel(new java.awt.BorderLayout(10, 0));
        row.setOpaque(false);
        JLabel label = new JLabel(caption);
        label.setForeground(Theme.TEXT_DIM);
        label.setPreferredSize(new java.awt.Dimension(44, 20));
        row.add(label, java.awt.BorderLayout.WEST);
        row.add(component, java.awt.BorderLayout.CENTER);
        row.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, row.getPreferredSize().height + 6));
        return row;
    }

    private void refreshEngines() {
        refreshing = true;
        engine.removeAllItems();
        service.engines().forEach(engine::addItem);
        engine.setSelectedItem(service.selected());
        refreshing = false;
        showEngineHint();
    }

    private void showEngineHint() {
        SpeechEngine e = service.selected();
        status.setForeground(Theme.TEXT_DIM);
        status.setText("<html>" + e.description() + "</html>");
    }

    private void startReading(ActionEvent event) {
        String content = text.get();
        SpeechEngine selected = service.selected();
        if (selected instanceof SyllableSpeechEngine) {
            AmharicText.Plan plan = AmharicText.plan(content, Pacing.DEFAULT);
            if (!plan.skipped().isEmpty()) {
                status.setForeground(Theme.YELLOW);
                status.setText("<html>Skipping characters that have no recording: "
                        + String.join(" ", plan.skipped()) + "</html>");
            }
        }
        read.setEnabled(false);
        stop.setEnabled(true);
        service.read(content, new SpeechEngine.Listener() {
            @Override
            public void onProgress(int sourceIndex) {
                onProgress.accept(sourceIndex);
            }

            @Override
            public void onFinished() {
                finished();
            }

            @Override
            public void onError(String message) {
                finished();
                status.setForeground(Theme.RED);
                status.setText("<html>" + escape(message) + "</html>");
            }
        });
    }

    private void stopReading() {
        service.stop();
        finished();
    }

    private void finished() {
        read.setEnabled(true);
        stop.setEnabled(false);
        onStopped.run();
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
