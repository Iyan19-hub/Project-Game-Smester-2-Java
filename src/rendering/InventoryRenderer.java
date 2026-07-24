import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/** Read-only inventory collection screen. Selling remains exclusive to FishShopRenderer. */
final class InventoryRenderer {
    private static final int ITEMS_PER_PAGE = 8;

    private InventoryRenderer() {}

    static void render(Graphics2D g2, int cx, int cy, GamePanel panel) {
        if (panel.inventoryTab == GamePanel.InventoryTab.EQUIPMENT) {
            EquipmentInventoryRenderer.render(g2, cx, cy, panel);
            return;
        }
        drawBackground(g2, panel);
        List<InventoryService.InventoryEntry> entries = InventoryService.entries(panel);
        panel.inventorySelection = clampSelection(panel.inventorySelection, entries.size());

        int pageCount = Math.max(1, (entries.size() + ITEMS_PER_PAGE - 1) / ITEMS_PER_PAGE);
        int page = entries.isEmpty() ? 0 : panel.inventorySelection / ITEMS_PER_PAGE;

        int margin = RenderSupport.clamp(panel.SCREEN_WIDTH / 28, 34, 68);
        int panelX = margin;
        int panelY = RenderSupport.clamp(panel.SCREEN_HEIGHT / 28, 24, 46);
        int panelW = panel.SCREEN_WIDTH - margin * 2;
        int panelH = panel.SCREEN_HEIGHT - panelY - RenderSupport.clamp(panel.SCREEN_HEIGHT / 24, 30, 48);

        drawJournalPanel(g2, panelX, panelY, panelW, panelH);

        int innerPad = RenderSupport.clamp(panelW / 45, 22, 38);
        int tabsH = RenderSupport.clamp(panelH / 15, 44, 58);
        int headerH = RenderSupport.clamp(panelH / 7, 86, 122);
        int footerH = RenderSupport.clamp(panelH / 11, 54, 76);
        drawInventoryTabs(g2, panel, panelX + innerPad, panelY + innerPad,
                panelW - innerPad * 2, tabsH, GamePanel.InventoryTab.FISH);
        int headerY = panelY + innerPad + tabsH + RenderSupport.clamp(panelH / 80, 7, 12);
        drawHeader(g2, panel, entries, panelX + innerPad, headerY,
                panelW - innerPad * 2, headerH);

        int gridX = panelX + innerPad;
        int gridY = headerY + headerH + RenderSupport.clamp(panelH / 55, 10, 18);
        int gridW = panelW - innerPad * 2;
        int gridH = panelY + panelH - innerPad - footerH - gridY
                - RenderSupport.clamp(panelH / 55, 10, 18);
        drawCards(g2, panel, entries, page, gridX, gridY, gridW, gridH);

        drawFooter(g2, panel, page, pageCount,
                panelX + innerPad,
                panelY + panelH - innerPad - footerH,
                panelW - innerPad * 2, footerH);
    }

    private static void drawBackground(Graphics2D g2, GamePanel panel) {
        if (panel.bgAlbum != null) {
            RenderSupport.drawImageCover(g2, panel.bgAlbum, 0, 0,
                    panel.SCREEN_WIDTH, panel.SCREEN_HEIGHT);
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


    static void drawInventoryTabs(Graphics2D g2, GamePanel panel,
                                  int x, int y, int width, int height,
                                  GamePanel.InventoryTab activeTab) {
        int gap = RenderSupport.clamp(width / 80, 10, 18);
        int tabW = RenderSupport.clamp(width / 5, 190, 280);
        drawInventoryTab(g2, x, y, tabW, height, "IKAN", "Q", activeTab == GamePanel.InventoryTab.FISH);
        drawInventoryTab(g2, x + tabW + gap, y, tabW, height,
                "PERALATAN", "E", activeTab == GamePanel.InventoryTab.EQUIPMENT);

        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 4, 11, 14)));
        g2.setColor(new Color(177, 187, 201));
        String hint = "Q / E  GANTI TAB";
        UiText.drawString(g2, hint, x + width - UiText.stringWidth(g2, hint),
                y + (height - g2.getFontMetrics().getHeight()) / 2 + g2.getFontMetrics().getAscent());
    }

    private static void drawInventoryTab(Graphics2D g2, int x, int y, int width, int height,
                                         String label, String key, boolean active) {
        Color accent = active ? UiTheme.GOLD : new Color(108, 138, 163);
        g2.setColor(active ? new Color(54, 42, 28, 230) : new Color(6, 14, 25, 190));
        g2.fillRoundRect(x, y, width, height, height, height);
        g2.setStroke(new BasicStroke(active ? 2.4f : 1.4f));
        g2.setColor(UiTheme.withAlpha(accent, active ? 230 : 135));
        g2.drawRoundRect(x, y, width, height, height, height);
        g2.setStroke(new BasicStroke(1f));

        int keySize = Math.max(28, height - 14);
        UiTheme.drawKeyCap(g2, key, x + 8, y + (height - keySize) / 2, keySize, keySize);
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 3, 13, 18)));
        g2.setColor(active ? UiTheme.CREAM : new Color(188, 198, 210));
        int baseline = y + (height - g2.getFontMetrics().getHeight()) / 2 + g2.getFontMetrics().getAscent();
        UiText.drawString(g2, label, x + keySize + 20, baseline);
    }

    private static void drawHeader(Graphics2D g2, GamePanel panel,
                                   List<InventoryService.InventoryEntry> entries,
                                   int x, int y, int width, int height) {
        int titleSize = RenderSupport.clamp(height / 3, 26, 42);
        g2.setFont(UiTheme.displayFont(Font.BOLD, titleSize));
        g2.setColor(UiTheme.CREAM);
        UiText.drawString(g2, "INVENTORY IKAN", x, y + titleSize);

        g2.setFont(UiTheme.font(Font.PLAIN, RenderSupport.clamp(titleSize / 2, 13, 18)));
        g2.setColor(new Color(205, 214, 226));
        String subtitle = entries.isEmpty()
                ? "Belum ada hasil tangkapan yang tersimpan."
                : "Hasil tangkapan tersimpan sampai dijual melalui toko.";
        UiText.drawString(g2, subtitle, x, y + titleSize + RenderSupport.clamp(height / 4, 22, 30));

        int statsW = RenderSupport.clamp(width / 3, 280, 430);
        int statsX = x + width - statsW;
        int statGap = RenderSupport.clamp(statsW / 28, 8, 14);
        int statW = (statsW - statGap) / 2;
        drawStatCard(g2, statsX, y, statW, height - 8,
                "IKAN TERSIMPAN", String.valueOf(InventoryService.totalCount(panel)), UiTheme.WATER);
        drawStatCard(g2, statsX + statW + statGap, y, statW, height - 8,
                "TOTAL NILAI", "Rp " + String.format("%,d", InventoryService.totalValue(panel)), UiTheme.GOLD);

        int progressX = x;
        int progressY = y + height - RenderSupport.clamp(height / 7, 9, 14);
        int progressW = Math.max(120, statsX - x - RenderSupport.clamp(width / 35, 18, 30));
        int progressH = RenderSupport.clamp(height / 10, 8, 12);
        g2.setColor(new Color(255, 255, 255, 24));
        g2.fillRoundRect(progressX, progressY, progressW, progressH, progressH, progressH);
        int filledSlots = Math.min(ITEMS_PER_PAGE, entries.size());
        int fillW = entries.isEmpty() ? 0
                : (int) Math.round(progressW * filledSlots / (double) ITEMS_PER_PAGE);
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
        g2.setStroke(new BasicStroke(1f));

        int pad = RenderSupport.clamp(width / 14, 12, 20);
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 6, 11, 14)));
        g2.setColor(new Color(198, 207, 218));
        UiText.drawString(g2, RenderSupport.fitText(g2, label, width - pad * 2), x + pad, y + height / 3);
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 3, 18, 28)));
        g2.setColor(accent);
        UiText.drawString(g2, RenderSupport.fitText(g2, value, width - pad * 2),
                x + pad, y + height - RenderSupport.clamp(height / 7, 10, 16));
    }

    private static void drawCards(Graphics2D g2, GamePanel panel,
                                  List<InventoryService.InventoryEntry> entries, int page,
                                  int x, int y, int width, int height) {
        int columns = 4;
        int rows = 2;
        int gapX = RenderSupport.clamp(width / 70, 12, 22);
        int gapY = RenderSupport.clamp(height / 38, 10, 18);
        int cardW = (width - gapX * (columns - 1)) / columns;
        int cardH = (height - gapY * (rows - 1)) / rows;
        int start = page * ITEMS_PER_PAGE;

        for (int slot = 0; slot < ITEMS_PER_PAGE; slot++) {
            int index = start + slot;
            int column = slot % columns;
            int row = slot / columns;
            int cardX = x + column * (cardW + gapX);
            int cardY = y + row * (cardH + gapY);
            if (index < entries.size()) {
                drawFishCard(g2, panel, entries.get(index), cardX, cardY, cardW, cardH,
                        index == panel.inventorySelection);
            } else {
                drawEmptyCard(g2, cardX, cardY, cardW, cardH, entries.isEmpty() && slot == 0);
            }
        }
    }

    private static void drawFishCard(Graphics2D g2, GamePanel panel,
                                     InventoryService.InventoryEntry entry,
                                     int x, int y, int width, int height, boolean selected) {
        Color rarity = RenderSupport.rarityColor(entry.fish.rarity);
        int radius = RenderSupport.clamp(width / 16, 14, 22);

        g2.setColor(new Color(0, 0, 0, 95));
        g2.fillRoundRect(x + 4, y + 6, width, height, radius, radius);
        g2.setPaint(new GradientPaint(x, y, new Color(38, 45, 59, 244),
                x, y + height, new Color(14, 18, 28, 248)));
        g2.fillRoundRect(x, y, width, height, radius, radius);
        g2.setStroke(new BasicStroke(selected ? 3.0f : 2.0f));
        g2.setColor(selected ? UiTheme.GOLD : UiTheme.withAlpha(rarity, 190));
        g2.drawRoundRect(x, y, width, height, radius, radius);
        g2.setStroke(new BasicStroke(1f));

        int pad = RenderSupport.clamp(width / 18, 10, 18);
        int imageH = RenderSupport.clamp((int) Math.round(height * 0.57), 92, height - 78);
        int imageX = x + pad;
        int imageY = y + pad;
        int imageW = width - pad * 2;

        Shape oldClip = g2.getClip();
        g2.setClip(new RoundRectangle2D.Float(imageX, imageY, imageW, imageH,
                radius - 4, radius - 4));
        g2.setPaint(new GradientPaint(imageX, imageY, new Color(34, 72, 99),
                imageX, imageY + imageH, new Color(12, 29, 47)));
        g2.fillRect(imageX, imageY, imageW, imageH);
        Image fishImage = panel.fishImages.get(entry.fish.name);
        if (fishImage != null) {
            RenderSupport.drawImageContain(g2, fishImage,
                    imageX + pad / 2, imageY + pad / 2,
                    imageW - pad, imageH - pad);
        }
        g2.setClip(oldClip);

        int badgeY = imageY + RenderSupport.clamp(imageH / 12, 7, 10);
        drawBadge(g2, "TERSIMPAN", imageX + 8, badgeY, UiTheme.WATER);
        int rarityW = badgeWidth(g2, entry.fish.rarity.toUpperCase());
        drawBadge(g2, entry.fish.rarity.toUpperCase(), imageX + imageW - rarityW - 8,
                badgeY, rarity);

        int textX = x + pad;
        int infoY = imageY + imageH + RenderSupport.clamp(height / 16, 8, 14);
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 12, 14, 20)));
        g2.setColor(UiTheme.CREAM);
        UiText.drawString(g2, RenderSupport.fitText(g2, entry.fish.name, width - pad * 2),
                textX, infoY + g2.getFontMetrics().getAscent());

        int detailY = infoY + g2.getFontMetrics().getHeight()
                + RenderSupport.clamp(height / 40, 3, 6);
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 16, 11, 14)));
        g2.setColor(new Color(143, 226, 255));
        UiText.drawString(g2, "JUMLAH  x" + entry.count, textX,
                detailY + g2.getFontMetrics().getAscent());

        String value = "Rp " + String.format("%,d", entry.totalValue());
        g2.setFont(UiTheme.font(Font.PLAIN, RenderSupport.clamp(height / 17, 10, 13)));
        g2.setColor(new Color(196, 204, 216));
        int rightX = x + width - pad - UiText.stringWidth(g2, value);
        UiText.drawString(g2, value, Math.max(textX, rightX),
                detailY + g2.getFontMetrics().getAscent());
    }

    private static void drawEmptyCard(Graphics2D g2, int x, int y, int width, int height,
                                      boolean primaryEmptyState) {
        g2.setColor(new Color(255, 255, 255, 8));
        g2.fillRoundRect(x, y, width, height, 18, 18);
        g2.setColor(new Color(255, 255, 255, 20));
        g2.drawRoundRect(x, y, width, height, 18, 18);
        if (!primaryEmptyState) return;

        int iconSize = RenderSupport.clamp(height / 5, 30, 48);
        g2.setFont(UiTheme.font(Font.BOLD, iconSize));
        g2.setColor(new Color(152, 164, 180));
        UiTheme.drawCentered(g2, "—", x + width / 2, y + height / 2 - 8);
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 13, 13, 17)));
        g2.setColor(new Color(205, 211, 220));
        UiTheme.drawCentered(g2, "BELUM ADA IKAN", x + width / 2, y + height / 2 + 28);
    }

    private static int badgeWidth(Graphics2D g2, String text) {
        Font old = g2.getFont();
        g2.setFont(UiTheme.font(Font.BOLD, 11));
        int width = UiText.stringWidth(g2, text) + 18;
        g2.setFont(old);
        return width;
    }

    private static void drawBadge(Graphics2D g2, String text, int x, int y, Color accent) {
        Font old = g2.getFont();
        g2.setFont(UiTheme.font(Font.BOLD, 11));
        int height = 24;
        int width = UiText.stringWidth(g2, text) + 18;
        g2.setColor(new Color(5, 12, 20, 205));
        g2.fillRoundRect(x, y, width, height, height, height);
        g2.setColor(UiTheme.withAlpha(accent, 190));
        g2.drawRoundRect(x, y, width, height, height, height);
        g2.setColor(accent);
        int baseline = y + (height - g2.getFontMetrics().getHeight()) / 2
                + g2.getFontMetrics().getAscent();
        UiText.drawString(g2, text, x + 9, baseline);
        g2.setFont(old);
    }

    private static void drawFooter(Graphics2D g2, GamePanel panel, int page, int pageCount,
                                   int x, int y, int width, int height) {
        int keySize = RenderSupport.clamp(height - 16, 32, 46);
        int centerY = y + height / 2;

        UiTheme.drawKeyCap(g2, "ESC", x, centerY - keySize / 2,
                RenderSupport.clamp(keySize * 3 / 2, 54, 72), keySize);
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 4, 12, 16)));
        g2.setColor(new Color(205, 211, 220));
        UiText.drawString(g2, "KEMBALI", x + RenderSupport.clamp(keySize * 3 / 2, 54, 72) + 12,
                centerY + g2.getFontMetrics().getAscent() / 2 - 2);

        int dotGap = RenderSupport.clamp(height / 5, 9, 13);
        int dotSize = RenderSupport.clamp(height / 7, 7, 10);
        int dotsWidth = pageCount * dotSize + Math.max(0, pageCount - 1) * dotGap;
        int dotsX = x + (width - dotsWidth) / 2;
        int dotsY = centerY - dotSize / 2;
        for (int index = 0; index < pageCount; index++) {
            g2.setColor(index == page ? UiTheme.GOLD : new Color(255, 255, 255, 55));
            g2.fillOval(dotsX + index * (dotSize + dotGap), dotsY, dotSize, dotSize);
        }
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 4, 12, 16)));
        g2.setColor(UiTheme.CREAM);
        UiTheme.drawCentered(g2, "HALAMAN " + (page + 1) + " / " + pageCount,
                x + width / 2, y + height - RenderSupport.clamp(height / 9, 5, 8));

        int rightKeyW = RenderSupport.clamp(keySize * 5 / 4, 44, 58);
        String label = "PILIH";
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 4, 12, 16)));
        int labelW = UiText.stringWidth(g2, label);
        int groupW = rightKeyW * 2 + 10 + labelW + 12;
        int rightX = x + width - groupW;
        UiTheme.drawKeyCap(g2, "A", rightX, centerY - keySize / 2, rightKeyW, keySize);
        UiTheme.drawKeyCap(g2, "D", rightX + rightKeyW + 8,
                centerY - keySize / 2, rightKeyW, keySize);
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 4, 12, 16)));
        g2.setColor(new Color(205, 211, 220));
        UiText.drawString(g2, label, rightX + rightKeyW * 2 + 18,
                centerY + g2.getFontMetrics().getAscent() / 2 - 2);
    }

    static int clampSelection(int selection, int size) {
        if (size <= 0) return 0;
        return Math.max(0, Math.min(size - 1, selection));
    }
}
