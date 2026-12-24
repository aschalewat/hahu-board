package hahuboard.speech;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hahuboard.audio.Cue;
import java.util.List;
import org.junit.jupiter.api.Test;

class AmharicTextTest {

    private static final Pacing PACING = new Pacing(10, 200, 500);

    @Test
    void lettersBecomeSyllableCuesInOrder() {
        AmharicText.Plan plan = AmharicText.plan("\u1230\u120B\u121D", PACING); // ሰላም
        assertEquals(List.of("se", "la", "m"), plan.cues().stream().map(Cue::soundKey).toList());
        assertEquals(List.of(0, 1, 2), plan.sourceIndex());
        assertTrue(plan.skipped().isEmpty());
    }

    @Test
    void spacesAndSentenceMarksBecomePausesAndDoNotStack() {
        AmharicText.Plan plan = AmharicText.plan("\u1230 \u120B\u1362\n\u121D", PACING); // ሰ ላ።\nም
        List<Cue> cues = plan.cues();
        assertEquals(5, cues.size());
        assertEquals("se", cues.get(0).soundKey());
        assertNull(cues.get(1).soundKey());
        assertEquals(200, cues.get(1).pauseMillis());
        assertEquals("la", cues.get(2).soundKey());
        assertNull(cues.get(3).soundKey());
        assertEquals(500, cues.get(3).pauseMillis(), "the longer of the sentence mark and newline wins");
        assertEquals("m", cues.get(4).soundKey());
    }

    @Test
    void leadingPausesAreDropped() {
        AmharicText.Plan plan = AmharicText.plan("  \u1230", PACING);
        assertEquals(1, plan.cues().size());
    }

    @Test
    void charactersWithoutRecordingAreReportedOnce() {
        AmharicText.Plan plan = AmharicText.plan("\u1230 abc a \u1380", PACING);
        assertEquals(List.of("a", "b", "c", "\u1380"), plan.skipped());
    }

    @Test
    void nullAndEmptyTextGiveAnEmptyPlan() {
        assertTrue(AmharicText.plan(null, PACING).isEmpty());
        assertTrue(AmharicText.plan("", PACING).isEmpty());
        assertTrue(AmharicText.plan("   \n", PACING).isEmpty());
    }

    @Test
    void theBuiltInSampleIsFullySpeakable() {
        AmharicText.Plan plan = AmharicText.plan(SampleText.AMHARIC, Pacing.DEFAULT);
        assertTrue(plan.skipped().isEmpty(), "sample contains unspeakable characters: " + plan.skipped());
        assertTrue(plan.cues().size() > 10);
    }

    @Test
    void pacingScalesAndValidates() {
        assertEquals(Pacing.DEFAULT.wordPause() * 2, Pacing.scaled(2.0).wordPause());
        assertThrows(IllegalArgumentException.class, () -> new Pacing(-1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> Pacing.scaled(Double.NaN));
    }
}
