package hahuboard.chart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RomanizationTest {

    private static Fidel f(String glyph) {
        return FidelChart.byGlyph(glyph);
    }

    @Test
    void everySoundKeyHasItsOwnLabel() {
        Set<String> labels = new HashSet<>();
        Set<String> keys = new HashSet<>();
        for (Fidel letter : FidelChart.all()) {
            if (keys.add(letter.soundKey())) {
                assertTrue(labels.add(Romanization.label(letter)),
                        "two sound keys share the label " + Romanization.label(letter));
            }
        }
    }

    @Test
    void everyLetterAcceptsItsOwnLabelAndRawKey() {
        for (Fidel letter : FidelChart.all()) {
            assertTrue(Romanization.matches(letter, Romanization.label(letter)), letter.glyph());
            assertTrue(Romanization.matches(letter, letter.soundKey()), letter.glyph());
        }
    }

    @Test
    void friendlyLabels() {
        assertEquals("she", Romanization.label(f("\u1238"))); // ሸ
        assertEquals("nye", Romanization.label(f("\u1298"))); // ኘ
        assertEquals("ch'e", Romanization.label(f("\u1328")));  // ጨ
        assertEquals("t'e", Romanization.label(f("\u1320")));   // ጠ
        assertEquals("p'e", Romanization.label(f("\u1330")));   // ጰ
        assertEquals("shwa", Romanization.label(f("\u123F")));  // ሿ
        assertEquals("a", Romanization.label(f("\u12A0")));     // አ
        assertEquals("aa", Romanization.label(f("\u12A3")));    // ኣ
        assertEquals("hie", Romanization.label(f("\u1204")));   // ሄ
        assertEquals("h\u0259", Romanization.label(f("\u1205"))); // ህ
    }

    @Test
    void typedAnswersAreNormalised() {
        Fidel sha = f("\u1238"); // ሸ
        assertTrue(Romanization.matches(sha, "she"));
        assertTrue(Romanization.matches(sha, "  SHE "));
        assertTrue(Romanization.matches(sha, "xe"));
        assertFalse(Romanization.matches(sha, "se"));
    }

    @Test
    void sixthOrderAcceptsTheBareConsonant() {
        Fidel h6 = f("\u1205"); // ህ
        assertTrue(Romanization.matches(h6, "h"));
        assertTrue(Romanization.matches(h6, "h\u0259"));
        assertFalse(Romanization.matches(h6, "he"));
    }

    @Test
    void fifthOrderAcceptsSeveralSpellings() {
        Fidel he5 = f("\u1204"); // ሄ
        for (String spelling : new String[] {"hie", "hee", "hea"}) {
            assertTrue(Romanization.matches(he5, spelling), spelling);
        }
    }

    @Test
    void apostrophesAreIgnoredSoEjectivesAreForgiving() {
        Set<String> keys = Romanization.resolve("che");
        assertTrue(keys.contains("che"));  // ቸ
        assertTrue(keys.contains("ce"));   // ጨ
        assertTrue(Romanization.matches(f("\u1328"), "ch'e"));
        assertTrue(Romanization.matches(f("\u1328"), "ch\u2019e"));
    }

    @Test
    void homophonesAcceptTheSameAnswer() {
        for (String glyph : new String[] {"\u1200", "\u1210", "\u1280"}) { // ሀ ሐ ኀ
            assertTrue(Romanization.matches(f(glyph), "he"), glyph);
        }
    }

    @Test
    void unknownOrEmptyAnswersMatchNothing() {
        assertTrue(Romanization.resolve("zzz").isEmpty());
        assertTrue(Romanization.resolve("").isEmpty());
        assertTrue(Romanization.resolve(null).isEmpty());
        assertTrue(Romanization.resolve("'").isEmpty());
    }

    @Test
    void unknownKeyHasNoLabel() {
        assertThrows(IllegalArgumentException.class, () -> Romanization.labelOf("nope"));
    }
}
