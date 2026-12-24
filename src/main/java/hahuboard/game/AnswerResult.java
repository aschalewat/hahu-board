package hahuboard.game;

import hahuboard.chart.Fidel;

/**
 * Outcome of an answer.
 *
 * @param outcome what happened
 * @param letter  the letter that was cleared, or {@code null}
 * @param points  points earned, 0 unless correct
 */
public record AnswerResult(Outcome outcome, Fidel letter, int points) {

    public enum Outcome {
        CORRECT,
        /** The answer matches none of the falling letters. */
        WRONG,
        /** Empty input, or the game is not running. */
        IGNORED
    }

    static final AnswerResult IGNORED = new AnswerResult(Outcome.IGNORED, null, 0);
    static final AnswerResult WRONG = new AnswerResult(Outcome.WRONG, null, 0);

    public boolean isCorrect() {
        return outcome == Outcome.CORRECT;
    }
}
