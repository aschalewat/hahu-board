package hahuboard.game;

/**
 * Speed presets. Speeds are in field rows per second, intervals in seconds.
 *
 * @see GameConfig
 */
public enum Difficulty {

    RELAXED("Relaxed", 0.45, 3.4, 2.0, 6),
    NORMAL("Normal", 0.65, 2.7, 1.5, 5),
    FAST("Fast", 0.95, 2.1, 1.1, 4);

    private final String title;
    private final double fallSpeed;
    private final double spawnInterval;
    private final double minSpawnInterval;
    private final int pileLimit;

    Difficulty(String title, double fallSpeed, double spawnInterval, double minSpawnInterval, int pileLimit) {
        this.title = title;
        this.fallSpeed = fallSpeed;
        this.spawnInterval = spawnInterval;
        this.minSpawnInterval = minSpawnInterval;
        this.pileLimit = pileLimit;
    }

    public GameConfig config() {
        return new GameConfig(10, 12, pileLimit, fallSpeed, spawnInterval, minSpawnInterval);
    }

    @Override
    public String toString() {
        return title;
    }
}
