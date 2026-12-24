package hahuboard.game;

import hahuboard.chart.Fidel;


/** Notifications from the engine; all are called on the thread that calls the engine. */
public interface GameListener {

    default void onSpawned(GameEngine.Letter letter) {
    }

    /** A correct answer removed {@code letter}, which was at its last position when cleared. */
    default void onCleared(GameEngine.Letter letter, int points) {
    }

    default void onWrongAnswer() {
    }

    /** A letter reached the pile. */
    default void onLanded(Fidel letter, int column) {
    }

    default void onLevelUp(int level) {
    }

    default void onGameOver(int score) {
    }
}
