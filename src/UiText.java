import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Draws UI text with per-glyph font fallback.
 *
 * Rowdies and Chakra Petch intentionally remain the primary fonts. Symbols and
 * emoji that are not present in those physical fonts are rendered with an
 * installed symbol/emoji font instead of Java's missing-glyph square.
 */
final class UiText {
    private static final String[] PRIORITY_FAMILIES = {
            "Segoe UI Symbol",
            "Noto Sans Symbols 2",
            "Noto Sans Symbols",
            "DejaVu Sans",
            "Arial Unicode MS",
            "Symbola",
            "Segoe UI Emoji",
            "Apple Color Emoji",
            "Noto Emoji",
            "Dialog",
            "SansSerif"
    };

    private static final Map<Integer, Font> FALLBACK_BASE_BY_CODE_POINT = new ConcurrentHashMap<>();
    private static volatile Font[] installedFonts;

    private UiText() {}

    static void drawString(Graphics2D graphics, String text, int x, int baselineY) {
        drawString(graphics, text, (float) x, (float) baselineY);
    }

    static void drawString(Graphics2D graphics, String text, float x, float baselineY) {
        if (graphics == null || text == null || text.isEmpty()) return;

        Font original = graphics.getFont();
        float cursor = x;
        StringBuilder run = new StringBuilder();
        Font runFont = null;

        for (int offset = 0; offset < text.length();) {
            int codePoint = text.codePointAt(offset);
            offset += Character.charCount(codePoint);

            if (isIgnoredFormattingCodePoint(codePoint)) continue;

            Font selected = selectFont(original, codePoint);
            if (runFont != null && sameFace(runFont, selected)) {
                run.appendCodePoint(codePoint);
                continue;
            }

            if (run.length() > 0) {
                cursor = drawRun(graphics, run.toString(), runFont, cursor, baselineY);
                run.setLength(0);
            }
            runFont = selected;
            run.appendCodePoint(codePoint);
        }

        if (run.length() > 0) drawRun(graphics, run.toString(), runFont, cursor, baselineY);
        graphics.setFont(original);
    }

    static int stringWidth(Graphics2D graphics, String text) {
        if (graphics == null || text == null || text.isEmpty()) return 0;
        Font original = graphics.getFont();
        FontRenderContext context = graphics.getFontRenderContext();
        double width = 0.0;
        StringBuilder run = new StringBuilder();
        Font runFont = null;

        for (int offset = 0; offset < text.length();) {
            int codePoint = text.codePointAt(offset);
            offset += Character.charCount(codePoint);

            if (isIgnoredFormattingCodePoint(codePoint)) continue;

            Font selected = selectFont(original, codePoint);
            if (runFont != null && sameFace(runFont, selected)) {
                run.appendCodePoint(codePoint);
                continue;
            }

            if (run.length() > 0) {
                width += bounds(runFont, run.toString(), context).getWidth();
                run.setLength(0);
            }
            runFont = selected;
            run.appendCodePoint(codePoint);
        }

        if (run.length() > 0) width += bounds(runFont, run.toString(), context).getWidth();
        return (int) Math.ceil(width);
    }

    static boolean canRender(String text, Font primary) {
        if (text == null || text.isEmpty()) return true;
        Font effective = primary == null ? new Font("Dialog", Font.PLAIN, 14) : primary;
        for (int offset = 0; offset < text.length();) {
            int codePoint = text.codePointAt(offset);
            offset += Character.charCount(codePoint);
            if (isIgnoredFormattingCodePoint(codePoint)) continue;
            if (!selectFont(effective, codePoint).canDisplay(codePoint)) return false;
        }
        return true;
    }

    private static float drawRun(Graphics2D graphics, String run, Font font,
                                 float x, float baselineY) {
        if (run.isEmpty()) return x;
        graphics.setFont(font);
        graphics.drawString(run, x, baselineY);
        return x + (float) bounds(font, run, graphics.getFontRenderContext()).getWidth();
    }

    private static Rectangle2D bounds(Font font, String text, FontRenderContext context) {
        return font.getStringBounds(text, context);
    }

    private static Font selectFont(Font primary, int codePoint) {
        if (primary.canDisplay(codePoint) || Character.isWhitespace(codePoint)) return primary;

        Font fallbackBase = FALLBACK_BASE_BY_CODE_POINT.computeIfAbsent(
                codePoint, UiText::findFallbackBase);
        int style = primary.getStyle();
        float size = primary.getSize2D();

        Font styled = fallbackBase.deriveFont(style, size);
        if (styled.canDisplay(codePoint)) return styled;
        Font plain = fallbackBase.deriveFont(Font.PLAIN, size);
        return plain.canDisplay(codePoint) ? plain : primary;
    }

    private static Font findFallbackBase(int codePoint) {
        Map<String, String> availableFamilies = availableFamilyLookup();
        for (String requested : PRIORITY_FAMILIES) {
            String actual = availableFamilies.get(requested.toLowerCase(Locale.ROOT));
            if (actual == null) continue;
            Font candidate = new Font(actual, Font.PLAIN, 14);
            if (candidate.canDisplay(codePoint)) return candidate;
        }

        for (Font candidate : allInstalledFonts()) {
            if (candidate.canDisplay(codePoint)) return candidate.deriveFont(Font.PLAIN, 14f);
        }

        return new Font("Dialog", Font.PLAIN, 14);
    }

    private static Map<String, String> availableFamilyLookup() {
        Map<String, String> result = new ConcurrentHashMap<>();
        if (GraphicsEnvironment.isHeadless()) return result;
        for (String family : GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getAvailableFontFamilyNames(Locale.ROOT)) {
            result.putIfAbsent(family.toLowerCase(Locale.ROOT), family);
        }
        return result;
    }

    private static Font[] allInstalledFonts() {
        Font[] cached = installedFonts;
        if (cached != null) return cached;
        synchronized (UiText.class) {
            if (installedFonts == null) {
                if (GraphicsEnvironment.isHeadless()) {
                    installedFonts = new Font[]{new Font("Dialog", Font.PLAIN, 14)};
                } else {
                    Font[] fonts = GraphicsEnvironment.getLocalGraphicsEnvironment().getAllFonts();
                    List<Font> usable = new ArrayList<>(fonts.length);
                    for (Font font : fonts) usable.add(font.deriveFont(Font.PLAIN, 14f));
                    installedFonts = usable.toArray(Font[]::new);
                }
            }
            return installedFonts;
        }
    }

    private static boolean sameFace(Font left, Font right) {
        return left.getFontName().equals(right.getFontName())
                && left.getStyle() == right.getStyle()
                && Float.compare(left.getSize2D(), right.getSize2D()) == 0;
    }

    private static boolean isIgnoredFormattingCodePoint(int codePoint) {
        return codePoint == 0x200D
                || codePoint == 0xFE0E
                || codePoint == 0xFE0F;
    }
}
