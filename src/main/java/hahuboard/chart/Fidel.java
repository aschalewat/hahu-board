package hahuboard.chart;

import java.util.Objects;

/**
 * One letter of the Ethiopic syllabary.
 *
 * @param glyph    the character itself
 * @param soundKey name of the recorded syllable, lower case; letters that sound alike share it
 * @param block    0 for the left block of the chart, 1 for the right block
 * @param row      consonant family, 0 to 16
 * @param order    vowel order, 0 to 6 (first to seventh)
 * @param kind     how the transliteration of this letter is built
 */
public record Fidel(String glyph, String soundKey, int block, int row, int order, Kind kind) {

    /** How a letter relates to its sound key. */
    public enum Kind {
        /** Consonant plus the vowel of its order, e.g. {@code he hu hi ha hea h ho}. */
        REGULAR,
        /** The vowel carriers አ and ዐ: the key is the bare vowel. */
        VOWEL,
        /** The seven labialised letters whose key is the consonant plus {@code ua}. */
        LABIALISED
    }

    public Fidel {
        Objects.requireNonNull(glyph);
        Objects.requireNonNull(soundKey);
        Objects.requireNonNull(kind);
    }

    /** True when both letters are pronounced the same, e.g. ሀ and ሐ. */
    public boolean soundsLike(Fidel other) {
        return soundKey.equals(other.soundKey);
    }
}
