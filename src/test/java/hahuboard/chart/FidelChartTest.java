package hahuboard.chart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FidelChartTest {

    @Test
    void hasTwoBlocksOfSeventeenFamiliesBySevenOrders() {
        assertEquals(2 * 17 * 7, FidelChart.all().size());
    }

    @Test
    void everyGlyphIsUniqueAndEthiopic() {
        Set<String> seen = new HashSet<>();
        for (Fidel f : FidelChart.all()) {
            assertEquals(1, f.glyph().length());
            char c = f.glyph().charAt(0);
            assertTrue(c >= '\u1200' && c <= '\u137F', "outside the Ethiopic block: " + f);
            assertTrue(seen.add(f.glyph()), "duplicate glyph " + f.glyph());
        }
    }

    @Test
    void positionsMatchTheOriginalChart() {
        assertEquals("\u1200", FidelChart.at(0, 0, 0).glyph());   // ሀ
        assertEquals("he", FidelChart.at(0, 0, 0).soundKey());
        assertEquals("\u1278", FidelChart.byGlyph('\u1278').glyph()); // ቸ
        assertEquals("che", FidelChart.byGlyph("\u1278").soundKey());
        assertEquals("\u12C8", FidelChart.at(1, 0, 0).glyph());   // ወ
        assertEquals("\u12AE", FidelChart.at(0, 16, 6).glyph());  // ኮ is the seventh order of the ከ family
    }

    @Test
    void hSoundedLettersShareARecording() {
        Fidel ha = FidelChart.byGlyph("\u1200"); // ሀ
        Fidel hha = FidelChart.byGlyph("\u1210"); // ሐ
        Fidel hhha = FidelChart.byGlyph("\u1280"); // ኀ
        assertTrue(ha.soundsLike(hha));
        assertTrue(ha.soundsLike(hhha));
    }

    @Test
    void kindsAreAssignedToTheSpecialRows() {
        assertEquals(Fidel.Kind.VOWEL, FidelChart.byGlyph("\u12A0").kind());      // አ
        assertEquals(Fidel.Kind.VOWEL, FidelChart.byGlyph("\u12D0").kind());      // ዐ
        assertEquals(Fidel.Kind.LABIALISED, FidelChart.byGlyph("\u120F").kind()); // ሏ
        assertEquals(Fidel.Kind.REGULAR, FidelChart.byGlyph("\u1208").kind());    // ለ
    }

    @Test
    void lookupOfUnknownGlyphIsNull() {
        assertNull(FidelChart.byGlyph("a"));
        assertNull(FidelChart.byGlyph('\u1380'));
        assertNotNull(FidelChart.byGlyph('\u1200'));
        assertSame(FidelChart.at(0, 0, 0), FidelChart.byGlyph('\u1200'));
    }
}
