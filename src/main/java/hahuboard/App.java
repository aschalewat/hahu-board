package hahuboard;

import hahuboard.ui.MainFrame;
import hahuboard.ui.Theme;
import javax.swing.SwingUtilities;

/** Entry point: {@code java -jar HahuBoard.jar}. */
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            new MainFrame().setVisible(true);
        });
    }
}
