package hahuboard.speech;

import hahuboard.audio.AudioPlayer;

/**
 * Reads text by chaining the original HahuBoard's recorded syllables. Works offline on every
 * platform, but sounds like spelling the word out: there is no stress, intonation or
 * coarticulation, and only letters of the chart can be spoken.
 */
public final class SyllableSpeechEngine implements SpeechEngine {

    private final AudioPlayer player;

    public SyllableSpeechEngine(AudioPlayer player) {
        this.player = player;
    }

    @Override
    public String name() {
        return "Recorded syllables (built in)";
    }

    @Override
    public String description() {
        return "Plays the original recorded syllables one after another. Works offline everywhere; "
                + "sounds like careful spelling, without natural intonation.";
    }

    @Override
    public boolean isAvailable() {
        return player.isAvailable();
    }

    @Override
    public void speak(String text, Pacing pacing, Listener listener) {
        AmharicText.Plan plan = AmharicText.plan(text, pacing);
        if (plan.isEmpty()) {
            listener.onError("There are no Amharic letters to read.");
            return;
        }
        player.play(plan.cues(), cue -> listener.onProgress(plan.sourceIndex().get(cue)), () -> {
            if (player.isAvailable()) {
                listener.onFinished();
            } else {
                listener.onError("No sound output device could be opened.");
            }
        });
    }

    @Override
    public void stop() {
        player.stop();
    }
}
