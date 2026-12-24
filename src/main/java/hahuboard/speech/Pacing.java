package hahuboard.speech;

/**
 * Silence inserted while reading, in milliseconds.
 *
 * @param syllableGap  between two syllables of the same word
 * @param wordPause    at a space, {@code ፡} or a comma-like mark
 * @param sentencePause at {@code ።} and other sentence endings
 */
public record Pacing(int syllableGap, int wordPause, int sentencePause) {

    public static final Pacing DEFAULT = new Pacing(40, 280, 650);

    public Pacing {
        if (syllableGap < 0 || wordPause < 0 || sentencePause < 0) {
            throw new IllegalArgumentException("pauses must not be negative");
        }
    }

    /** Scales all pauses; {@code 1.0} is the default pace, larger is slower. */
    public static Pacing scaled(double factor) {
        if (factor < 0 || Double.isNaN(factor)) {
            throw new IllegalArgumentException("factor must be >= 0");
        }
        return new Pacing((int) Math.round(DEFAULT.syllableGap * factor),
                (int) Math.round(DEFAULT.wordPause * factor),
                (int) Math.round(DEFAULT.sentencePause * factor));
    }
}
