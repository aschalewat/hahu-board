package hahuboard.ui;

import hahuboard.audio.AudioPlayer;
import hahuboard.audio.SoundBank;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FlowLayout;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;

/** The application window: a header with three screens (Board, Read aloud, Letter Fall). */
public final class MainFrame extends JFrame {

    private final AudioPlayer player = new AudioPlayer(new SoundBank());

    public MainFrame() {
        super("HahuBoard \u2013 \u1200\u1201\u1202 Amharic letters");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setIconImage(icon());
        setContentPane(buildContent());
        setMinimumSize(new Dimension(1100, 760));
        setSize(1240, 860);
        setLocationRelativeTo(null);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                player.close();
            }
        });
    }

    /** The whole window content as a panel, so it can also be rendered without a window. */
    JPanel buildContent() {
        ReadAloudService reading = new ReadAloudService(player);
        reading.detectSystemVoice();

        CardLayout cards = new CardLayout();
        JPanel body = new JPanel(cards);
        body.setOpaque(false);
        body.add(new BoardPanel(player, reading), "board");
        body.add(new ReaderPanel(reading), "reader");
        body.add(new GamePanel(player), "game");

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(14, 20, 10, 20));
        JLabel title = new JLabel("\u1200\u1201 HahuBoard");
        title.setFont(Fonts.ethiopic(26f).deriveFont(Font.BOLD));
        title.setForeground(Theme.YELLOW);
        header.add(title, BorderLayout.WEST);

        JPanel nav = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        nav.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        String[][] items = {{"Board", "board"}, {"Read aloud", "reader"}, {"Letter Fall game", "game"}};
        for (int i = 0; i < items.length; i++) {
            JToggleButton b = new JToggleButton(items[i][0], i == 0);
            b.putClientProperty("JButton.buttonType", "roundRect");
            b.putClientProperty("FlatLaf.style", "selectedBackground: #FCC93B; selectedForeground: #000000");
            b.setFont(b.getFont().deriveFont(Font.BOLD, 14f));
            b.setMargin(new java.awt.Insets(8, 18, 8, 18));
            final String card = items[i][1];
            b.addActionListener(e -> cards.show(body, card));
            group.add(b);
            nav.add(b);
        }
        header.add(nav, BorderLayout.EAST);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BACKGROUND);
        root.add(header, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);
        return root;
    }

    private static BufferedImage icon() {
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Theme.SURFACE_HIGH);
        g.fillRoundRect(0, 0, 64, 64, 16, 16);
        g.setColor(Theme.YELLOW);
        g.setFont(Fonts.ethiopic(44f));
        java.awt.FontMetrics fm = g.getFontMetrics();
        g.drawString("\u1200", (64 - fm.stringWidth("\u1200")) / 2, (64 - fm.getHeight()) / 2 + fm.getAscent());
        g.dispose();
        return img;
    }
}
