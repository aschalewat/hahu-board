package hahuboard.speech;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Reads text with a speech engine that is installed on the operating system, if it has an
 * Amharic voice. Java 17 has no text-to-speech API, so this starts an external program:
 * eSpeak NG ({@code espeak-ng -v am}) where installed, or the Windows speech API through
 * PowerShell when an Amharic voice (culture {@code am-ET}) is installed.
 *
 * <p>Whether a machine has such a voice cannot be known in advance; {@link #detect()} asks the
 * system. The text is handed to the program through standard input or an environment variable,
 * never spliced into a command line.</p>
 */
public final class SystemSpeechEngine implements SpeechEngine {

    /** Which external program is used. */
    public enum Backend { ESPEAK_NG, WINDOWS_SAPI }

    private static final String SAPI_FIND_VOICE = "Add-Type -AssemblyName System.Speech; "
            + "$s = New-Object System.Speech.Synthesis.SpeechSynthesizer; "
            + "$s.GetInstalledVoices() | ForEach-Object { $_.VoiceInfo.Culture.Name }";

    private static final String SAPI_SPEAK = "Add-Type -AssemblyName System.Speech; "
            + "$s = New-Object System.Speech.Synthesis.SpeechSynthesizer; "
            + "$v = $s.GetInstalledVoices() | Where-Object { $_.VoiceInfo.Culture.Name -like 'am*' } "
            + "| Select-Object -First 1; "
            + "if (-not $v) { exit 3 }; "
            + "$s.SelectVoice($v.VoiceInfo.Name); $s.Speak($env:HAHU_TEXT)";

    private final Backend backend;
    private volatile Process running;

    private SystemSpeechEngine(Backend backend) {
        this.backend = backend;
    }

    /**
     * Looks for an installed Amharic voice. May take a second or two (it starts programs), so call it
     * off the Swing thread.
     *
     * @return the engine, or {@code null} when the system has no Amharic voice
     */
    public static SystemSpeechEngine detect() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            String cultures = capture(List.of("powershell.exe", "-NoProfile", "-NonInteractive", "-Command",
                    SAPI_FIND_VOICE));
            if (cultures != null && cultures.lines().anyMatch(l -> l.trim().toLowerCase(Locale.ROOT).startsWith("am"))) {
                return new SystemSpeechEngine(Backend.WINDOWS_SAPI);
            }
            return null;
        }
        String voices = capture(List.of("espeak-ng", "--voices=am"));
        if (voices != null && voices.lines().skip(1).anyMatch(l -> l.contains(" am "))) {
            return new SystemSpeechEngine(Backend.ESPEAK_NG);
        }
        return null;
    }

    private static String capture(List<String> command) {
        try {
            Process p = new ProcessBuilder(command).redirectErrorStream(true).start();
            p.getOutputStream().close();
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (!p.waitFor(15, TimeUnit.SECONDS)) {
                p.destroyForcibly();
                return null;
            }
            return p.exitValue() == 0 ? out : null;
        } catch (IOException e) {
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    @Override
    public String name() {
        return backend == Backend.WINDOWS_SAPI ? "Windows Amharic voice" : "eSpeak NG Amharic voice";
    }

    @Override
    public String description() {
        return "Uses the Amharic voice installed on this computer. Sounds more like running speech, "
                + "but its quality and accuracy depend entirely on that voice.";
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public void speak(String text, Pacing pacing, Listener listener) {
        stop();
        if (text == null || text.isBlank()) {
            listener.onError("There is no text to read.");
            return;
        }
        Thread t = new Thread(() -> run(text, listener), "hahu-system-speech");
        t.setDaemon(true);
        t.start();
    }

    private void run(String text, Listener listener) {
        try {
            ProcessBuilder pb;
            if (backend == Backend.WINDOWS_SAPI) {
                pb = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command", SAPI_SPEAK);
                pb.environment().put("HAHU_TEXT", text);
            } else {
                pb = new ProcessBuilder("espeak-ng", "-v", "am", "--stdin");
            }
            pb.redirectErrorStream(true);
            Process p = pb.start();
            running = p;
            try (OutputStream in = p.getOutputStream()) {
                if (backend == Backend.ESPEAK_NG) {
                    in.write(text.getBytes(StandardCharsets.UTF_8));
                }
            }
            p.getInputStream().readAllBytes();
            int exit = p.waitFor();
            if (running != p) {
                return; // stopped on purpose
            }
            if (exit == 0) {
                listener.onFinished();
            } else if (exit == 3) {
                listener.onError("The Amharic voice is no longer installed.");
            } else {
                listener.onError("The speech program failed (exit code " + exit + ").");
            }
        } catch (IOException e) {
            listener.onError("Could not start the speech program: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void stop() {
        Process p = running;
        running = null;
        if (p != null) {
            p.destroyForcibly();
        }
    }
}
