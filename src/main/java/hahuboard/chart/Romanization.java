package hahuboard.chart;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Latin transliteration of the letters, used for the game's answer options and for typed answers.
 *
 * <p>Each sound key of the original recordings has one display {@linkplain #label label}
 * (for example {@code xe} is shown as {@code she}, {@code ce} as {@code ch'e}). Typed answers are
 * normalised (lower case, spaces and apostrophes removed) and matched against both the display
 * label and the raw recording key, so {@code she}, {@code xe} and {@code SHE} are all accepted
 * for ሸ. Apostrophes are deliberately ignored: {@code che} therefore matches both ቸ and ጨ, since
 * ejectives are hard to type and are not what a beginner is being tested on.</p>
 */
public final class Romanization {

    private static final String[] ORDER_SUFFIX = {"e", "u", "i", "a", "ea", "", "o"};
    private static final String[] ORDER_LABEL_SUFFIX = {"e", "u", "i", "a", "ie", "\u0259", "o"};
    private static final String[] VOWEL_LABELS = {"a", "u", "i", "aa", "ie", "e", "o"};

    private static final Map<String, String> LABEL_BY_KEY = new LinkedHashMap<>();
    private static final Map<String, Set<String>> KEYS_BY_ANSWER = new HashMap<>();

    static {
        for (Fidel f : FidelChart.all()) {
            LABEL_BY_KEY.computeIfAbsent(f.soundKey(), k -> buildLabel(f));
        }
        for (Fidel f : FidelChart.all()) {
            register(f.soundKey(), f.soundKey());
            register(labelOf(f.soundKey()), f.soundKey());
            if (f.kind() == Fidel.Kind.REGULAR && f.order() == 4) {
                String consonant = consonantOf(f);
                register(consonant + "ie", f.soundKey());
                register(consonant + "ee", f.soundKey());
            }
        }
    }

    private Romanization() {
    }

    private static void register(String answer, String soundKey) {
        String normalised = normalise(answer);
        if (!normalised.isEmpty()) {
            KEYS_BY_ANSWER.computeIfAbsent(normalised, k -> new HashSet<>()).add(soundKey);
        }
    }

    private static String consonantOf(Fidel f) {
        String suffix = ORDER_SUFFIX[f.order()];
        return f.soundKey().substring(0, f.soundKey().length() - suffix.length());
    }

    private static String friendlyConsonant(String c) {
        switch (c) {
            case "x":
                return "sh";
            case "gn":
                return "ny";
            case "c":
                return "ch'";
            case "tt":
                return "t'";
            case "pp":
                return "p'";
            default:
                return c;
        }
    }

    private static String buildLabel(Fidel f) {
        switch (f.kind()) {
            case VOWEL:
                return VOWEL_LABELS[f.order()];
            case LABIALISED:
                return friendlyConsonant(f.soundKey().substring(0, f.soundKey().length() - 2)) + "wa";
            default:
                return friendlyConsonant(consonantOf(f)) + ORDER_LABEL_SUFFIX[f.order()];
        }
    }

    /** Display label of a recording key, e.g. {@code xe} gives {@code she}. */
    public static String labelOf(String soundKey) {
        String label = LABEL_BY_KEY.get(soundKey);
        if (label == null) {
            throw new IllegalArgumentException("Unknown sound key: " + soundKey);
        }
        return label;
    }

    public static String label(Fidel f) {
        return labelOf(f.soundKey());
    }

    /** Lower-cases and strips whitespace, apostrophes and the schwa mark from an answer. */
    public static String normalise(String answer) {
        if (answer == null) {
            return "";
        }
        return answer.toLowerCase(Locale.ROOT).replaceAll("[\\s'\u2019`\u02bc\u0259]", "");
    }

    /** All sound keys that a typed answer can mean; empty when it matches nothing. */
    public static Set<String> resolve(String answer) {
        Set<String> keys = KEYS_BY_ANSWER.get(normalise(answer));
        return keys == null ? Set.of() : Set.copyOf(keys);
    }

    /** True when the typed answer is an accepted transliteration of the letter. */
    public static boolean matches(Fidel letter, String answer) {
        return resolve(answer).contains(letter.soundKey());
    }
}
