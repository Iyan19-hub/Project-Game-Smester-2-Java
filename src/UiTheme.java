import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.HashMap;
import java.util.Map;

/** Shared visual language for every screen. No game-state logic is stored here. */
public final class UiTheme {
    public static final Color INK = new Color(15, 10, 18);
    public static final Color PANEL = new Color(31, 20, 24, 235);
    public static final Color PANEL_DARK = new Color(12, 14, 24, 225);
    public static final Color WOOD = new Color(116, 49, 31);
    public static final Color COPPER = new Color(224, 115, 54);
    public static final Color GOLD = new Color(255, 211, 79);
    public static final Color CREAM = new Color(255, 243, 208);
    public static final Color MUTED = new Color(201, 205, 214);
    public static final Color WATER = new Color(57, 176, 213);
    public static final Color SUCCESS = new Color(93, 215, 129);
    public static final Color DANGER = new Color(244, 92, 82);

    private static final Map<String, Font> UI_FONT_CACHE = new HashMap<>();
    private static final Map<String, Font> STRONG_FONT_CACHE = new HashMap<>();
    private static final Map<String, Font> DISPLAY_FONT_CACHE = new HashMap<>();

    private UiTheme() {
    }

    /** Chakra Petch Regular/SemiBold for all ordinary UI content. */
    public static Font font(int style, int size) {
        int safeSize = Math.max(10, size);
        String key = style + ":" + safeSize;
        return UI_FONT_CACHE.computeIfAbsent(key, ignored -> {
            Font base = (style & Font.BOLD) != 0
                    ? GameFontManager.uiSemiBold(safeSize)
                    : GameFontManager.uiRegular(safeSize);
            if ((style & Font.ITALIC) != 0) return base.deriveFont(Font.ITALIC, safeSize);
            return base;
        });
    }

    /** Chakra Petch Bold for panel headings, buttons, and strong instructions. */
    public static Font strongFont(int size) {
        int safeSize = Math.max(10, size);
        String key = String.valueOf(safeSize);
        return STRONG_FONT_CACHE.computeIfAbsent(key,
                ignored -> GameFontManager.uiBold(safeSize));
    }

    /** Rowdies Bold for the game logo and major screen headings. */
    public static Font displayFont(int style, int size) {
        int safeSize = Math.max(10, size);
        String key = style + ":" + safeSize;
        return DISPLAY_FONT_CACHE.computeIfAbsent(key,
                ignored -> GameFontManager.displayBold(safeSize));
    }

    public static String displayFontFamily() {
        return GameFontManager.displayFamily();
    }

    public static String uiFontFamily() {
        return GameFontManager.uiFamily();
    }

    public static int uiScale(GamePanel panel, int value) {
        double scale = Math.min(panel.SCREEN_WIDTH / 1920.0, panel.SCREEN_HEIGHT / 1080.0);
        scale = Math.max(0.72, Math.min(1.25, scale));
        return Math.max(1, (int) Math.round(value * scale));
    }

    public static void drawPanel(Graphics2D g2, int x, int y, int width, int height, int radius) {
        g2.setColor(new Color(0, 0, 0, 115));
        g2.fillRoundRect(x + 7, y + 9, width, height, radius, radius);

        GradientPaint paint = new GradientPaint(x, y, new Color(64, 34, 34, 242),
                x, y + height, new Color(23, 18, 28, 244));
        g2.setPaint(paint);
        g2.fillRoundRect(x, y, width, height, radius, radius);

        g2.setStroke(new BasicStroke(2.5f));
        g2.setColor(new Color(255, 168, 75, 190));
        g2.drawRoundRect(x, y, width, height, radius, radius);
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(new Color(255, 255, 255, 28));
        g2.drawRoundRect(x + 6, y + 6, width - 12, height - 12,
                Math.max(6, radius - 4), Math.max(6, radius - 4));
    }

    public static void drawGlassPanel(Graphics2D g2, int x, int y, int width, int height, int radius) {
        g2.setColor(new Color(2, 12, 24, 185));
        g2.fillRoundRect(x, y, width, height, radius, radius);
        g2.setStroke(new BasicStroke(1.5f));
        g2.setColor(new Color(164, 226, 255, 95));
        g2.drawRoundRect(x, y, width, height, radius, radius);
    }

    public static void drawPill(Graphics2D g2, int x, int y, int width, int height, Color accent) {
        g2.setColor(new Color(0, 0, 0, 128));
        g2.fillRoundRect(x + 3, y + 4, width, height, height, height);
        g2.setPaint(new GradientPaint(x, y, new Color(27, 22, 29, 230),
                x, y + height, new Color(8, 13, 22, 230)));
        g2.fillRoundRect(x, y, width, height, height, height);
        g2.setColor(withAlpha(accent, 185));
        g2.setStroke(new BasicStroke(1.6f));
        g2.drawRoundRect(x, y, width, height, height, height);
    }

    public static void drawKeyCap(Graphics2D g2, String key, int x, int y, int width, int height) {
        g2.setColor(new Color(0, 0, 0, 105));
        g2.fillRoundRect(x + 2, y + 3, width, height, 9, 9);
        g2.setPaint(new GradientPaint(x, y, new Color(248, 229, 189),
                x, y + height, new Color(191, 149, 87)));
        g2.fillRoundRect(x, y, width, height, 9, 9);
        g2.setColor(new Color(93, 42, 25));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(x, y, width, height, 9, 9);
        g2.setFont(strongFont(Math.max(11, height - 12)));
        FontMetrics metrics = g2.getFontMetrics();
        UiText.drawString(g2, key, x + (width - UiText.stringWidth(g2, key)) / 2,
                y + (height - metrics.getHeight()) / 2 + metrics.getAscent());
    }

    public static void drawCentered(Graphics2D g2, String text, int centerX, int baselineY) {
        FontMetrics metrics = g2.getFontMetrics();
        UiText.drawString(g2, text, centerX - UiText.stringWidth(g2, text) / 2, baselineY);
    }

    public static void drawVignette(Graphics2D g2, int width, int height) {
        Paint oldPaint = g2.getPaint();
        Composite oldComposite = g2.getComposite();
        float radius = Math.max(width, height) * 0.72f;
        RadialGradientPaint vignette = new RadialGradientPaint(
                new Point(width / 2, height / 2), radius,
                new float[]{0f, 0.62f, 1f},
                new Color[]{new Color(0, 0, 0, 0), new Color(0, 0, 0, 18), new Color(0, 0, 0, 175)});
        g2.setPaint(vignette);
        g2.fillRect(0, 0, width, height);
        g2.setPaint(oldPaint);
        g2.setComposite(oldComposite);
    }

    public static Shape roundedClip(int x, int y, int width, int height, int radius) {
        return new RoundRectangle2D.Float(x, y, width, height, radius, radius);
    }

    public static Color withAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(),
                Math.max(0, Math.min(255, alpha)));
    }
}
