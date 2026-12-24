package hahuboard.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hahuboard.chart.Fidel;
import hahuboard.chart.FidelChart;
import hahuboard.chart.Romanization;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ChoiceGeneratorTest {

    @Test
    void alwaysContainsTheTargetAndOnlyDistinctSounds() {
        Random random = new Random(42);
        for (Fidel target : FidelChart.all()) {
            List<String> keys = ChoiceGenerator.choices(target, LetterPool.WHOLE_CHART.letters(), 4, random);
            assertEquals(4, keys.size());
            assertEquals(4, new HashSet<>(keys).size(), "duplicate sound in " + keys);
            assertTrue(keys.contains(target.soundKey()));
            Set<String> labels = new HashSet<>();
            keys.forEach(k -> labels.add(Romanization.labelOf(k)));
            assertEquals(4, labels.size(), "duplicate label in " + keys);
        }
    }

    @Test
    void fillsUpFromTheWholeChartWhenThePoolIsTiny() {
        Fidel a = FidelChart.at(0, 1, 0);
        Fidel b = FidelChart.at(0, 3, 0);
        List<String> keys = ChoiceGenerator.choices(a, List.of(a, b), 4, new Random(1));
        assertEquals(4, new HashSet<>(keys).size());
        assertTrue(keys.contains(a.soundKey()));
    }

    @Test
    void homophonesOfTheTargetAreNotOfferedAsWrongAnswers() {
        Fidel ha = FidelChart.byGlyph("\u1200");
        for (int seed = 0; seed < 50; seed++) {
            List<String> keys = ChoiceGenerator.choices(ha, LetterPool.LEFT_BLOCK.letters(), 4, new Random(seed));
            assertEquals(1, keys.stream().filter("he"::equals).count());
        }
    }

    @Test
    void sameSeedGivesTheSameChoices() {
        Fidel t = FidelChart.at(0, 4, 2);
        List<Fidel> pool = LetterPool.FIRST_FOUR_ORDERS.letters();
        assertEquals(ChoiceGenerator.choices(t, pool, 4, new Random(7)), ChoiceGenerator.choices(t, pool, 4, new Random(7)));
    }

    @Test
    void atLeastTwoChoicesAreRequired() {
        assertThrows(IllegalArgumentException.class,
                () -> ChoiceGenerator.choices(FidelChart.at(0, 0, 0), List.of(), 1, new Random()));
    }
}
