package hahuboard.game;

import hahuboard.chart.Fidel;
import hahuboard.chart.FidelChart;
import java.util.List;
import java.util.function.Predicate;

/** Which letters the game may drop; lets beginners start with the first order only. */
public enum LetterPool {

    FIRST_ORDER("First order only", f -> f.order() == 0),
    FIRST_FOUR_ORDERS("First four orders", f -> f.order() <= 3),
    LEFT_BLOCK("Left half of the chart", f -> f.block() == 0),
    WHOLE_CHART("Whole chart", f -> true);

    private final String title;
    private final List<Fidel> letters;

    LetterPool(String title, Predicate<Fidel> filter) {
        this.title = title;
        this.letters = FidelChart.all().stream().filter(filter).toList();
    }

    public List<Fidel> letters() {
        return letters;
    }

    @Override
    public String toString() {
        return title;
    }
}
