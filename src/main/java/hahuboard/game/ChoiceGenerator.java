package hahuboard.game;

import hahuboard.chart.Fidel;
import hahuboard.chart.FidelChart;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Builds the multiple-choice options for a letter: the right sound plus look-alike distractors. */
public final class ChoiceGenerator {

    private ChoiceGenerator() {
    }

    /**
     * Returns {@code count} distinct sound keys in random order, one of which is the target's.
     * Distractors come from letters of the same consonant family or vowel order first, because those
     * are the ones learners confuse, then from the rest of the pool, then from the whole chart.
     */
    public static List<String> choices(Fidel target, List<Fidel> pool, int count, Random random) {
        if (count < 2) {
            throw new IllegalArgumentException("need at least two choices");
        }
        Set<String> keys = new LinkedHashSet<>();
        keys.add(target.soundKey());

        List<Fidel> similar = new ArrayList<>();
        List<Fidel> others = new ArrayList<>();
        for (Fidel f : pool) {
            if (f.soundKey().equals(target.soundKey())) {
                continue;
            }
            boolean sameFamily = f.block() == target.block() && f.row() == target.row();
            if (sameFamily || f.order() == target.order()) {
                similar.add(f);
            } else {
                others.add(f);
            }
        }
        Collections.shuffle(similar, random);
        Collections.shuffle(others, random);

        int similarWanted = Math.max(1, (count - 1) / 2);
        for (Fidel f : similar) {
            if (keys.size() > similarWanted) {
                break;
            }
            keys.add(f.soundKey());
        }
        for (Fidel f : others) {
            if (keys.size() >= count) {
                break;
            }
            keys.add(f.soundKey());
        }
        for (Fidel f : similar) {
            if (keys.size() >= count) {
                break;
            }
            keys.add(f.soundKey());
        }
        List<Fidel> chart = new ArrayList<>(FidelChart.all());
        Collections.shuffle(chart, random);
        for (Fidel f : chart) {
            if (keys.size() >= count) {
                break;
            }
            keys.add(f.soundKey());
        }
        List<String> result = new ArrayList<>(keys);
        Collections.shuffle(result, random);
        return result;
    }
}
