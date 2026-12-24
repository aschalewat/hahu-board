package hahuboard.audio;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.IntConsumer;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

/**
 * Plays sequences of recorded syllables on a background thread. Starting a new playback or
 * calling {@link #stop()} cancels the previous one. Never blocks the caller (the Swing thread).
 */
public final class AudioPlayer implements AutoCloseable {

    private final SoundBank bank;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "hahu-audio");
        t.setDaemon(true);
        return t;
    });
    private final AtomicLong generation = new AtomicLong();
    private volatile Clip current;
    private volatile boolean deviceFailed;

    public AudioPlayer(SoundBank bank) {
        this.bank = bank;
    }

    /** False once the sound device has failed to open, e.g. on a machine without audio output. */
    public boolean isAvailable() {
        return !deviceFailed;
    }

    /** Plays a single syllable. */
    public void playKey(String soundKey) {
        play(List.of(Cue.syllable(soundKey)), null, null);
    }

    /**
     * Plays the cues in order.
     *
     * @param onCue      called on the audio thread before each cue starts, with the cue index; may be null
     * @param onFinished called on the audio thread when playback ends normally, not when cancelled; may be null
     */
    public void play(List<Cue> cues, IntConsumer onCue, Runnable onFinished) {
        long mine = generation.incrementAndGet();
        stopCurrentClip();
        List<Cue> copy = List.copyOf(cues);
        worker.execute(() -> run(copy, mine, onCue, onFinished));
    }

    /** Cancels any running playback. */
    public void stop() {
        generation.incrementAndGet();
        stopCurrentClip();
    }

    private void run(List<Cue> cues, long mine, IntConsumer onCue, Runnable onFinished) {
        for (int i = 0; i < cues.size(); i++) {
            if (generation.get() != mine) {
                return;
            }
            Cue cue = cues.get(i);
            if (onCue != null) {
                onCue.accept(i);
            }
            if (cue.soundKey() != null) {
                playBlocking(cue.soundKey(), mine);
            }
            if (cue.pauseMillis() > 0 && generation.get() == mine) {
                try {
                    TimeUnit.MILLISECONDS.sleep(cue.pauseMillis());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
        if (generation.get() == mine && onFinished != null) {
            onFinished.run();
        }
    }

    private void playBlocking(String soundKey, long mine) {
        try (AudioInputStream in = bank.open(soundKey); Clip clip = AudioSystem.getClip()) {
            CountDownLatch finished = new CountDownLatch(1);
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    finished.countDown();
                }
            });
            clip.open(in);
            current = clip;
            if (generation.get() != mine) {
                return;
            }
            clip.start();
            long millis = clip.getMicrosecondLength() / 1000 + 750;
            finished.await(millis, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException | UnsupportedAudioFileException e) {
            // An unreadable or missing recording: skip this syllable, keep the sequence going.
            System.getLogger(AudioPlayer.class.getName()).log(System.Logger.Level.WARNING,
                    "Cannot play syllable '" + soundKey + "'", e);
        } catch (LineUnavailableException | IllegalArgumentException | SecurityException e) {
            // No usable sound device. Playback is best-effort; isAvailable() lets the UI say so.
            deviceFailed = true;
        } finally {
            current = null;
        }
    }

    private void stopCurrentClip() {
        Clip clip = current;
        if (clip != null) {
            clip.stop();
        }
    }

    @Override
    public void close() {
        stop();
        worker.shutdownNow();
    }
}
