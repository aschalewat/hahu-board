package hahuboard.chart;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Ethiopic syllabary (fidel) chart of the original HahuBoard, as immutable data.
 *
 * <p>The chart has two blocks of {@value #ROWS} consonant families, each with {@value #ORDERS}
 * vowel orders. The sound keys name the recorded syllable files in {@code /audio/<key>.wav}
 * and are taken from the original application (lower-cased, because the originals relied on a
 * case-insensitive Windows file system). Letters that sound alike share a key, for example
 * ሀ, ሐ and ኀ are all {@code he}.</p>
 */
public final class FidelChart {

    public static final int BLOCKS = 2;
    public static final int ROWS = 17;
    public static final int ORDERS = 7;

    /** Row of the vowel-carrier family አ in block 0, and ዐ in block 1. */
    private static final int VOWEL_ROW_BLOCK0 = 15;
    private static final int VOWEL_ROW_BLOCK1 = 1;
    /** Row of the labialised letters ሏ ሟ ሷ ሯ ሿ ቋ ቧ in block 1. */
    private static final int LABIALISED_ROW = 16;

    private static final String[] LEFT_GLYPHS = {
        "ሀሁሂሃሄህሆ",
        "ለሉሊላሌልሎ",
        "ሐሑሒሓሔሕሖ",
        "መሙሚማሜምሞ",
        "ሰሱሲሳሴስሶ",
        "ረሩሪራሬርሮ",
        "ሠሡሢሣሤሥሦ",
        "ሸሹሺሻሼሽሾ",
        "ቀቁቂቃቄቅቆ",
        "በቡቢባቤብቦ",
        "ተቱቲታቴትቶ",
        "ቸቹቺቻቼችቾ",
        "ነኑኒናኔንኖ",
        "ኘኙኚኛኜኝኞ",
        "ኀኁኂኃኄኅኆ",
        "አኡኢኣኤእኦ",
        "ከኩኪካኬክኮ",
    };
    private static final String[] LEFT_SOUNDS = {
        "he hu hi ha hea h ho",
        "le lu li la lea l lo",
        "he hu hi ha hea h ho",
        "me mu mi ma mea m mo",
        "se su si sa sea s so",
        "re ru ri ra rea r ro",
        "se su si sa sea s so",
        "xe xu xi xa xea x xo",
        "qe qu qi qa qea q qo",
        "be bu bi ba bea b bo",
        "te tu ti ta tea t to",
        "che chu chi cha chea ch cho",
        "ne nu ni na nea n no",
        "gne gnu gni gna gnea gn gno",
        "he hu hi ha hea h ho",
        "a u i aa ea e o",
        "ke ku ki ka kea k ko",
    };

    private static final String[] RIGHT_GLYPHS = {
        "ወዉዊዋዌውዎ",
        "ዐዑዒዓዔዕዖ",
        "የዩዪያዬይዮ",
        "ዘዙዚዛዜዝዞ",
        "ዠዡዢዣዤዥዦ",
        "ደዱዲዳዴድዶ",
        "ጀጁጂጃጄጅጆ",
        "ገጉጊጋጌግጎ",
        "ጸጹጺጻጼጽጾ",
        "ጰጱጲጳጴጵጶ",
        "ጠጡጢጣጤጥጦ",
        "ጨጩጪጫጬጭጮ",
        "ፀፁፂፃፄፅፆ",
        "ፈፉፊፋፌፍፎ",
        "ቨቩቪቫቬቭቮ",
        "ፐፑፒፓፔፕፖ",
        "ሏሟሷሯሿቋቧ",
    };
    private static final String[] RIGHT_SOUNDS = {
        "we wu wi wa wea w wo",
        "a u i aa ea e o",
        "ye yu yi ya yea y yo",
        "ze zu zi za zea z zo",
        "zhe zhu zhi zha zhea zh zho",
        "de du di da dea d do",
        "je ju ji ja jea j jo",
        "ge gu gi ga gea g go",
        "tse tsu tsi tsa tsea ts tso",
        "ppe ppu ppi ppa ppea pp ppo",
        "tte ttu tti tta ttea tt tto",
        "ce cu ci ca cea c co",
        "tse tsu tsi tsa tsea ts tso",
        "fe fu fi fa fea f fo",
        "ve vu vi va vea v vo",
        "pe pu pi pa pea p po",
        "lua mua sua rua xua qua bua",
    };

    private static final List<Fidel> ALL;
    private static final Fidel[][][] GRID = new Fidel[BLOCKS][ROWS][ORDERS];
    private static final Map<String, Fidel> BY_GLYPH = new HashMap<>();

    static {
        List<Fidel> all = new ArrayList<>();
        String[][] glyphs = {LEFT_GLYPHS, RIGHT_GLYPHS};
        String[][] sounds = {LEFT_SOUNDS, RIGHT_SOUNDS};
        for (int block = 0; block < BLOCKS; block++) {
            for (int row = 0; row < ROWS; row++) {
                String[] keys = sounds[block][row].split(" ");
                for (int order = 0; order < ORDERS; order++) {
                    Fidel.Kind kind = kindOf(block, row);
                    Fidel f = new Fidel(glyphs[block][row].substring(order, order + 1), keys[order],
                            block, row, order, kind);
                    GRID[block][row][order] = f;
                    BY_GLYPH.put(f.glyph(), f);
                    all.add(f);
                }
            }
        }
        ALL = Collections.unmodifiableList(all);
    }

    private FidelChart() {
    }

    private static Fidel.Kind kindOf(int block, int row) {
        if ((block == 0 && row == VOWEL_ROW_BLOCK0) || (block == 1 && row == VOWEL_ROW_BLOCK1)) {
            return Fidel.Kind.VOWEL;
        }
        if (block == 1 && row == LABIALISED_ROW) {
            return Fidel.Kind.LABIALISED;
        }
        return Fidel.Kind.REGULAR;
    }

    /** All letters, block by block, row by row, order by order. */
    public static List<Fidel> all() {
        return ALL;
    }

    public static Fidel at(int block, int row, int order) {
        return GRID[block][row][order];
    }

    /** The letter for a single glyph, or {@code null} when the chart does not contain it. */
    public static Fidel byGlyph(String glyph) {
        return BY_GLYPH.get(glyph);
    }

    public static Fidel byGlyph(char glyph) {
        return BY_GLYPH.get(String.valueOf(glyph));
    }
}
