import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Entry point that preserves the original default package and game model.
 * JavaFX is used only for the opening and looping menu videos.
 */
public final class Main {
    private static JFrame gameWindow;
    private static GamePanel activeGamePanel;
    private static JavaFxVideoBridge videoBridge;
    private static boolean gameStarted;
    private static KeyEventDispatcher openingSkipDispatcher;

    private Main() {
    }

    public static void main(String[] args) {
        GameFontManager.initialize();
        SwingUtilities.invokeLater(() -> launchMainGame(args));
    }

    private static void launchMainGame(String[] args) {
        if (gameWindow != null) {
            gameWindow.toFront();
            return;
        }

        boolean windowed = containsArg(args, "--windowed");
        boolean skipOpening = containsArg(args, "--skip-opening");
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int width = windowed ? Math.min(1280, screen.width) : screen.width;
        int height = windowed ? Math.min(720, screen.height) : screen.height;

        gameWindow = new JFrame("Arcane Angler - Traditional Boat Fishing TRPL");
        gameWindow.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        gameWindow.setResizable(windowed);
        gameWindow.setUndecorated(!windowed);
        gameWindow.setBackground(Color.BLACK);

        JLayeredPane layeredPane = new JLayeredPane();
        layeredPane.setPreferredSize(new Dimension(width, height));
        layeredPane.setFocusable(true);

        videoBridge = JavaFxVideoBridge.create(width, height);
        JComponent backgroundLayer = videoBridge.getComponent();
        backgroundLayer.setBounds(0, 0, width, height);
        layeredPane.add(backgroundLayer, JLayeredPane.DEFAULT_LAYER);

        activeGamePanel = new GamePanel(width, height);
        activeGamePanel.setBounds(0, 0, width, height);
        activeGamePanel.setVisible(false);
        layeredPane.add(activeGamePanel, JLayeredPane.PALETTE_LAYER);

        gameWindow.setContentPane(layeredPane);
        gameWindow.pack();
        gameWindow.setLocationRelativeTo(null);

        gameWindow.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                shutdown();
            }
        });

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            GamePanel panel = activeGamePanel;
            if (panel != null) panel.saveGame();
        }, "SaveOnExit"));

        if (!windowed) {
            GraphicsDevice device = GraphicsEnvironment
                    .getLocalGraphicsEnvironment()
                    .getDefaultScreenDevice();
            device.setFullScreenWindow(gameWindow);
        } else {
            gameWindow.setVisible(true);
        }

        if (!skipOpening && videoBridge.isAvailable()) {
            installOpeningSkipHandler();
            boolean started = videoBridge.playOnce(
                    "video_opening.mp4",
                    Main::finishOpening
            );
            if (!started) finishOpening();
        } else {
            finishOpening();
        }
    }

    private static void installOpeningSkipHandler() {
        openingSkipDispatcher = event -> {
            if (!gameStarted && event.getID() == KeyEvent.KEY_PRESSED) {
                videoBridge.stop();
                finishOpening();
                return true;
            }
            return false;
        };
        KeyboardFocusManager.getCurrentKeyboardFocusManager()
                .addKeyEventDispatcher(openingSkipDispatcher);
        gameWindow.requestFocus();
    }

    private static void removeOpeningSkipHandler() {
        KeyEventDispatcher dispatcher = openingSkipDispatcher;
        openingSkipDispatcher = null;
        if (dispatcher != null) {
            KeyboardFocusManager.getCurrentKeyboardFocusManager()
                    .removeKeyEventDispatcher(dispatcher);
        }
    }

    private static void finishOpening() {
        SwingUtilities.invokeLater(() -> {
            if (gameStarted || activeGamePanel == null) return;
            gameStarted = true;
            removeOpeningSkipHandler();

            activeGamePanel.setVisible(true);
            activeGamePanel.setMenuVideoBridge(videoBridge);
            activeGamePanel.startGameThread();
            activeGamePanel.requestGameFocus();
        });
    }

    private static boolean containsArg(String[] args, String expected) {
        if (args == null) return false;
        for (String arg : args) {
            if (expected.equalsIgnoreCase(arg)) return true;
        }
        return false;
    }

    static void shutdown() {
        removeOpeningSkipHandler();
        GamePanel panel = activeGamePanel;
        if (panel != null) {
            panel.saveGame();
            panel.stopGameThread();
            panel.shutdownAudio();
        }
        if (videoBridge != null) videoBridge.close();
        if (gameWindow != null) gameWindow.dispose();
        System.exit(0);
    }
}
