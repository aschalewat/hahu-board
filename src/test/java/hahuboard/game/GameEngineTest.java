package hahuboard.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hahuboard.chart.Fidel;
import hahuboard.chart.FidelChart;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class GameEngineTest {

    /** 4 columns, 10 rows, game over at 3 letters; 1 row/s, a new letter every 2 s. */
    private static final GameConfig CONFIG = new GameConfig(4, 10, 3, 1.0, 2.0, 0.5);
    private static final List<Fidel> POOL = LetterPool.FIRST_ORDER.letters();

    /** Always picks index 0: the same letter in column 0, so stacking is predictable. */
    private static final class ZeroRandom extends Random {
        private static final long serialVersionUID = 1L;

        @Override
        public int nextInt(int bound) {
            return 0;
        }
    }

    private static final class Recorder implements GameListener {
        final List<String> events = new ArrayList<>();
        int gameOverScore = -1;

        @Override
        public void onSpawned(GameEngine.Letter letter) {
            events.add("spawn");
        }

        @Override
        public void onCleared(GameEngine.Letter letter, int points) {
            events.add("cleared:" + points);
        }

        @Override
        public void onWrongAnswer() {
            events.add("wrong");
        }

        @Override
        public void onLanded(Fidel letter, int column) {
            events.add("landed:" + column);
        }

        @Override
        public void onLevelUp(int level) {
            events.add("level:" + level);
        }

        @Override
        public void onGameOver(int score) {
            events.add("over");
            gameOverScore = score;
        }
    }

    private static GameEngine engine(Random random, Recorder recorder) {
        return new GameEngine(CONFIG, POOL, random, recorder);
    }

    private static void run(GameEngine e, double seconds) {
        double left = seconds;
        while (left > 1e-9) {
            double dt = Math.min(0.1, left);
            e.tick(dt);
            left -= dt;
        }
    }

    // ---- starting and falling -----------------------------------------------------------------

    @Test
    void startsReadyWithNothingOnTheField() {
        GameEngine e = engine(new Random(1), new Recorder());
        assertEquals(GameEngine.Phase.READY, e.phase());
        assertTrue(e.falling().isEmpty());
        e.tick(1);
        assertTrue(e.falling().isEmpty(), "ticking before start does nothing");
    }

    @Test
    void startSpawnsOneLetterAtTheTop() {
        GameEngine e = engine(new Random(1), new Recorder());
        e.start();
        assertEquals(GameEngine.Phase.RUNNING, e.phase());
        assertEquals(1, e.falling().size());
        GameEngine.Letter l = e.falling().get(0);
        assertEquals(0.0, l.y());
        assertTrue(l.column() >= 0 && l.column() < CONFIG.columns());
        assertTrue(POOL.contains(l.fidel()));
    }

    @Test
    void lettersFallAtTheConfiguredSpeed() {
        GameEngine e = engine(new Random(1), new Recorder());
        e.start();
        e.tick(0.2);
        e.tick(0.2);
        assertEquals(0.4, e.falling().get(0).y(), 1e-9);
    }

    @Test
    void hugeTimeStepsAreClampedSoLettersCannotSkipThroughThePile() {
        GameEngine e = engine(new Random(1), new Recorder());
        e.start();
        e.tick(100);
        assertEquals(0.25, e.falling().get(0).y(), 1e-9);
    }

    @Test
    void newLettersAppearOnTheSpawnInterval() {
        GameEngine e = engine(new Random(3), new Recorder());
        e.start();
        run(e, 1.9);
        assertEquals(1, e.falling().size());
        run(e, 0.2);
        assertEquals(2, e.falling().size());
    }

    @Test
    void pausedGameDoesNotMove() {
        GameEngine e = engine(new Random(1), new Recorder());
        e.start();
        e.tick(0.1);
        e.pause();
        double y = e.falling().get(0).y();
        e.tick(1);
        assertEquals(y, e.falling().get(0).y());
        assertEquals(GameEngine.Phase.PAUSED, e.phase());
        e.resume();
        e.tick(0.1);
        assertEquals(y + 0.1, e.falling().get(0).y(), 1e-9);
    }

    // ---- landing, pile and game over ----------------------------------------------------------

    @Test
    void aMissedLetterLandsOnTheFloorAndBreaksTheCombo() {
        Recorder r = new Recorder();
        GameEngine e = engine(new Random(1), r);
        e.start();
        GameEngine.Letter first = e.falling().get(0);
        e.answerChoice(first.fidel().soundKey()); // combo 1, clears it
        assertEquals(1, e.combo());
        e.tick(0.01); // nothing falling yet
        run(e, 2.1); // the next letter spawns
        GameEngine.Letter second = e.target();
        assertNotNull(second);
        run(e, 9.0); // falls 9 rows to the floor; later letters are still on their way
        assertEquals(1, e.missed());
        assertEquals(0, e.combo());
        assertEquals(1, e.pileHeight(second.column()));
        assertTrue(r.events.stream().anyMatch(s -> s.startsWith("landed:")));
    }

    @Test
    void landedLettersStackOnTopOfEachOther() {
        GameEngine e = engine(new ZeroRandom(), new Recorder());
        e.start();
        // The first letter needs 9 s to reach row 9; the second spawns at 2 s and lands on top of it.
        run(e, 9.2);
        assertEquals(1, e.pileHeight(0));
        run(e, 1.3); // t = 10.5: the second letter has landed on the first, the third is still falling
        assertEquals(2, e.pileHeight(0));
        assertEquals(2, e.pileColumn(0).size());
        assertEquals(2, e.highestPile());
    }

    @Test
    void gameEndsWhenAPileReachesTheLimit() {
        Recorder r = new Recorder();
        GameEngine e = engine(new ZeroRandom(), r);
        e.start();
        run(e, 60);
        assertEquals(GameEngine.Phase.GAME_OVER, e.phase());
        assertEquals(CONFIG.pileLimit(), e.highestPile());
        assertEquals(1, r.events.stream().filter("over"::equals).count());
        int spawnsAtEnd = (int) r.events.stream().filter("spawn"::equals).count();
        run(e, 30);
        assertEquals(spawnsAtEnd, r.events.stream().filter("spawn"::equals).count(), "nothing happens after game over");
        assertEquals(0, r.gameOverScore);
    }

    @Test
    void answersAreIgnoredAfterGameOver() {
        GameEngine e = engine(new ZeroRandom(), new Recorder());
        e.start();
        run(e, 60);
        assertEquals(AnswerResult.Outcome.IGNORED, e.answerChoice("he").outcome());
        assertEquals(AnswerResult.Outcome.IGNORED, e.answerText("he").outcome());
    }

    @Test
    void startingAgainResetsEverything() {
        GameEngine e = engine(new ZeroRandom(), new Recorder());
        e.start();
        run(e, 60);
        e.start();
        assertEquals(GameEngine.Phase.RUNNING, e.phase());
        assertEquals(0, e.highestPile());
        assertEquals(0, e.score());
        assertEquals(1, e.falling().size());
    }

    // ---- scoring ------------------------------------------------------------------------------

    @Test
    void correctChoiceScoresAndClearsTheTarget() {
        Recorder r = new Recorder();
        GameEngine e = engine(new Random(5), r);
        e.start();
        GameEngine.Letter target = e.target();
        AnswerResult result = e.answerChoice(target.fidel().soundKey());
        assertTrue(result.isCorrect());
        assertEquals(target.fidel(), result.letter());
        assertEquals(10, result.points());
        assertEquals(10, e.score());
        assertEquals(1, e.cleared());
        assertEquals(1, e.combo());
        assertTrue(e.falling().isEmpty());
        assertTrue(r.events.contains("cleared:10"));
    }

    @Test
    void comboAddsABonusUpToACap() {
        GameEngine e = engine(new Random(5), new Recorder());
        e.start();
        int expected = 0;
        for (int i = 0; i < 14; i++) {
            if (e.target() == null) {
                run(e, 2.1);
            }
            AnswerResult r = e.answerChoice(e.target().fidel().soundKey());
            int bonus = 2 * Math.min(i, 10);
            assertEquals(10 + bonus, r.points(), "answer " + i);
            expected += 10 + bonus;
        }
        assertEquals(expected, e.score());
        assertEquals(14, e.bestCombo());
    }

    @Test
    void wrongChoiceResetsTheComboAndKeepsTheLetter() {
        Recorder r = new Recorder();
        GameEngine e = engine(new Random(5), r);
        e.start();
        e.answerChoice(e.target().fidel().soundKey());
        run(e, 2.1);
        String wrongKey = POOL.stream().map(Fidel::soundKey)
                .filter(k -> !k.equals(e.target().fidel().soundKey())).findFirst().orElseThrow();
        AnswerResult result = e.answerChoice(wrongKey);
        assertEquals(AnswerResult.Outcome.WRONG, result.outcome());
        assertEquals(0, e.combo());
        assertEquals(1, e.wrongAnswers());
        assertEquals(1, e.falling().size());
        assertEquals(10, e.score(), "no penalty beyond the lost combo");
        assertTrue(r.events.contains("wrong"));
    }

    @Test
    void choiceAnswersRefuseNullAndEmptyField() {
        GameEngine e = engine(new Random(5), new Recorder());
        assertEquals(AnswerResult.Outcome.IGNORED, e.answerChoice("he").outcome());
        e.start();
        assertEquals(AnswerResult.Outcome.IGNORED, e.answerChoice(null).outcome());
        e.answerChoice(e.target().fidel().soundKey());
        assertNull(e.target());
        assertEquals(AnswerResult.Outcome.IGNORED, e.answerChoice("he").outcome());
    }

    // ---- typed answers ------------------------------------------------------------------------

    @Test
    void typedAnswerClearsAnyLetterWithThatSound() {
        GameEngine e = engine(new Random(5), new Recorder());
        e.start();
        run(e, 2.1);
        assertEquals(2, e.falling().size());
        GameEngine.Letter upper = e.falling().stream().min((a, b) -> Double.compare(a.y(), b.y())).orElseThrow();
        String typed = hahuboard.chart.Romanization.label(upper.fidel());
        AnswerResult r = e.answerText("  " + typed.toUpperCase() + " ");
        assertTrue(r.isCorrect());
        assertEquals(upper.fidel(), r.letter());
        assertEquals(1, e.falling().size());
    }

    @Test
    void typedAnswerPicksTheLowestOfSeveralMatches() {
        // All letters are ሀ in column 0 (ZeroRandom), so every falling letter matches "he".
        GameEngine e = engine(new ZeroRandom(), new Recorder());
        e.start();
        run(e, 2.1);
        assertEquals(2, e.falling().size());
        double lowest = e.target().y();
        e.answerText("he");
        assertEquals(1, e.falling().size());
        assertTrue(e.falling().get(0).y() < lowest);
    }

    @Test
    void typedGarbageAndBlankAreHandled() {
        GameEngine e = engine(new Random(5), new Recorder());
        e.start();
        assertEquals(AnswerResult.Outcome.WRONG, e.answerText("qqqq").outcome());
        assertEquals(AnswerResult.Outcome.IGNORED, e.answerText("   ").outcome());
        assertEquals(AnswerResult.Outcome.IGNORED, e.answerText(null).outcome());
        assertEquals(1, e.wrongAnswers());
    }

    // ---- levels -------------------------------------------------------------------------------

    @Test
    void levelRisesEveryEightClearsAndSpeedsUpTheGame() {
        Recorder r = new Recorder();
        GameEngine e = engine(new Random(9), r);
        e.start();
        double slow = e.fallSpeed();
        double slowInterval = e.spawnInterval();
        for (int i = 0; i < 8; i++) {
            if (e.target() == null) {
                run(e, 2.1);
            }
            e.answerChoice(e.target().fidel().soundKey());
        }
        assertEquals(2, e.level());
        assertTrue(r.events.contains("level:2"));
        assertTrue(e.fallSpeed() > slow);
        assertTrue(e.spawnInterval() < slowInterval);
    }

    @Test
    void speedsAreBounded() {
        GameEngine e = engine(new Random(9), new Recorder());
        e.start();
        for (int i = 0; i < 400; i++) {
            if (e.target() == null) {
                run(e, 2.1);
            }
            e.answerChoice(e.target().fidel().soundKey());
        }
        assertTrue(e.level() > 20);
        assertEquals(3 * CONFIG.fallSpeed(), e.fallSpeed(), 1e-9);
        assertEquals(CONFIG.minSpawnInterval(), e.spawnInterval(), 1e-9);
    }

    // ---- setup --------------------------------------------------------------------------------

    @Test
    void lettersDoNotRepeatImmediately() {
        GameEngine e = engine(new Random(11), new Recorder());
        e.start();
        String previous = e.falling().get(0).fidel().soundKey();
        for (int i = 0; i < 30; i++) {
            run(e, 2.0);
            if (e.phase() != GameEngine.Phase.RUNNING) {
                break;
            }
            GameEngine.Letter newest = e.falling().stream().max((a, b) -> Integer.compare(a.id(), b.id())).orElseThrow();
            assertFalse(newest.fidel().soundKey().equals(previous));
            previous = newest.fidel().soundKey();
            e.answerChoice(e.target().fidel().soundKey());
        }
    }

    @Test
    void invalidSetupIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new GameEngine(CONFIG, List.of(FidelChart.all().get(0)),
                new Random(), new Recorder()));
        assertThrows(IllegalArgumentException.class, () -> new GameConfig(1, 10, 3, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new GameConfig(4, 10, 10, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new GameConfig(4, 10, 3, 1, 1, 2));
    }

    @Test
    void everyDifficultyAndPoolIsPlayable() {
        for (Difficulty d : Difficulty.values()) {
            for (LetterPool p : LetterPool.values()) {
                GameEngine e = new GameEngine(d.config(), p.letters(), new Random(2), new GameListener() { });
                e.start();
                run(e, 20);
                assertNotNull(e.phase());
            }
        }
    }

    @Test
    void poolsHaveTheExpectedSizes() {
        assertEquals(34, LetterPool.FIRST_ORDER.letters().size());
        assertEquals(136, LetterPool.FIRST_FOUR_ORDERS.letters().size());
        assertEquals(119, LetterPool.LEFT_BLOCK.letters().size());
        assertEquals(238, LetterPool.WHOLE_CHART.letters().size());
    }
}
