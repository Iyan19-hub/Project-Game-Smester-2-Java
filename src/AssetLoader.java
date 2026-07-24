import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/** Centralized asset loading for both IntelliJ classpaths and extracted builds. */
public final class AssetLoader {
    private AssetLoader() {
    }

    public static BufferedImage loadBufferedImage(String path) {
        try (InputStream stream = open(path)) {
            if (stream == null) return null;
            return ImageIO.read(stream);
        } catch (IOException exception) {
            System.err.println("[AssetLoader] Gagal membaca " + path + ": " + exception.getMessage());
            return null;
        }
    }

    public static Image loadImage(String path) {
        BufferedImage bufferedImage = loadBufferedImage(path);
        if (bufferedImage != null) return bufferedImage;

        URL url = findClasspathUrl(path);
        if (url != null) return new ImageIcon(url).getImage();

        Path file = findFile(path);
        return file == null ? null : new ImageIcon(file.toAbsolutePath().toString()).getImage();
    }

    public static InputStream open(String path) throws IOException {
        String normalized = normalize(path);
        InputStream classpathStream = AssetLoader.class.getResourceAsStream("/" + normalized);
        if (classpathStream != null) return classpathStream;

        Path file = findFile(normalized);
        return file == null ? null : Files.newInputStream(file);
    }

    public static URL findClasspathUrl(String path) {
        return AssetLoader.class.getResource("/" + normalize(path));
    }

    public static Path findFile(String path) {
        String normalized = normalize(path);
        List<Path> candidates = new ArrayList<>();
        Path cwd = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();

        candidates.add(cwd.resolve(normalized));
        candidates.add(cwd.resolve("res").resolve(normalized));
        candidates.add(cwd.resolve("src").resolve("main").resolve("resources").resolve(normalized));
        candidates.add(cwd.resolve("..").resolve(normalized));
        candidates.add(cwd.resolve("..").resolve("res").resolve(normalized));

        for (Path candidate : candidates) {
            Path normalizedCandidate = candidate.normalize();
            if (Files.isRegularFile(normalizedCandidate)) return normalizedCandidate;
        }
        return null;
    }

    public static BufferedImage requireBufferedImage(String path) {
        BufferedImage image = loadBufferedImage(path);
        if (image == null) {
            throw new IllegalStateException("Aset tidak ditemukan: " + path
                    + ". Pastikan folder res ditandai sebagai Resources Root di IntelliJ.");
        }
        return image;
    }

    private static String normalize(String path) {
        if (path == null) return "";
        String value = path.replace('\\', '/').trim();
        while (value.startsWith("/")) value = value.substring(1);
        if (value.startsWith("res/")) value = value.substring(4);
        return value;
    }
}
