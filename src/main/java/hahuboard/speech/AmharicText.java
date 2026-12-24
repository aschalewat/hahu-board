package hahuboard.speech;

import hahuboard.audio.Cue;
import hahuboard.chart.Fidel;
import hahuboard.chart.FidelChart;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Turns Amharic text into a sequence of recorded-syllable cues.
 *
 * <p>Only letters present in the chart (and therefore recorded) can be spoken. Other characters
 * are reported through {@link Plan#skipped()} so the UI can tell the user what was left out.</p>
 */
public final class AmharicText {

    private static final String WORD_MARKS = "\u1361\u1363\u1364\u1365,;:";
    private static final String SENTENCE_MARKS = "\u1362\u1367\u1368.!?\n\r";

    private AmharicText() {
    }

    /**
     * A reading plan.
     *
     * @param cues        what to play
     * @param sourceIndex for each cue, the index in the source text it came from
     * @param skipped     distinct characters that could not be spoken, in order of appearance
     */
    public record Plan(List<Cue> cues, List<Integer> sourceIndex, List<String> skipped) {

        public Plan {
            cues = List.copyOf(cues);
            sourceIndex = List.copyOf(sourceIndex);
            skipped = List.copyOf(skipped);
        }

        public boolean isEmpty() {
            return cues.isEmpty();
        }
    }

    public static Plan plan(String text, Pacing pacing) {
        List<Cue> cues = new ArrayList<>();
        List<Integer> index = new ArrayList<>();
        Set<String> skipped = new LinkedHashSet<>();
        if (text == null) {
            return new Plan(cues, index, new ArrayList<>(skipped));
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            Fidel letter = FidelChart.byGlyph(c);
            if (letter != null) {
                cues.add(new Cue(letter.soundKey(), pacing.syllableGap()));
                index.add(i);
            } else if (SENTENCE_MARKS.indexOf(c) >= 0) {
                addPause(cues, index, i, pacing.sentencePause());
            } else if (Character.isWhitespace(c) || WORD_MARKS.indexOf(c) >= 0) {
                addPause(cues, index, i, pacing.wordPause());
            } else {
                skipped.add(String.valueOf(c));
            }
        }
        return new Plan(cues, index, new ArrayList<>(skipped));
    }

    /** Extends the previous pause instead of stacking several (e.g. {@code "።\n"} or a double space). */
    private static void addPause(List<Cue> cues, List<Integer> index, int at, int millis) {
        if (cues.isEmpty()) {
            return;
        }
        int last = cues.size() - 1;
        Cue previous = cues.get(last);
        if (previous.soundKey() == null) {
            cues.set(last, Cue.pause(Math.max(previous.pauseMillis(), millis)));
        } else {
            cues.set(last, previous.withPause(0));
            cues.add(Cue.pause(millis));
            index.add(at);
        }
    }
}
