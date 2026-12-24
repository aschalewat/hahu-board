package hahuboard.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hahuboard.chart.Fidel;
import hahuboard.chart.FidelChart;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.sound.sampled.AudioInputStream;
import org.junit.jupiter.api.Test;

class SoundBankTest {

    private final SoundBank bank = new SoundBank();

    @Test
    void everyLetterOfTheChartHasARecording() {
        Set<String> missing = new HashSet<>();
        for (Fidel f : FidelChart.all()) {
            if (!bank.exists(f.soundKey())) {
                missing.add(f.soundKey());
            }
        }
        assertTrue(missing.isEmpty(), "missing recordings: " + missing);
    }

    @Test
    void recordingsAreReadablePcm() throws Exception {
        try (AudioInputStream in = bank.open("he")) {
            assertEquals(44100f, in.getFormat().getSampleRate());
            assertTrue(in.getFrameLength() > 1000);
        }
    }

    @Test
    void everyRecordingDecodes() throws Exception {
        for (Fidel f : FidelChart.all()) {
            try (AudioInputStream in = bank.open(f.soundKey())) {
                assertTrue(in.getFrameLength() > 0, f.soundKey());
            }
        }
    }

    @Test
    void missingRecordingIsAnIoError() {
        assertFalse(bank.exists("qqqq"));
        assertThrows(IOException.class, () -> bank.open("qqqq"));
    }

    @Test
    void keysCannotEscapeTheAudioFolder() {
        assertThrows(IllegalArgumentException.class, () -> bank.exists("../fonts/x"));
        assertThrows(IllegalArgumentException.class, () -> bank.exists(""));
    }

    @Test
    void playbackCompletesEvenWithoutSoundDevice() throws Exception {
        // On a CI machine there may be no mixer at all; the player must still finish and not throw.
        try (AudioPlayer player = new AudioPlayer(bank)) {
            CountDownLatch done = new CountDownLatch(1);
            player.play(java.util.List.of(Cue.syllable("he"), Cue.pause(10), Cue.syllable("lu")), null, done::countDown);
            assertTrue(done.await(15, TimeUnit.SECONDS));
        }
    }

    @Test
    void stoppingCancelsTheRunningPlayback() throws Exception {
        try (AudioPlayer player = new AudioPlayer(bank)) {
            CountDownLatch finished = new CountDownLatch(1);
            player.play(java.util.List.of(Cue.pause(5000)), null, finished::countDown);
            player.stop();
            assertFalse(finished.await(300, TimeUnit.MILLISECONDS), "onFinished must not run after stop()");
        }
    }

    @Test
    void negativePausesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> Cue.pause(-1));
    }
}
