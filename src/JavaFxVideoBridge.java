import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * JavaFX media bridge for a Swing game.
 *
 * <p>The game model remains independent from JavaFX. JavaFX is discovered at
 * runtime so the project can still compile with a normal JDK. When JavaFX is
 * present, this bridge plays MP4 files through MediaPlayer/MediaView. Video
 * assets are resolved from either the project directory or the application
 * classpath; classpath/JAR resources are copied to a temporary MP4 because
 * JavaFX Media requires a normal file/HTTP URI.</p>
 */
public final class JavaFxVideoBridge implements AutoCloseable {
    private final JComponent component;
    private final boolean available;
    private final List<Path> temporaryVideos = new ArrayList<>();

    private volatile Object mediaPlayer;
    private final AtomicLong playbackGeneration = new AtomicLong();
    private volatile String status;
    private int width;
    private int height;

    private JavaFxVideoBridge(JComponent component, boolean available,
                              int width, int height, String status) {
        this.component = component;
        this.available = available;
        this.width = width;
        this.height = height;
        this.status = status;
    }

    public static JavaFxVideoBridge create(int width, int height) {
        try {
            Class<?> panelClass = Class.forName("javafx.embed.swing.JFXPanel");
            Object instance = panelClass.getConstructor().newInstance();
            if (instance instanceof JComponent) {
                JComponent panel = (JComponent) instance;
                panel.setBackground(Color.BLACK);
                panel.setOpaque(true);
                String status = "JavaFX media siap";
                System.out.println("[Video] " + status);
                return new JavaFxVideoBridge(panel, true, width, height, status);
            }
        } catch (Throwable exception) {
            String status = "JavaFX tidak tersedia: " + rootMessage(exception);
            System.err.println("[Video] " + status);
        }

        JPanel fallback = new JPanel() {
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g2 = (Graphics2D) graphics.create();
                g2.setPaint(new GradientPaint(0, 0, new Color(14, 42, 72),
                        0, getHeight(), new Color(4, 14, 28)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        fallback.setOpaque(true);
        return new JavaFxVideoBridge(
                fallback,
                false,
                width,
                height,
                "JavaFX tidak tersedia; menggunakan background statis"
        );
    }

    public JComponent getComponent() {
        return component;
    }

    public boolean isAvailable() {
        return available;
    }

    public String getStatus() {
        return status;
    }

    /** Shows or hides the JavaFX background layer immediately on the Swing side. */
    public void setLayerVisible(boolean visible) {
        Runnable action = () -> component.setVisible(visible);
        if (SwingUtilities.isEventDispatchThread()) action.run();
        else SwingUtilities.invokeLater(action);
    }

    public void resize(int width, int height) {
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
    }

    /** Plays one video and invokes {@code onFinished} after completion/error. */
    public boolean playOnce(String videoPath, Runnable onFinished) {
        return play(videoPath, false, 0.0, onFinished);
    }

    /** Plays from the beginning, then loops from {@code loopStartSeconds}. */
    public boolean playLoop(String videoPath, double loopStartSeconds) {
        return play(videoPath, true, Math.max(0.0, loopStartSeconds), null);
    }

    private boolean play(String videoPath, boolean loop, double loopStartSeconds,
                         Runnable onFinished) {
        if (!available) {
            invokeOnSwing(onFinished);
            return false;
        }

        Path video;
        try {
            video = resolveVideo(videoPath);
        } catch (IOException exception) {
            status = "Gagal menyiapkan video " + videoPath + ": " + exception.getMessage();
            System.err.println("[Video] " + status);
            invokeOnSwing(onFinished);
            return false;
        }

        if (video == null || !Files.isRegularFile(video)) {
            status = "Video tidak ditemukan: " + videoPath;
            System.err.println("[Video] " + status);
            invokeOnSwing(onFinished);
            return false;
        }

        final URI mediaUri = video.toUri();
        final long requestGeneration = playbackGeneration.incrementAndGet();
        status = "Memuat " + video.getFileName();
        System.out.println("[Video] " + status + " dari " + mediaUri);

        runLater(() -> {
            if (requestGeneration != playbackGeneration.get()) return;
            try {
                stopInternal();
                if (requestGeneration != playbackGeneration.get()) return;

                Class<?> mediaClass = Class.forName("javafx.scene.media.Media");
                Class<?> playerClass = Class.forName("javafx.scene.media.MediaPlayer");
                Class<?> viewClass = Class.forName("javafx.scene.media.MediaView");
                Class<?> paneClass = Class.forName("javafx.scene.layout.StackPane");
                Class<?> parentClass = Class.forName("javafx.scene.Parent");
                Class<?> sceneClass = Class.forName("javafx.scene.Scene");
                Class<?> durationClass = Class.forName("javafx.util.Duration");

                Object media = mediaClass.getConstructor(String.class)
                        .newInstance(mediaUri.toString());
                Object player = playerClass.getConstructor(mediaClass).newInstance(media);
                Object view = viewClass.getConstructor(playerClass).newInstance(player);

                viewClass.getMethod("setFitWidth", double.class)
                        .invoke(view, (double) width);
                viewClass.getMethod("setFitHeight", double.class)
                        .invoke(view, (double) height);
                viewClass.getMethod("setPreserveRatio", boolean.class)
                        .invoke(view, false);

                Object root = paneClass.getConstructor().newInstance();
                Object children = paneClass.getMethod("getChildren").invoke(root);
                Method add = children.getClass().getMethod("add", Object.class);
                add.invoke(children, view);

                Object scene = sceneClass
                        .getConstructor(parentClass, double.class, double.class)
                        .newInstance(root, (double) width, (double) height);
                component.getClass().getMethod("setScene", sceneClass)
                        .invoke(component, scene);

                Runnable errorHandler = () -> {
                    status = "JavaFX gagal memutar " + video.getFileName();
                    try {
                        Object error = playerClass.getMethod("getError").invoke(player);
                        if (error != null) status += ": " + error;
                    } catch (Throwable ignored) {
                    }
                    System.err.println("[Video] " + status);
                    stopInternal();
                    invokeOnSwing(onFinished);
                };
                playerClass.getMethod("setOnError", Runnable.class)
                        .invoke(player, errorHandler);

                if (loop) {
                    Object loopStart = durationClass.getMethod("seconds", double.class)
                            .invoke(null, loopStartSeconds);
                    Runnable replay = () -> {
                        try {
                            playerClass.getMethod("seek", durationClass)
                                    .invoke(player, loopStart);
                            playerClass.getMethod("play").invoke(player);
                        } catch (Throwable exception) {
                            System.err.println("[Video] Gagal mengulang video: "
                                    + rootMessage(exception));
                        }
                    };
                    playerClass.getMethod("setOnEndOfMedia", Runnable.class)
                            .invoke(player, replay);
                } else {
                    Runnable complete = () -> {
                        stopInternal();
                        invokeOnSwing(onFinished);
                    };
                    playerClass.getMethod("setOnEndOfMedia", Runnable.class)
                            .invoke(player, complete);
                }

                playerClass.getMethod("setMute", boolean.class).invoke(player, true);
                playerClass.getMethod("play").invoke(player);
                mediaPlayer = player;
                status = "Memutar " + video.getFileName();
                System.out.println("[Video] " + status);
            } catch (Throwable exception) {
                status = "Video dinonaktifkan: " + rootMessage(exception);
                System.err.println("[Video] " + status);
                stopInternal();
                invokeOnSwing(onFinished);
            }
        });
        return true;
    }

    public void stop() {
        playbackGeneration.incrementAndGet();
        if (!available) return;
        runLater(this::stopInternal);
    }

    private void stopInternal() {
        Object player = mediaPlayer;
        mediaPlayer = null;
        if (player != null) {
            try {
                player.getClass().getMethod("stop").invoke(player);
            } catch (Throwable ignored) {
            }
            try {
                player.getClass().getMethod("dispose").invoke(player);
            } catch (Throwable ignored) {
            }
        }

        if (available) {
            try {
                Class<?> sceneClass = Class.forName("javafx.scene.Scene");
                component.getClass().getMethod("setScene", sceneClass)
                        .invoke(component, new Object[]{null});
            } catch (Throwable ignored) {
            }
        }
    }

    private Path resolveVideo(String requestedPath) throws IOException {
        if (requestedPath == null || requestedPath.isBlank()) return null;

        String normalized = normalizeResourcePath(requestedPath);
        Path direct = AssetLoader.findFile(normalized);
        if (direct != null) return direct.toAbsolutePath().normalize();

        URL resourceUrl = AssetLoader.findClasspathUrl(normalized);
        if (resourceUrl != null && "file".equalsIgnoreCase(resourceUrl.getProtocol())) {
            try {
                return Paths.get(resourceUrl.toURI()).toAbsolutePath().normalize();
            } catch (Exception ignored) {
                // Fall through to stream extraction.
            }
        }

        try (InputStream stream = AssetLoader.open(normalized)) {
            if (stream == null) return null;
            String suffix = normalized.toLowerCase().endsWith(".mp4") ? ".mp4" : ".media";
            Path temp = Files.createTempFile("arcane-angler-video-", suffix);
            Files.copy(stream, temp, StandardCopyOption.REPLACE_EXISTING);
            temp.toFile().deleteOnExit();
            synchronized (temporaryVideos) {
                temporaryVideos.add(temp);
            }
            return temp;
        }
    }

    private static String normalizeResourcePath(String path) {
        String value = path.replace('\\', '/').trim();
        while (value.startsWith("/")) value = value.substring(1);
        if (value.startsWith("res/")) value = value.substring(4);
        return value;
    }

    private static void runLater(Runnable runnable) {
        try {
            Class<?> platformClass = Class.forName("javafx.application.Platform");
            platformClass.getMethod("runLater", Runnable.class).invoke(null, runnable);
        } catch (Throwable exception) {
            System.err.println("[Video] JavaFX Platform gagal: " + rootMessage(exception));
        }
    }

    private static void invokeOnSwing(Runnable runnable) {
        if (runnable == null) return;
        if (SwingUtilities.isEventDispatchThread()) runnable.run();
        else SwingUtilities.invokeLater(runnable);
    }

    private static String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        String message = current.getMessage();
        return current.getClass().getSimpleName()
                + (message == null || message.isBlank() ? "" : ": " + message);
    }

    @Override
    public void close() {
        stop();
        synchronized (temporaryVideos) {
            for (Path temp : temporaryVideos) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ignored) {
                }
            }
            temporaryVideos.clear();
        }
    }
}
