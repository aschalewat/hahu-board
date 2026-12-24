package hahuboard.ui;

import hahuboard.audio.AudioPlayer;
import hahuboard.chart.Fidel;
import hahuboard.chart.Romanization;
import hahuboard.game.AnswerResult;
import hahuboard.game.ChoiceGenerator;
import hahuboard.game.Difficulty;
import hahuboard.game.GameEngine;
import hahuboard.game.GameListener;
import hahuboard.game.LetterPool;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.prefs.Preferences;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

/**
 * "Letter Fall": random letters fall from the top; the player gives the sound of the lowest letter
 * (multiple choice) or types the sound of any falling letter. Correct answers score and clear
 * the letter; missed letters pile up, and the game ends when a pile reaches the line.
 *
 * <p>Speech recognition is not part of the game, see the README for why; the player may say the
 * sound aloud and then give the answer with the mouse or keyboard.</p>
 */
final class GamePanel extends JPanel {

    private static final int CHOICE_COUNT = 4;
    private static final String CHOICES = "choices";
    private static final String TYPING = "typing";
    private static final Preferences PREFS = Preferences.userNodeForPackage(GamePanel.class);

    private final AudioPlayer player;
    private final Random random = new Random();
    private final FieldView field = new FieldView();
    private final Timer timer;

    private final JComboBox<Difficulty> difficulty = new JComboBox<>(Difficulty.values());
    private final JComboBox<LetterPool> pool = new JComboBox<>(LetterPool.values());
    private final JCheckBox pronounce = new JCheckBox("Pronounce letters I clear", true);
    private final JToggleButton choiceMode = new JToggleButton("Choices", true);
    private final JToggleButton typeMode = new JToggleButton("Type");
    private final JPanel answerCards = new JPanel(new CardLayout());
    private final List<JButton> choiceButtons = new ArrayList<>();
    private final JTextField typed = new JTextField();
    private final JButton start = new JButton("Start game");
    private final JButton pause = new JButton("Pause");
    private final JButton hear = new JButton("\uD83D\uDD0A Hear it");

    private final JLabel score = bigNumber();
    private final JLabel level = smallValue();
    private final JLabel combo = smallValue();
    private final JLabel best = smallValue();
    private final JLabel cleared = smallValue();
    private final JProgressBar pile = new JProgressBar();
    private final JLabel feedback = new JLabel(" ", SwingConstants.CENTER);

    private GameEngine engine;
    private List<Fidel> activePool = LetterPool.FIRST_ORDER.letters();
    private int shownTargetId = -1;
    private long lastNanos;

    GamePanel(AudioPlayer player) {
        super(new BorderLayout(16, 0));
        this.player = player;
        setOpaque(false);
        setBorder(new EmptyBorder(0, 8, 8, 8));

        add(field, BorderLayout.CENTER);
        add(sidebar(), BorderLayout.EAST);
        bindKeys();

        field.setOverlay("Letter Fall", introText());
        pool.setSelectedItem(LetterPool.FIRST_ORDER);
        difficulty.setSelectedItem(Difficulty.NORMAL);
        newEngine();
        field.setOverlay("Letter Fall", introText());

        timer = new Timer(16, e -> frame());
        addHierarchyListener(e -> {
            if (!isShowing()) {
                if (engine.phase() == GameEngine.Phase.RUNNING) {
                    setPaused(true);
                }
            }
        });
    }

    private static String introText() {
        return "Letters fall from the top.\nSay the sound of the lowest one, then pick or type it.\n"
                + "Right answers score. Missed letters pile up \u2014\nif a pile reaches the red line, the game is over.\n\n"
                + "Press Start game.";
    }

    // ---- layout ----------------------------------------------------------------------------

    private JComponent sidebar() {
        JPanel side = new JPanel();
        side.setOpaque(false);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setPreferredSize(new Dimension(350, 100));
        side.add(statsCard());
        side.add(Box.createVerticalStrut(12));
        side.add(answerCard());
        side.add(Box.createVerticalStrut(12));
        side.add(settingsCard());
        side.add(Box.createVerticalGlue());
        return side;
    }

    private JPanel statsCard() {
        JPanel card = BoardPanel.card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel caption = caption("SCORE");
        score.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(caption);
        card.add(score);
        card.add(Box.createVerticalStrut(8));

        JPanel grid = new JPanel(new GridLayout(2, 4, 8, 2));
        grid.setOpaque(false);
        grid.add(caption("LEVEL"));
        grid.add(caption("COMBO"));
        grid.add(caption("CLEARED"));
        grid.add(caption("BEST"));
        grid.add(level);
        grid.add(combo);
        grid.add(cleared);
        grid.add(best);
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(grid);
        card.add(Box.createVerticalStrut(10));

        JLabel pileCaption = caption("PILE (game over at the red line)");
        card.add(pileCaption);
        pile.setStringPainted(true);
        pile.setAlignmentX(Component.LEFT_ALIGNMENT);
        pile.setForeground(Theme.GREEN);
        card.add(pile);
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 190));
        return card;
    }

    private JPanel answerCard() {
        JPanel card = BoardPanel.card();
        card.setLayout(new BorderLayout(0, 10));

        JPanel modes = new JPanel(new GridLayout(1, 2, 6, 0));
        modes.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        group.add(choiceMode);
        group.add(typeMode);
        choiceMode.addActionListener(e -> showMode(CHOICES));
        typeMode.addActionListener(e -> showMode(TYPING));
        modes.add(choiceMode);
        modes.add(typeMode);

        JPanel choices = new JPanel(new GridLayout(2, 2, 8, 8));
        choices.setOpaque(false);
        for (int i = 0; i < CHOICE_COUNT; i++) {
            JButton b = new JButton("\u2013");
            b.setFont(b.getFont().deriveFont(Font.BOLD, 22f));
            b.setPreferredSize(new Dimension(100, 56));
            b.putClientProperty("JButton.buttonType", "roundRect");
            final int index = i;
            b.addActionListener(e -> chooseIndex(index));
            choiceButtons.add(b);
            choices.add(b);
        }

        JPanel typing = new JPanel(new BorderLayout(0, 6));
        typing.setOpaque(false);
        typed.setFont(typed.getFont().deriveFont(Font.BOLD, 22f));
        typed.putClientProperty("JTextField.placeholderText", "type the sound, e.g. he, lu, shi \u2013 then Enter");
        typed.addActionListener(e -> submitTyped());
        typing.add(typed, BorderLayout.NORTH);
        JLabel help = new JLabel("<html>Any falling letter with that sound is cleared. "
                + "Apostrophes are ignored, so <b>che</b> also matches \u1328.</html>");
        help.setForeground(Theme.TEXT_DIM);
        typing.add(help, BorderLayout.CENTER);

        answerCards.setOpaque(false);
        answerCards.add(choices, CHOICES);
        answerCards.add(typing, TYPING);

        feedback.setFont(feedback.getFont().deriveFont(Font.BOLD, 14f));

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        JLabel title = caption("ANSWER BY");
        top.add(title, BorderLayout.NORTH);
        top.add(modes, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(0, 6));
        south.setOpaque(false);
        hear.setToolTipText("Play the recording of the lowest letter (it helps to learn, but does not score)");
        hear.addActionListener(e -> hearTarget());
        south.add(feedback, BorderLayout.NORTH);
        south.add(hear, BorderLayout.SOUTH);

        card.add(top, BorderLayout.NORTH);
        card.add(answerCards, BorderLayout.CENTER);
        card.add(south, BorderLayout.SOUTH);
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 330));
        return card;
    }

    private JPanel settingsCard() {
        JPanel card = BoardPanel.card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 0));
        buttons.setOpaque(false);
        start.putClientProperty("JButton.buttonType", "roundRect");
        start.putClientProperty("FlatLaf.style", "background: #FCC93B; foreground: #000000");
        start.addActionListener(e -> startGame());
        pause.setEnabled(false);
        pause.addActionListener(e -> setPaused(engine.phase() == GameEngine.Phase.RUNNING));
        buttons.add(start);
        buttons.add(pause);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(buttons);
        card.add(Box.createVerticalStrut(10));

        card.add(caption("SPEED"));
        difficulty.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(difficulty);
        card.add(Box.createVerticalStrut(6));
        card.add(caption("LETTERS"));
        pool.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(pool);
        card.add(Box.createVerticalStrut(6));
        pronounce.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(pronounce);

        JLabel voice = new JLabel("<html><i>Say the sound out loud, then answer. Voice recognition for Amharic is not "
                + "built in (see README).</i></html>");
        voice.setForeground(Theme.TEXT_DIM);
        voice.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(Box.createVerticalStrut(8));
        card.add(voice);
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 300));
        return card;
    }

    private static JLabel caption(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 11f));
        l.setForeground(Theme.TEXT_DIM);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private static JLabel bigNumber() {
        JLabel l = new JLabel("0");
        l.setFont(l.getFont().deriveFont(Font.BOLD, 44f));
        l.setForeground(Theme.YELLOW);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private static JLabel smallValue() {
        JLabel l = new JLabel("0");
        l.setFont(l.getFont().deriveFont(Font.BOLD, 20f));
        return l;
    }

    private void bindKeys() {
        for (int i = 0; i < CHOICE_COUNT; i++) {
            final int index = i;
            bind(KeyStroke.getKeyStroke(KeyEvent.VK_1 + i, 0), "choice" + i, () -> {
                if (choiceMode.isSelected()) {
                    chooseIndex(index);
                }
            });
        }
        bind(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "pause", () -> {
            if (engine.phase() == GameEngine.Phase.RUNNING || engine.phase() == GameEngine.Phase.PAUSED) {
                setPaused(engine.phase() == GameEngine.Phase.RUNNING);
            }
        });
    }

    private void bind(KeyStroke stroke, String name, Runnable action) {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(stroke, name);
        getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    // ---- game flow -------------------------------------------------------------------------

    private void newEngine() {
        Difficulty d = (Difficulty) difficulty.getSelectedItem();
        LetterPool p = (LetterPool) pool.getSelectedItem();
        activePool = p.letters();
        engine = new GameEngine(d.config(), activePool, random, new GameListener() {
            @Override
            public void onCleared(GameEngine.Letter letter, int points) {
                Fidel f = letter.fidel();
                feedback.setForeground(Theme.GREEN);
                feedback.setText("\u2713 " + f.glyph() + " = " + Romanization.label(f) + "   +" + points);
                field.popup("+" + points, letter.column(), letter.y(), Theme.GREEN);
                if (pronounce.isSelected()) {
                    player.playKey(f.soundKey());
                }
            }

            @Override
            public void onWrongAnswer() {
                feedback.setForeground(Theme.RED);
                feedback.setText("\u2717 Not that one \u2013 combo reset");
            }

            @Override
            public void onLanded(Fidel letter, int column) {
                feedback.setForeground(Theme.YELLOW);
                feedback.setText(letter.glyph() + " (" + Romanization.label(letter) + ") hit the pile");
            }

            @Override
            public void onLevelUp(int newLevel) {
                feedback.setForeground(Theme.YELLOW);
                feedback.setText("Level " + newLevel + " \u2013 faster!");
            }

            @Override
            public void onGameOver(int finalScore) {
                gameOver(finalScore);
            }
        });
        field.setEngine(engine);
        shownTargetId = -1;
        refreshHud();
    }

    private void startGame() {
        newEngine();
        engine.start();
        field.setOverlay("", "");
        start.setText("Restart");
        pause.setEnabled(true);
        pause.setText("Pause");
        feedback.setText(" ");
        setSettingsEnabled(false);
        lastNanos = System.nanoTime();
        timer.start();
        focusAnswer();
    }

    private void setPaused(boolean paused) {
        if (paused) {
            engine.pause();
            field.setOverlay("Paused", "Press Resume or Esc to continue.");
            pause.setText("Resume");
        } else {
            engine.resume();
            field.setOverlay("", "");
            pause.setText("Pause");
            lastNanos = System.nanoTime();
            focusAnswer();
        }
    }

    private void gameOver(int finalScore) {
        String key = bestKey();
        int previous = PREFS.getInt(key, 0);
        boolean record = finalScore > previous;
        if (record) {
            PREFS.putInt(key, finalScore);
        }
        field.setOverlay("Game over", "Score " + finalScore + (record ? "  \u2013  new best!" : "  (best " + previous + ")")
                + "\nLetters cleared: " + engine.cleared() + "   Best combo: " + engine.bestCombo()
                + "\n\nPress Restart to play again.");
        pause.setEnabled(false);
        setSettingsEnabled(true);
    }

    private void setSettingsEnabled(boolean enabled) {
        difficulty.setEnabled(enabled);
        pool.setEnabled(enabled);
    }

    private String bestKey() {
        return "best-" + ((Difficulty) difficulty.getSelectedItem()).name() + "-" + ((LetterPool) pool.getSelectedItem()).name();
    }

    private void frame() {
        long now = System.nanoTime();
        double dt = (now - lastNanos) / 1e9;
        lastNanos = now;
        engine.tick(dt);
        field.advance(dt);
        refreshHud();
        refreshChoices();
        if (engine.phase() == GameEngine.Phase.GAME_OVER) {
            timer.stop();
        }
    }

    private void refreshHud() {
        score.setText(Integer.toString(engine.score()));
        level.setText(Integer.toString(engine.level()));
        combo.setText(Integer.toString(engine.combo()));
        cleared.setText(Integer.toString(engine.cleared()));
        best.setText(Integer.toString(PREFS.getInt(bestKey(), 0)));
        int limit = engine.config().pileLimit();
        int high = engine.highestPile();
        pile.setMaximum(limit);
        pile.setValue(high);
        pile.setString(high + " / " + limit);
        pile.setForeground(high >= limit - 1 ? Theme.RED : high >= limit - 2 ? Theme.YELLOW : Theme.GREEN);
    }

    private void refreshChoices() {
        GameEngine.Letter target = engine.target();
        int id = target == null ? -1 : target.id();
        if (id == shownTargetId) {
            return;
        }
        shownTargetId = id;
        for (JButton b : choiceButtons) {
            b.setEnabled(target != null);
        }
        if (target == null) {
            return;
        }
        List<String> keys = ChoiceGenerator.choices(target.fidel(), activePool, CHOICE_COUNT, random);
        for (int i = 0; i < CHOICE_COUNT; i++) {
            JButton b = choiceButtons.get(i);
            b.putClientProperty("soundKey", keys.get(i));
            b.setText((i + 1) + "   " + Romanization.labelOf(keys.get(i)));
        }
    }

    // ---- answers ---------------------------------------------------------------------------

    private void chooseIndex(int index) {
        Object key = choiceButtons.get(index).getClientProperty("soundKey");
        if (key instanceof String soundKey) {
            AnswerResult r = engine.answerChoice(soundKey);
            react(r, choiceButtons.get(index));
        }
    }

    private void submitTyped() {
        AnswerResult r = engine.answerText(typed.getText());
        if (r.outcome() != AnswerResult.Outcome.IGNORED) {
            typed.setText("");
        }
        react(r, typed);
    }

    private void react(AnswerResult result, JComponent source) {
        if (result.outcome() == AnswerResult.Outcome.WRONG) {
            Color old = source.getBackground();
            source.setBackground(Theme.RED.darker());
            Timer t = new Timer(220, e -> source.setBackground(old));
            t.setRepeats(false);
            t.start();
        }
    }

    private void hearTarget() {
        GameEngine.Letter target = engine.target();
        if (target != null && engine.phase() == GameEngine.Phase.RUNNING) {
            player.playKey(target.fidel().soundKey());
        }
    }

    private void showMode(String mode) {
        ((CardLayout) answerCards.getLayout()).show(answerCards, mode);
        focusAnswer();
    }

    private void focusAnswer() {
        if (typeMode.isSelected()) {
            typed.requestFocusInWindow();
        } else {
            requestFocusInWindow();
        }
    }
}
