package hahuboard.audio;

/**
 * One step of a playback: a recorded syllable, or a silence.
 *
 * @param soundKey     recording to play, or {@code null} for a pure pause
 * @param pauseMillis  silence played after the syllable (or the whole pause), never negative
 */
public record Cue(String soundKey, int pauseMillis) {

    public Cue {
        if (pauseMillis < 0) {
            throw new IllegalArgumentException("pauseMillis must not be negative");
        }
    }

    public static Cue syllable(String soundKey) {
        return new Cue(soundKey, 0);
    }

    public static Cue pause(int millis) {
        return new Cue(null, millis);
    }

    public Cue withPause(int millis) {
        return new Cue(soundKey, millis);
    }
}
