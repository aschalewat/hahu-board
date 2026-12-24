package hahuboard.game;

/**
 * Rules of one game.
 *
 * @param columns          width of the field in letters
 * @param rows             height of the field in letters
 * @param pileLimit        the game ends when any column of fallen letters is this tall
 * @param fallSpeed        rows per second at level 1
 * @param spawnInterval    seconds between new letters at level 1
 * @param minSpawnInterval the shortest interval the levels may reach
 */
public record GameConfig(int columns, int rows, int pileLimit, double fallSpeed,
                         double spawnInterval, double minSpawnInterval) {

    public GameConfig {
        if (columns < 2 || rows < 4) {
            throw new IllegalArgumentException("field too small");
        }
        if (pileLimit < 1 || pileLimit >= rows) {
            throw new IllegalArgumentException("pileLimit must be between 1 and rows - 1");
        }
        if (fallSpeed <= 0 || spawnInterval <= 0 || minSpawnInterval <= 0 || minSpawnInterval > spawnInterval) {
            throw new IllegalArgumentException("invalid speed settings");
        }
    }
}
