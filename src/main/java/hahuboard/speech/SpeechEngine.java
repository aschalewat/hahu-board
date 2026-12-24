package hahuboard.speech;

/** Something that can read Amharic text aloud. */
public interface SpeechEngine {

    /** Callbacks may arrive on a background thread. */
    interface Listener {
        /** The reader has reached this index of the source text. */
        default void onProgress(int sourceIndex) {
        }

        default void onFinished() {
        }

        default void onError(String message) {
        }
    }

    /** Short name for a menu, e.g. "Recorded syllables". */
    String name();

    /** One honest sentence about what this engine can and cannot do. */
    String description();

    boolean isAvailable();

    /** Starts reading and returns immediately; a running reading is replaced. */
    void speak(String text, Pacing pacing, Listener listener);

    void stop();
}
