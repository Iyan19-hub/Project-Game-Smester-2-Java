import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Responsive collection journal renderer. It contains presentation only; album state remains in GamePanel. */
final class AlbumRenderer {
    private static final int ITEMS_PER_PAGE = 8;

    private AlbumRenderer() {}

    static void render(Graphics2D g2, int cx, int cy, GamePanel panel) {
        drawBackground(g2, panel);

        List<Fish> fishList = buildFishList();
        Map<String, String> origins = buildOriginMap();
        int maxPage = Math.max(0, (fishList.size() - 1) / ITEMS_PER_PAGE);
        panel.albumPage = RenderSupport.clamp(panel.albumPage, 0, maxPage);

        int margin = RenderSupport.clamp(panel.SCREEN_WIDTH / 28, 34, 68);
        int panelX = margin;
        int panelY = RenderSupport.clamp(panel.SCREEN_HEIGHT / 28, 24, 46);
        int panelW = panel.SCREEN_WIDTH - margin * 2;
        int panelH = panel.SCREEN_HEIGHT - panelY - RenderSupport.clamp(panel.SCREEN_HEIGHT / 24, 30, 48);

        drawJournalPanel(g2, panelX, panelY, panelW, panelH);

        int innerPad = RenderSupport.clamp(panelW / 45, 22, 38);
        int headerH = RenderSupport.clamp(panelH / 7, 86, 122);
        int footerH = RenderSupport.clamp(panelH / 11, 54, 76);
        drawHeader(g2, panel, fishList, panelX + innerPad, panelY + innerPad,
                panelW - innerPad * 2, headerH);

        int gridX = panelX + innerPad;
        int gridY = panelY + innerPad + headerH + RenderSupport.clamp(panelH / 55, 10, 18);
        int gridW = panelW - innerPad * 2;
        int gridH = panelH - innerPad * 2 - headerH - footerH - RenderSupport.clamp(panelH / 45, 12, 20);
        drawCards(g2, panel, fishList, origins, gridX, gridY, gridW, gridH);

        drawFooter(g2, panel, panelX + innerPad,
                panelY + panelH - innerPad - footerH,
                panelW - innerPad * 2, footerH, maxPage + 1);
    }

    private static void drawBackground(Graphics2D g2, GamePanel panel) {
        if (panel.bgAlbum != null) {
            RenderSupport.drawImageCover(g2, panel.bgAlbum, 0, 0, panel.SCREEN_WIDTH, panel.SCREEN_HEIGHT);
        } else {
            g2.setPaint(new GradientPaint(0, 0, new Color(83, 51, 31),
                    0, panel.SCREEN_HEIGHT, new Color(34, 22, 20)));
            g2.fillRect(0, 0, panel.SCREEN_WIDTH, panel.SCREEN_HEIGHT);
        }
        g2.setPaint(new GradientPaint(0, 0, new Color(22, 12, 18, 120),
                0, panel.SCREEN_HEIGHT, new Color(9, 10, 18, 195)));
        g2.fillRect(0, 0, panel.SCREEN_WIDTH, panel.SCREEN_HEIGHT);
        UiTheme.drawVignette(g2, panel.SCREEN_WIDTH, panel.SCREEN_HEIGHT);
    }

    private static void drawJournalPanel(Graphics2D g2, int x, int y, int width, int height) {
        int radius = 28;
        g2.setColor(new Color(0, 0, 0, 120));
        g2.fillRoundRect(x + 8, y + 10, width, height, radius, radius);
        g2.setPaint(new GradientPaint(x, y, new Color(38, 28, 31, 246),
                x, y + height, new Color(15, 18, 27, 248)));
        g2.fillRoundRect(x, y, width, height, radius, radius);
        g2.setStroke(new BasicStroke(2.4f));
        g2.setColor(new Color(219, 169, 83, 205));
        g2.drawRoundRect(x, y, width, height, radius, radius);
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(new Color(255, 245, 215, 28));
        g2.drawRoundRect(x + 8, y + 8, width - 16, height - 16, radius - 6, radius - 6);
    }

    private static void drawHeader(Graphics2D g2, GamePanel panel, List<Fish> fishList,
                                   int x, int y, int width, int height) {
        int unlocked = 0;
        for (Fish fish : fishList) {
            if (panel.unlockedFishNamesTable.containsKey(fish.name)) unlocked++;
        }
        int totalOwned = InventoryService.totalCount(panel);

        int titleSize = RenderSupport.clamp(height / 3, 26, 42);
        g2.setFont(UiTheme.displayFont(Font.BOLD, titleSize));
        g2.setColor(UiTheme.CREAM);
        UiText.drawString(g2, "ALBUM JURNAL IKAN", x, y + titleSize);

        g2.setFont(UiTheme.font(Font.PLAIN, RenderSupport.clamp(titleSize / 2, 13, 18)));
        g2.setColor(new Color(205, 214, 226));
        UiText.drawString(g2, "Catatan spesies yang pernah ditemukan selama perjalanan.",
                x, y + titleSize + RenderSupport.clamp(height / 4, 22, 30));

        int statsW = RenderSupport.clamp(width / 3, 280, 430);
        int statsX = x + width - statsW;
        int statGap = RenderSupport.clamp(statsW / 28, 8, 14);
        int statW = (statsW - statGap) / 2;
        drawStatCard(g2, statsX, y, statW, height - 8,
                "SPESIES DITEMUKAN", unlocked + " / " + fishList.size(), UiTheme.GOLD);
        drawStatCard(g2, statsX + statW + statGap, y, statW, height - 8,
                "IKAN DI INVENTORY", String.valueOf(totalOwned), UiTheme.WATER);

        int progressX = x;
        int progressY = y + height - RenderSupport.clamp(height / 7, 9, 14);
        int progressW = Math.max(120, statsX - x - RenderSupport.clamp(width / 35, 18, 30));
        int progressH = RenderSupport.clamp(height / 10, 8, 12);
        g2.setColor(new Color(255, 255, 255, 24));
        g2.fillRoundRect(progressX, progressY, progressW, progressH, progressH, progressH);
        int fillW = fishList.isEmpty() ? 0 : (int) Math.round(progressW * unlocked / (double) fishList.size());
        if (fillW > 0) {
            g2.setPaint(new GradientPaint(progressX, progressY, UiTheme.WATER,
                    progressX + fillW, progressY, UiTheme.GOLD));
            g2.fillRoundRect(progressX, progressY, fillW, progressH, progressH, progressH);
        }
    }

    private static void drawStatCard(Graphics2D g2, int x, int y, int width, int height,
                                     String label, String value, Color accent) {
        g2.setColor(new Color(3, 10, 20, 175));
        g2.fillRoundRect(x, y, width, height, 16, 16);
        g2.setColor(UiTheme.withAlpha(accent, 145));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(x, y, width, height, 16, 16);
        int pad = RenderSupport.clamp(width / 14, 12, 20);
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 6, 11, 14)));
        g2.setColor(new Color(198, 207, 218));
        UiText.drawString(g2, RenderSupport.fitText(g2, label, width - pad * 2), x + pad, y + height / 3);
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 3, 20, 30)));
        g2.setColor(accent);
        UiText.drawString(g2, value, x + pad, y + height - RenderSupport.clamp(height / 7, 10, 16));
    }

    private static void drawCards(Graphics2D g2, GamePanel panel, List<Fish> fishList,
                                  Map<String, String> origins,
                                  int x, int y, int width, int height) {
        int columns = 4;
        int rows = 2;
        int gapX = RenderSupport.clamp(width / 70, 12, 22);
        int gapY = RenderSupport.clamp(height / 38, 10, 18);
        int cardW = (width - gapX * (columns - 1)) / columns;
        int cardH = (height - gapY * (rows - 1)) / rows;

        int start = panel.albumPage * ITEMS_PER_PAGE;
        for (int slot = 0; slot < ITEMS_PER_PAGE; slot++) {
            int index = start + slot;
            int column = slot % columns;
            int row = slot / columns;
            int cardX = x + column * (cardW + gapX);
            int cardY = y + row * (cardH + gapY);
            if (index < fishList.size()) {
                Fish fish = fishList.get(index);
                drawFishCard(g2, panel, fish, origins.getOrDefault(fish.name, "PERAIRAN"),
                        cardX, cardY, cardW, cardH);
            } else {
                drawEmptyCard(g2, cardX, cardY, cardW, cardH);
            }
        }
    }

    private static void drawFishCard(Graphics2D g2, GamePanel panel, Fish fish, String origin,
                                     int x, int y, int width, int height) {
        boolean unlocked = panel.unlockedFishNamesTable.containsKey(fish.name);
        Color rarity = RenderSupport.rarityColor(fish.rarity);
        int radius = RenderSupport.clamp(width / 16, 14, 22);

        g2.setColor(new Color(0, 0, 0, 95));
        g2.fillRoundRect(x + 4, y + 6, width, height, radius, radius);
        g2.setPaint(new GradientPaint(x, y,
                unlocked ? new Color(38, 45, 59, 244) : new Color(27, 29, 36, 240),
                x, y + height,
                unlocked ? new Color(14, 18, 28, 248) : new Color(12, 14, 20, 248)));
        g2.fillRoundRect(x, y, width, height, radius, radius);
        g2.setStroke(new BasicStroke(unlocked ? 2.0f : 1.4f));
        g2.setColor(unlocked ? UiTheme.withAlpha(rarity, 190) : new Color(120, 125, 136, 95));
        g2.drawRoundRect(x, y, width, height, radius, radius);
        g2.setStroke(new BasicStroke(1f));

        int pad = RenderSupport.clamp(width / 18, 10, 18);
        int imageH = RenderSupport.clamp((int) Math.round(height * 0.57), 92, height - 78);
        int imageX = x + pad;
        int imageY = y + pad;
        int imageW = width - pad * 2;

        Shape previousClip = g2.getClip();
        g2.setClip(new RoundRectangle2D.Float(imageX, imageY, imageW, imageH, radius - 4, radius - 4));
        if (unlocked) {
            g2.setPaint(new GradientPaint(imageX, imageY, new Color(34, 72, 99),
                    imageX, imageY + imageH, new Color(12, 29, 47)));
            g2.fillRect(imageX, imageY, imageW, imageH);
            Image fishImage = panel.fishImages.get(fish.name);
            if (fishImage != null) {
                RenderSupport.drawImageContain(g2, fishImage,
                        imageX + pad / 2, imageY + pad / 2,
                        imageW - pad, imageH - pad);
            }
        } else {
            g2.setPaint(new GradientPaint(imageX, imageY, new Color(35, 37, 44),
                    imageX, imageY + imageH, new Color(14, 16, 22)));
            g2.fillRect(imageX, imageY, imageW, imageH);
            drawLockedPattern(g2, imageX, imageY, imageW, imageH);
        }
        g2.setClip(previousClip);

        int badgeY = imageY + RenderSupport.clamp(imageH / 12, 7, 10);
        drawBadge(g2, origin, imageX + RenderSupport.clamp(width / 32, 6, 10), badgeY,
                new Color(124, 203, 236));
        if (unlocked) {
            int rarityBadgeW = badgeWidth(g2, fish.rarity.toUpperCase());
            drawBadge(g2, fish.rarity.toUpperCase(), imageX + imageW - rarityBadgeW - 8,
                    badgeY, rarity);
        }

        int textX = x + pad;
        int infoY = imageY + imageH + RenderSupport.clamp(height / 16, 8, 14);
        if (!unlocked) {
            g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 13, 13, 18)));
            g2.setColor(new Color(164, 170, 181));
            UiText.drawString(g2, "BELUM DITEMUKAN", textX, infoY + g2.getFontMetrics().getAscent());
            g2.setFont(UiTheme.font(Font.PLAIN, RenderSupport.clamp(height / 16, 11, 14)));
            g2.setColor(new Color(118, 124, 136));
            UiText.drawString(g2, "Tangkap ikan untuk membuka catatan.", textX,
                    infoY + g2.getFontMetrics().getHeight() * 2);
            return;
        }

        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 12, 14, 20)));
        g2.setColor(UiTheme.CREAM);
        UiText.drawString(g2, RenderSupport.fitText(g2, fish.name, width - pad * 2), textX,
                infoY + g2.getFontMetrics().getAscent());

        int count = panel.playerInventoryTable.get(fish.name) == null
                ? 0 : panel.playerInventoryTable.get(fish.name);
        int detailY = infoY + g2.getFontMetrics().getHeight() + RenderSupport.clamp(height / 40, 3, 6);
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 16, 11, 14)));
        g2.setColor(new Color(143, 226, 255));
        UiText.drawString(g2, "INVENTORY  x" + count, textX, detailY + g2.getFontMetrics().getAscent());

        String value = "Rp " + String.format("%,d", fish.price) + "  |  " + fish.weight + " Kg";
        g2.setFont(UiTheme.font(Font.PLAIN, RenderSupport.clamp(height / 17, 10, 13)));
        g2.setColor(new Color(196, 204, 216));
        int rightX = x + width - pad - UiText.stringWidth(g2, value);
        UiText.drawString(g2, value, Math.max(textX, rightX), detailY + g2.getFontMetrics().getAscent());
    }

    private static void drawLockedPattern(Graphics2D g2, int x, int y, int width, int height) {
        g2.setColor(new Color(255, 255, 255, 10));
        int step = 18;
        for (int offset = -height; offset < width; offset += step) {
            g2.drawLine(x + offset, y + height, x + offset + height, y);
        }
        int iconSize = RenderSupport.clamp(height / 3, 30, 52);
        g2.setFont(UiTheme.font(Font.BOLD, iconSize));
        g2.setColor(new Color(112, 118, 130));
        String icon = "?";
        FontMetrics metrics = g2.getFontMetrics();
        UiText.drawString(g2, icon, x + (width - UiText.stringWidth(g2, icon)) / 2,
                y + (height - metrics.getHeight()) / 2 + metrics.getAscent());
    }

    private static void drawEmptyCard(Graphics2D g2, int x, int y, int width, int height) {
        g2.setColor(new Color(255, 255, 255, 8));
        g2.fillRoundRect(x, y, width, height, 18, 18);
        g2.setColor(new Color(255, 255, 255, 20));
        g2.drawRoundRect(x, y, width, height, 18, 18);
    }

    private static int badgeWidth(Graphics2D g2, String text) {
        Font previous = g2.getFont();
        g2.setFont(UiTheme.font(Font.BOLD, 11));
        int width = UiText.stringWidth(g2, text) + 18;
        g2.setFont(previous);
        return width;
    }

    private static void drawBadge(Graphics2D g2, String text, int x, int y, Color accent) {
        Font previous = g2.getFont();
        g2.setFont(UiTheme.font(Font.BOLD, 11));
        int height = 24;
        int width = UiText.stringWidth(g2, text) + 18;
        g2.setColor(new Color(5, 12, 20, 205));
        g2.fillRoundRect(x, y, width, height, height, height);
        g2.setColor(UiTheme.withAlpha(accent, 190));
        g2.drawRoundRect(x, y, width, height, height, height);
        g2.setColor(accent);
        int baseline = y + (height - g2.getFontMetrics().getHeight()) / 2 + g2.getFontMetrics().getAscent();
        UiText.drawString(g2, text, x + 9, baseline);
        g2.setFont(previous);
    }

    private static void drawFooter(Graphics2D g2, GamePanel panel,
                                   int x, int y, int width, int height, int pageCount) {
        int keySize = RenderSupport.clamp(height - 16, 32, 46);
        int baselineCenter = y + height / 2;

        UiTheme.drawKeyCap(g2, "ESC", x, baselineCenter - keySize / 2,
                RenderSupport.clamp(keySize * 3 / 2, 54, 72), keySize);
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 4, 12, 16)));
        g2.setColor(new Color(205, 211, 220));
        UiText.drawString(g2, "KEMBALI", x + RenderSupport.clamp(keySize * 3 / 2, 54, 72) + 12,
                baselineCenter + g2.getFontMetrics().getAscent() / 2 - 2);

        int pageDotGap = RenderSupport.clamp(height / 5, 9, 13);
        int dotSize = RenderSupport.clamp(height / 7, 7, 10);
        int dotsWidth = pageCount * dotSize + Math.max(0, pageCount - 1) * pageDotGap;
        int dotsX = x + (width - dotsWidth) / 2;
        int dotY = baselineCenter - dotSize / 2;
        for (int index = 0; index < pageCount; index++) {
            g2.setColor(index == panel.albumPage ? UiTheme.GOLD : new Color(255, 255, 255, 55));
            g2.fillOval(dotsX + index * (dotSize + pageDotGap), dotY, dotSize, dotSize);
        }
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 4, 12, 16)));
        g2.setColor(UiTheme.CREAM);
        String pageText = "HALAMAN " + (panel.albumPage + 1) + " / " + pageCount;
        UiTheme.drawCentered(g2, pageText, x + width / 2,
                y + height - RenderSupport.clamp(height / 9, 5, 8));

        int rightKeyW = RenderSupport.clamp(keySize * 5 / 4, 44, 58);
        String nextText = "HALAMAN";
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 4, 12, 16)));
        int labelW = UiText.stringWidth(g2, nextText);
        int rightGroupW = rightKeyW * 2 + 10 + labelW + 12;
        int rightX = x + width - rightGroupW;
        UiTheme.drawKeyCap(g2, "A", rightX, baselineCenter - keySize / 2, rightKeyW, keySize);
        UiTheme.drawKeyCap(g2, "D", rightX + rightKeyW + 8,
                baselineCenter - keySize / 2, rightKeyW, keySize);
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 4, 12, 16)));
        g2.setColor(new Color(205, 211, 220));
        UiText.drawString(g2, nextText, rightX + rightKeyW * 2 + 18,
                baselineCenter + g2.getFontMetrics().getAscent() / 2 - 2);
    }

    private static List<Fish> buildFishList() {
        LinkedHashMap<String, Fish> unique = new LinkedHashMap<>();
        addMapFish(unique, "danau");
        addMapFish(unique, "laut");
        return new ArrayList<>(unique.values());
    }

    private static void addMapFish(Map<String, Fish> target, String mapId) {
        List<Fish> entries = GameDatabase.mapDatabase.get(mapId);
        if (entries == null) return;
        for (Fish fish : entries) target.putIfAbsent(fish.name, fish);
    }

    private static Map<String, String> buildOriginMap() {
        LinkedHashMap<String, String> origins = new LinkedHashMap<>();
        List<Fish> river = GameDatabase.mapDatabase.get("danau");
        if (river != null) for (Fish fish : river) origins.put(fish.name, "SUNGAI");
        List<Fish> sea = GameDatabase.mapDatabase.get("laut");
        if (sea != null) {
            for (Fish fish : sea) {
                if (origins.containsKey(fish.name)) origins.put(fish.name, "SUNGAI / LAUT");
                else origins.put(fish.name, "LAUT");
            }
        }
        return origins;
    }
}
