package hahuboard.ui;

import hahuboard.audio.AudioPlayer;
import hahuboard.speech.Pacing;
import hahuboard.speech.SpeechEngine;
import hahuboard.speech.SyllableSpeechEngine;
import hahuboard.speech.SystemSpeechEngine;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/**
 * UI-side state of the read-aloud feature, shared by every screen that can read: the available
 * engines, which one is selected and how fast to read. Listener callbacks run on the Swing thread.
 */
public final class ReadAloudService {

    private final List<SpeechEngine> engines = new ArrayList<>();
    private final List<Runnable> changeListeners = new CopyOnWriteArrayList<>();
    private SpeechEngine selected;
    private double slowness = 1.0;

    public ReadAloudService(AudioPlayer player) {
        SpeechEngine builtIn = new SyllableSpeechEngine(player);
        engines.add(builtIn);
        selected = builtIn;
    }

    /** Looks for an operating-system Amharic voice in the background and adds it when found. */
    public void detectSystemVoice() {
        new SwingWorker<SystemSpeechEngine, Void>() {
            @Override
            protected SystemSpeechEngine doInBackground() {
                return SystemSpeechEngine.detect();
            }

            @Override
            protected void done() {
                try {
                    SystemSpeechEngine found = get();
                    if (found != null) {
                        engines.add(found);
                        fireChanged();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException e) {
                    // Detection is optional; the built-in engine stays available.
                }
            }
        }.execute();
    }

    public List<SpeechEngine> engines() {
        return List.copyOf(engines);
    }

    public SpeechEngine selected() {
        return selected;
    }

    public void select(SpeechEngine engine) {
        if (engine != selected && engines.contains(engine)) {
            selected.stop();
            selected = engine;
            fireChanged();
        }
    }

    public double slowness() {
        return slowness;
    }

    public void setSlowness(double factor) {
        this.slowness = factor;
    }

    public void addChangeListener(Runnable r) {
        changeListeners.add(r);
    }

    private void fireChanged() {
        changeListeners.forEach(Runnable::run);
    }

    /** Reads the text; the listener's callbacks are delivered on the Swing thread. */
    public void read(String text, SpeechEngine.Listener listener) {
        SpeechEngine.Listener onSwing = new SpeechEngine.Listener() {
            @Override
            public void onProgress(int sourceIndex) {
                SwingUtilities.invokeLater(() -> listener.onProgress(sourceIndex));
            }

            @Override
            public void onFinished() {
                SwingUtilities.invokeLater(listener::onFinished);
            }

            @Override
            public void onError(String message) {
                SwingUtilities.invokeLater(() -> listener.onError(message));
            }
        };
        selected.speak(text, Pacing.scaled(slowness), onSwing);
    }

    public void stop() {
        selected.stop();
    }
}
