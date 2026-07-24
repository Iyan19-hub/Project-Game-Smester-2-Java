import java.awt.*;

final class RenderSupport {
    private RenderSupport() {}

    static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    static void drawShadowText(Graphics2D g2, String text, int x, int y, Color main, Color shadow) {
        g2.setColor(shadow);
        UiText.drawString(g2, text, x + 3, y + 3);
        g2.setColor(main);
        UiText.drawString(g2, text, x, y);
    }

    static String fitText(Graphics2D g2, String text, int maxWidth) {
        if (text == null || text.isEmpty() || maxWidth <= 0) return "";
        FontMetrics metrics = g2.getFontMetrics();
        if (UiText.stringWidth(g2, text) <= maxWidth) return text;
        String ellipsis = "…";
        int low = 0;
        int high = text.length();
        while (low < high) {
            int mid = (low + high + 1) / 2;
            String candidate = text.substring(0, mid).trim() + ellipsis;
            if (UiText.stringWidth(g2, candidate) <= maxWidth) low = mid;
            else high = mid - 1;
        }
        return text.substring(0, Math.max(0, low)).trim() + ellipsis;
    }

    static void drawWrappedString(Graphics2D g2, String text, int x, int y, int maxWidth) {
        if (text == null || text.isBlank()) return;
        FontMetrics metrics = g2.getFontMetrics();
        int currentY = y;
        StringBuilder line = new StringBuilder();
        for (String word : text.trim().split("\\s+")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (UiText.stringWidth(g2, candidate) > maxWidth && line.length() > 0) {
                UiText.drawString(g2, line.toString(), x, currentY);
                currentY += metrics.getHeight();
                line.setLength(0);
                line.append(word);
            } else {
                line.setLength(0);
                line.append(candidate);
            }
        }
        if (line.length() > 0) UiText.drawString(g2, line.toString(), x, currentY);
    }

    static void drawWrappedStringLimited(Graphics2D g2, String text, int x, int y,
                                         int maxWidth, int maxLines) {
        if (text == null || text.isBlank() || maxLines <= 0) return;
        FontMetrics metrics = g2.getFontMetrics();
        String[] words = text.trim().split("\\s+");
        int wordIndex = 0;
        for (int lineIndex = 0; lineIndex < maxLines && wordIndex < words.length; lineIndex++) {
            StringBuilder line = new StringBuilder();
            while (wordIndex < words.length) {
                String candidate = line.length() == 0 ? words[wordIndex] : line + " " + words[wordIndex];
                if (UiText.stringWidth(g2, candidate) > maxWidth && line.length() > 0) break;
                line.setLength(0);
                line.append(candidate);
                wordIndex++;
            }
            String output = line.toString();
            if (lineIndex == maxLines - 1 && wordIndex < words.length) {
                StringBuilder remainder = new StringBuilder(output);
                while (wordIndex < words.length) remainder.append(' ').append(words[wordIndex++]);
                output = fitText(g2, remainder.toString(), maxWidth);
            }
            UiText.drawString(g2, output, x, y + lineIndex * metrics.getHeight());
        }
    }

    static void drawImageCover(Graphics2D g2, Image image, int x, int y, int width, int height) {
        if (image == null || width <= 0 || height <= 0) return;
        int imageW = image.getWidth(null);
        int imageH = image.getHeight(null);
        if (imageW <= 0 || imageH <= 0) return;
        double scale = Math.max(width / (double) imageW, height / (double) imageH);
        int drawW = Math.max(1, (int) Math.ceil(imageW * scale));
        int drawH = Math.max(1, (int) Math.ceil(imageH * scale));
        g2.drawImage(image, x + (width - drawW) / 2, y + (height - drawH) / 2, drawW, drawH, null);
    }

    static void drawImageContain(Graphics2D g2, Image image, int x, int y, int width, int height) {
        if (image == null || width <= 0 || height <= 0) return;
        int imageW = image.getWidth(null);
        int imageH = image.getHeight(null);
        if (imageW <= 0 || imageH <= 0) return;
        double scale = Math.min(width / (double) imageW, height / (double) imageH);
        int drawW = Math.max(1, (int) Math.round(imageW * scale));
        int drawH = Math.max(1, (int) Math.round(imageH * scale));
        g2.drawImage(image, x + (width - drawW) / 2, y + (height - drawH) / 2, drawW, drawH, null);
    }

    static Color rarityColor(String rarity) {
        if ("Rare".equals(rarity)) return new Color(78, 152, 255);
        if ("Legendary".equals(rarity)) return new Color(255, 162, 22);
        return new Color(108, 198, 108);
    }
}
