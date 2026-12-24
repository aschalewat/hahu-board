package hahuboard.speech;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SystemSpeechEngineTest {

    @Test
    void detectionNeverThrowsAndOnlyYieldsAUsableEngine() {
        SystemSpeechEngine engine = SystemSpeechEngine.detect();
        if (engine != null) {
            assertTrue(engine.isAvailable());
            assertTrue(engine.name().contains("Amharic"));
        }
    }
}
