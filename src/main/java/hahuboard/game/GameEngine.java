package hahuboard.game;

import hahuboard.chart.Fidel;
import hahuboard.chart.Romanization;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * The rules of the letter-catching game, free of any user-interface code so it can be tested
 * deterministically: the caller supplies time through {@link #tick(double)} and randomness
 * through the {@link Random}.
 *
 * <p>Letters fall from the top of a field of {@code columns × rows} cells. The player answers
 * with the sound of a letter; a correct answer scores and removes it. A letter that reaches the
 * bottom (or the pile below it) stays there. When any column of the pile reaches
 * {@link GameConfig#pileLimit()} letters, the game is over.</p>
 */
public final class GameEngine {

    public enum Phase { READY, RUNNING, PAUSED, GAME_OVER }

    /** A letter in flight. {@code y} is the top edge in rows, 0 at the top of the field. */
    public static final class Letter {
        private final int id;
        private final Fidel fidel;
        private final int column;
        private double y;

        Letter(int id, Fidel fidel, int column) {
            this.id = id;
            this.fidel = fidel;
            this.column = column;
        }

        public int id() {
            return id;
        }

        public Fidel fidel() {
            return fidel;
        }

        public int column() {
            return column;
        }

        public double y() {
            return y;
        }
    }

    private static final double MAX_STEP_SECONDS = 0.25;
    private static final int LETTERS_PER_LEVEL = 8;
    private static final int BASE_POINTS = 10;
    private static final int COMBO_BONUS = 2;
    private static final int COMBO_CAP = 10;
    private static final double SPEED_GROWTH = 0.10;
    private static final double SPAWN_SHRINK = 0.93;
    private static final int SPAWN_CLEARANCE_ROWS = 3;

    private final GameConfig config;
    private final List<Fidel> pool;
    private final Random random;
    private final GameListener listener;

    private final List<Letter> falling = new ArrayList<>();
    private final List<List<Fidel>> pile = new ArrayList<>();
    private Phase phase = Phase.READY;
    private double sinceSpawn;
    private int nextId;
    private Fidel lastSpawned;

    private int score;
    private int level = 1;
    private int combo;
    private int bestCombo;
    private int cleared;
    private int missed;
    private int wrongAnswers;

    public GameEngine(GameConfig config, List<Fidel> pool, Random random, GameListener listener) {
        this.config = Objects.requireNonNull(config);
        if (Objects.requireNonNull(pool).size() < 2) {
            throw new IllegalArgumentException("the letter pool needs at least two letters");
        }
        this.pool = List.copyOf(pool);
        this.random = Objects.requireNonNull(random);
        this.listener = Objects.requireNonNull(listener);
        for (int c = 0; c < config.columns(); c++) {
            pile.add(new ArrayList<>());
        }
    }

    // ---- lifecycle -------------------------------------------------------------------------

    /** Starts a fresh game; the first letter appears immediately. */
    public void start() {
        falling.clear();
        pile.forEach(List::clear);
        score = 0;
        level = 1;
        combo = 0;
        bestCombo = 0;
        cleared = 0;
        missed = 0;
        wrongAnswers = 0;
        lastSpawned = null;
        phase = Phase.RUNNING;
        spawn();
        sinceSpawn = 0;
    }

    public void pause() {
        if (phase == Phase.RUNNING) {
            phase = Phase.PAUSED;
        }
    }

    public void resume() {
        if (phase == Phase.PAUSED) {
            phase = Phase.RUNNING;
        }
    }

    // ---- time ------------------------------------------------------------------------------

    /** Advances the game; ignored unless running. Steps longer than 0.25 s are clamped. */
    public void tick(double seconds) {
        if (phase != Phase.RUNNING || seconds <= 0) {
            return;
        }
        double dt = Math.min(seconds, MAX_STEP_SECONDS);
        sinceSpawn += dt;
        double interval = spawnInterval();
        while (sinceSpawn >= interval) {
            sinceSpawn -= interval;
            spawn();
        }
        double step = fallSpeed() * dt;
        falling.sort(Comparator.comparingDouble(Letter::y).reversed());
        Iterator<Letter> it = falling.iterator();
        while (it.hasNext() && phase == Phase.RUNNING) {
            Letter letter = it.next();
            letter.y += step;
            List<Fidel> column = pile.get(letter.column);
            double floor = config.rows() - 1 - column.size();
            if (letter.y >= floor) {
                it.remove();
                column.add(letter.fidel);
                missed++;
                combo = 0;
                listener.onLanded(letter.fidel, letter.column);
                if (column.size() >= config.pileLimit()) {
                    phase = Phase.GAME_OVER;
                    listener.onGameOver(score);
                }
            }
        }
    }

    private void spawn() {
        Fidel fidel = pickLetter();
        int column = pickColumn();
        Letter letter = new Letter(nextId++, fidel, column);
        falling.add(letter);
        lastSpawned = fidel;
        listener.onSpawned(letter);
    }

    private Fidel pickLetter() {
        Fidel pick = pool.get(random.nextInt(pool.size()));
        for (int attempt = 0; attempt < 12 && isRecentOrFalling(pick); attempt++) {
            pick = pool.get(random.nextInt(pool.size()));
        }
        return pick;
    }

    private boolean isRecentOrFalling(Fidel candidate) {
        if (lastSpawned != null && lastSpawned.soundsLike(candidate)) {
            return true;
        }
        return falling.stream().anyMatch(l -> l.fidel.soundsLike(candidate));
    }

    private int pickColumn() {
        int column = random.nextInt(config.columns());
        for (int attempt = 0; attempt < 12 && crowded(column); attempt++) {
            column = random.nextInt(config.columns());
        }
        return column;
    }

    private boolean crowded(int column) {
        return falling.stream().anyMatch(l -> l.column == column && l.y < SPAWN_CLEARANCE_ROWS);
    }

    // ---- answers ---------------------------------------------------------------------------

    /**
     * The letter the multiple-choice answers refer to: the one closest to the pile, because it is
     * the most urgent. {@code null} when nothing is falling.
     */
    public Letter target() {
        return falling.stream().max(Comparator.comparingDouble(Letter::y)).orElse(null);
    }

    /** Multiple choice: the chosen sound key is checked against the target letter. */
    public AnswerResult answerChoice(String soundKey) {
        Letter target = target();
        if (phase != Phase.RUNNING || target == null || soundKey == null) {
            return AnswerResult.IGNORED;
        }
        return target.fidel.soundKey().equals(soundKey) ? clear(target) : wrong();
    }

    /**
     * Typed answer: clears the lowest falling letter that the text is an accepted transliteration
     * for. See {@link Romanization} for what is accepted.
     */
    public AnswerResult answerText(String text) {
        if (phase != Phase.RUNNING || text == null || text.isBlank()) {
            return AnswerResult.IGNORED;
        }
        Set<String> keys = Romanization.resolve(text);
        Letter hit = falling.stream()
                .filter(l -> keys.contains(l.fidel.soundKey()))
                .max(Comparator.comparingDouble(Letter::y))
                .orElse(null);
        return hit == null ? wrong() : clear(hit);
    }

    private AnswerResult clear(Letter letter) {
        falling.remove(letter);
        int points = BASE_POINTS + COMBO_BONUS * Math.min(combo, COMBO_CAP);
        score += points;
        combo++;
        bestCombo = Math.max(bestCombo, combo);
        cleared++;
        listener.onCleared(letter, points);
        int newLevel = 1 + cleared / LETTERS_PER_LEVEL;
        if (newLevel > level) {
            level = newLevel;
            listener.onLevelUp(level);
        }
        return new AnswerResult(AnswerResult.Outcome.CORRECT, letter.fidel, points);
    }

    private AnswerResult wrong() {
        combo = 0;
        wrongAnswers++;
        listener.onWrongAnswer();
        return AnswerResult.WRONG;
    }

    // ---- derived speed ---------------------------------------------------------------------

    public double fallSpeed() {
        return Math.min(config.fallSpeed() * 3, config.fallSpeed() * (1 + SPEED_GROWTH * (level - 1)));
    }

    public double spawnInterval() {
        return Math.max(config.minSpawnInterval(), config.spawnInterval() * Math.pow(SPAWN_SHRINK, level - 1));
    }

    // ---- state for display and tests ---------------------------------------------------------

    public GameConfig config() {
        return config;
    }

    public Phase phase() {
        return phase;
    }

    public int score() {
        return score;
    }

    public int level() {
        return level;
    }

    public int combo() {
        return combo;
    }

    public int bestCombo() {
        return bestCombo;
    }

    public int cleared() {
        return cleared;
    }

    public int missed() {
        return missed;
    }

    public int wrongAnswers() {
        return wrongAnswers;
    }

    public List<Letter> falling() {
        return List.copyOf(falling);
    }

    /** Fallen letters of one column, bottom first. */
    public List<Fidel> pileColumn(int column) {
        return List.copyOf(pile.get(column));
    }

    public int pileHeight(int column) {
        return pile.get(column).size();
    }

    /** Height of the tallest column, the number the game-over rule looks at. */
    public int highestPile() {
        return pile.stream().mapToInt(List::size).max().orElse(0);
    }
}
