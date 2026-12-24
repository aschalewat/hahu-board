package hahuboard.audio;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;

/**
 * The recorded syllables of the original HahuBoard, packaged as {@code /audio/<key>.wav}.
 */
public final class SoundBank {

    private static final String ROOT = "/audio/";

    private final Class<?> anchor = SoundBank.class;

    /** True when a recording exists for the sound key. */
    public boolean exists(String soundKey) {
        return anchor.getResource(path(soundKey)) != null;
    }

    /** Opens the recording; the caller closes the stream. */
    public AudioInputStream open(String soundKey) throws IOException, UnsupportedAudioFileException {
        InputStream raw = anchor.getResourceAsStream(path(soundKey));
        if (raw == null) {
            throw new IOException("No recording for sound key '" + soundKey + "'");
        }
        try {
            return AudioSystem.getAudioInputStream(new BufferedInputStream(raw));
        } catch (IOException | UnsupportedAudioFileException | RuntimeException e) {
            raw.close();
            throw e;
        }
    }

    private static String path(String soundKey) {
        if (!soundKey.matches("[A-Za-z]{1,8}")) {
            throw new IllegalArgumentException("Invalid sound key: " + soundKey);
        }
        return ROOT + soundKey.toLowerCase(Locale.ROOT) + ".wav";
    }
}
