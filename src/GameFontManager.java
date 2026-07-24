import javax.swing.*;
import javax.swing.plaf.FontUIResource;
import java.awt.*;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Central font bootstrapper for the complete Arcane Angler UI.
 *
 * Resolution order:
 * 1. Font already installed in the operating system.
 * 2. Font file cached in runtime-fonts/ beside the game.
 * 3. Font file downloaded once from the official Google Fonts repository.
 * 4. Safe Java logical-font fallback when offline.
 */
final class GameFontManager {
    private enum Face {
        ROWDIES_BOLD,
        CHAKRA_REGULAR,
        CHAKRA_SEMIBOLD,
        CHAKRA_BOLD
    }

    private record FontSpec(Face face, String family, String fileName, String sourceUrl) {}

    private static final FontSpec[] SPECS = {
            new FontSpec(Face.ROWDIES_BOLD, "Rowdies", "Rowdies-Bold.ttf",
                    "https://raw.githubusercontent.com/google/fonts/main/ofl/rowdies/Rowdies-Bold.ttf"),
            new FontSpec(Face.CHAKRA_REGULAR, "Chakra Petch", "ChakraPetch-Regular.ttf",
                    "https://raw.githubusercontent.com/google/fonts/main/ofl/chakrapetch/ChakraPetch-Regular.ttf"),
            new FontSpec(Face.CHAKRA_SEMIBOLD, "Chakra Petch", "ChakraPetch-SemiBold.ttf",
                    "https://raw.githubusercontent.com/google/fonts/main/ofl/chakrapetch/ChakraPetch-SemiBold.ttf"),
            new FontSpec(Face.CHAKRA_BOLD, "Chakra Petch", "ChakraPetch-Bold.ttf",
                    "https://raw.githubusercontent.com/google/fonts/main/ofl/chakrapetch/ChakraPetch-Bold.ttf")
    };

    private static final Map<Face, Font> BASE_FONTS = new EnumMap<>(Face.class);
    private static volatile boolean initialized;

    private GameFontManager() {}

    static synchronized void initialize() {
        if (initialized) return;

        Set<String> installedFamilies = installedFamilies();
        registerInstalledFamilies(installedFamilies);
        loadLocalFontFiles();

        if (!allFacesReady() && shouldDownloadFonts()) {
            downloadAndRegisterMissingFonts();
        }

        installFallbacks();
        applySwingDefaults();
        initialized = true;

        System.out.println("[Typography] display=" + displayBold(14).getFontName()
                + ", regular=" + uiRegular(14).getFontName()
                + ", semibold=" + uiSemiBold(14).getFontName()
                + ", bold=" + uiBold(14).getFontName());
    }

    static Font displayBold(float size) {
        ensureInitialized();
        return BASE_FONTS.get(Face.ROWDIES_BOLD).deriveFont(Font.PLAIN, Math.max(10f, size));
    }

    static Font uiRegular(float size) {
        ensureInitialized();
        return BASE_FONTS.get(Face.CHAKRA_REGULAR).deriveFont(Font.PLAIN, Math.max(10f, size));
    }

    static Font uiSemiBold(float size) {
        ensureInitialized();
        return BASE_FONTS.get(Face.CHAKRA_SEMIBOLD).deriveFont(Font.PLAIN, Math.max(10f, size));
    }

    static Font uiBold(float size) {
        ensureInitialized();
        return BASE_FONTS.get(Face.CHAKRA_BOLD).deriveFont(Font.PLAIN, Math.max(10f, size));
    }

    static String displayFamily() {
        return displayBold(12).getFamily();
    }

    static String uiFamily() {
        return uiRegular(12).getFamily();
    }

    private static void ensureInitialized() {
        if (!initialized) initialize();
    }

    private static Set<String> installedFamilies() {
        Set<String> families = new HashSet<>();
        if (GraphicsEnvironment.isHeadless()) return families;
        for (String name : GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getAvailableFontFamilyNames(Locale.ROOT)) {
            families.add(name.toLowerCase(Locale.ROOT));
        }
        return families;
    }

    private static void registerInstalledFamilies(Set<String> installedFamilies) {
        if (installedFamilies.contains("rowdies")) {
            BASE_FONTS.put(Face.ROWDIES_BOLD, new Font("Rowdies", Font.BOLD, 14));
        }
        if (installedFamilies.contains("chakra petch")) {
            BASE_FONTS.put(Face.CHAKRA_REGULAR, new Font("Chakra Petch", Font.PLAIN, 14));
            BASE_FONTS.put(Face.CHAKRA_SEMIBOLD, new Font("Chakra Petch", Font.BOLD, 14));
            BASE_FONTS.put(Face.CHAKRA_BOLD, new Font("Chakra Petch", Font.BOLD, 14));
        }
    }

    private static void loadLocalFontFiles() {
        for (FontSpec spec : SPECS) {
            if (BASE_FONTS.containsKey(spec.face())) continue;
            for (Path directory : fontDirectories()) {
                Path file = directory.resolve(spec.fileName());
                if (registerFile(spec.face(), file)) break;
            }
        }
    }

    private static Path[] fontDirectories() {
        String appData = System.getenv("LOCALAPPDATA");
        Path userCache = appData == null || appData.isBlank()
                ? Path.of(System.getProperty("user.home", "."), ".arcane-angler", "fonts")
                : Path.of(appData, "ArcaneAngler", "fonts");
        return new Path[]{
                Path.of("runtime-fonts"),
                Path.of("fonts"),
                Path.of("res", "fonts"),
                userCache
        };
    }

    private static boolean registerFile(Face face, Path file) {
        if (!Files.isRegularFile(file)) return false;
        try (InputStream input = new BufferedInputStream(Files.newInputStream(file))) {
            Font loaded = Font.createFont(Font.TRUETYPE_FONT, input);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(loaded);
            BASE_FONTS.put(face, loaded);
            return true;
        } catch (FontFormatException | IOException | RuntimeException exception) {
            System.err.println("[Typography] Gagal memuat " + file + ": " + exception.getMessage());
            return false;
        }
    }

    private static boolean shouldDownloadFonts() {
        if (GraphicsEnvironment.isHeadless()) return false;
        return !"false".equalsIgnoreCase(System.getProperty("arcaneangler.font.download", "true"));
    }

    private static void downloadAndRegisterMissingFonts() {
        Path cacheDirectory = fontDirectories()[0];
        try {
            Files.createDirectories(cacheDirectory);
        } catch (IOException exception) {
            System.err.println("[Typography] Folder cache font tidak dapat dibuat: " + exception.getMessage());
            return;
        }

        ExecutorService executor = Executors.newFixedThreadPool(4, runnable -> {
            Thread thread = new Thread(runnable, "FontDownload");
            thread.setDaemon(true);
            return thread;
        });
        Map<FontSpec, Future<Boolean>> downloads = new LinkedHashMap<>();
        try {
            for (FontSpec spec : SPECS) {
                if (BASE_FONTS.containsKey(spec.face())) continue;
                Path target = cacheDirectory.resolve(spec.fileName());
                downloads.put(spec, executor.submit(() -> downloadFont(spec.sourceUrl(), target)));
            }
            executor.shutdown();
            executor.awaitTermination(9, TimeUnit.SECONDS);

            for (Map.Entry<FontSpec, Future<Boolean>> entry : downloads.entrySet()) {
                FontSpec spec = entry.getKey();
                Path target = cacheDirectory.resolve(spec.fileName());
                try {
                    if (entry.getValue().isDone() && entry.getValue().get()) {
                        registerFile(spec.face(), target);
                    }
                } catch (Exception exception) {
                    System.err.println("[Typography] Font " + spec.fileName()
                            + " belum dapat digunakan: " + exception.getMessage());
                }
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        } finally {
            executor.shutdownNow();
        }
    }

    private static boolean downloadFont(String sourceUrl, Path target) {
        Path temporary = target.resolveSibling(target.getFileName() + ".part");
        try {
            HttpURLConnection connection = (HttpURLConnection) URI.create(sourceUrl).toURL().openConnection();
            connection.setInstanceFollowRedirects(true);
            connection.setConnectTimeout((int) Duration.ofSeconds(3).toMillis());
            connection.setReadTimeout((int) Duration.ofSeconds(7).toMillis());
            connection.setRequestProperty("User-Agent", "ArcaneAngler/10 TypographyLoader");

            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) {
                System.err.println("[Typography] Download font gagal, HTTP " + status);
                return false;
            }

            long declaredSize = connection.getContentLengthLong();
            if (declaredSize > 2_000_000L) {
                System.err.println("[Typography] File font ditolak karena terlalu besar.");
                return false;
            }

            try (InputStream input = new BufferedInputStream(connection.getInputStream())) {
                Files.copy(input, temporary, StandardCopyOption.REPLACE_EXISTING);
            }
            long actualSize = Files.size(temporary);
            if (actualSize < 10_000L || actualSize > 2_000_000L) {
                Files.deleteIfExists(temporary);
                System.err.println("[Typography] Ukuran file font tidak valid: " + actualSize);
                return false;
            }
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
            return true;
        } catch (Exception exception) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException ignored) {
                // Ignore cleanup failure.
            }
            System.err.println("[Typography] Font belum tersedia secara online: " + exception.getMessage());
            return false;
        }
    }

    private static boolean allFacesReady() {
        return BASE_FONTS.size() == Face.values().length;
    }

    private static void installFallbacks() {
        BASE_FONTS.putIfAbsent(Face.ROWDIES_BOLD, new Font("Serif", Font.BOLD, 14));
        BASE_FONTS.putIfAbsent(Face.CHAKRA_REGULAR, new Font("SansSerif", Font.PLAIN, 14));
        BASE_FONTS.putIfAbsent(Face.CHAKRA_SEMIBOLD, new Font("SansSerif", Font.BOLD, 14));
        BASE_FONTS.putIfAbsent(Face.CHAKRA_BOLD, new Font("SansSerif", Font.BOLD, 14));
    }

    private static void applySwingDefaults() {
        FontUIResource defaultFont = new FontUIResource(BASE_FONTS.get(Face.CHAKRA_REGULAR).deriveFont(14f));
        for (Object key : UIManager.getDefaults().keySet()) {
            Object value = UIManager.get(key);
            if (value instanceof FontUIResource) UIManager.put(key, defaultFont);
        }
    }
}
