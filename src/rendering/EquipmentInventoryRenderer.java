import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/** Equipment tab for selecting any previously purchased rod or hook. */
final class EquipmentInventoryRenderer {
    private static final int ITEMS_PER_PAGE = 8;

    private EquipmentInventoryRenderer() {}

    static void render(Graphics2D g2, int cx, int cy, GamePanel panel) {
        drawBackground(g2, panel);
        List<EquipmentService.Entry> entries = EquipmentService.ownedEntries(panel);
        panel.equipmentSelection = InventoryRenderer.clampSelection(panel.equipmentSelection, entries.size());

        int pageCount = Math.max(1, (entries.size() + ITEMS_PER_PAGE - 1) / ITEMS_PER_PAGE);
        int page = entries.isEmpty() ? 0 : panel.equipmentSelection / ITEMS_PER_PAGE;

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
        InventoryRenderer.drawInventoryTabs(g2, panel, panelX + innerPad, panelY + innerPad,
                panelW - innerPad * 2, tabsH, GamePanel.InventoryTab.EQUIPMENT);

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

    private static void drawHeader(Graphics2D g2, GamePanel panel,
                                   List<EquipmentService.Entry> entries,
                                   int x, int y, int width, int height) {
        int titleSize = RenderSupport.clamp(height / 3, 26, 42);
        g2.setFont(UiTheme.displayFont(Font.BOLD, titleSize));
        g2.setColor(UiTheme.CREAM);
        UiText.drawString(g2, "INVENTORY PERALATAN", x, y + titleSize);

        g2.setFont(UiTheme.font(Font.PLAIN, RenderSupport.clamp(titleSize / 2, 13, 18)));
        g2.setColor(new Color(205, 214, 226));
        UiText.drawString(g2, "Pilih kembali joran atau mata kail yang sudah dimiliki.",
                x, y + titleSize + RenderSupport.clamp(height / 4, 22, 30));

        int statsW = RenderSupport.clamp(width / 2, 430, 680);
        int statsX = x + width - statsW;
        int statGap = RenderSupport.clamp(statsW / 34, 8, 14);
        int statW = (statsW - statGap) / 2;
        drawStatCard(g2, statsX, y, statW, height - 8,
                "JORAN DIPAKAI", EquipmentService.equippedRodName(panel), UiTheme.WATER);
        drawStatCard(g2, statsX + statW + statGap, y, statW, height - 8,
                "MATA KAIL", EquipmentService.equippedHookName(panel), UiTheme.GOLD);

        int rods = EquipmentService.ownedRods(panel).size();
        int hooks = EquipmentService.ownedHooks(panel).size();
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 7, 11, 14)));
        g2.setColor(new Color(152, 204, 235));
        UiText.drawString(g2, rods + " joran  •  " + hooks + " mata kail dimiliki", x,
                y + height - RenderSupport.clamp(height / 9, 7, 12));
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
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 4, 15, 23)));
        g2.setColor(accent);
        UiText.drawString(g2, RenderSupport.fitText(g2, value, width - pad * 2),
                x + pad, y + height - RenderSupport.clamp(height / 7, 10, 16));
    }

    private static void drawCards(Graphics2D g2, GamePanel panel,
                                  List<EquipmentService.Entry> entries, int page,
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
                drawEquipmentCard(g2, panel, entries.get(index), cardX, cardY, cardW, cardH,
                        index == panel.equipmentSelection);
            } else {
                drawEmptyCard(g2, cardX, cardY, cardW, cardH);
            }
        }
    }

    private static void drawEquipmentCard(Graphics2D g2, GamePanel panel,
                                          EquipmentService.Entry entry,
                                          int x, int y, int width, int height, boolean selected) {
        boolean equipped = entry.isEquipped(panel);
        Color accent = entry.type == EquipmentService.Type.ROD ? UiTheme.WATER : UiTheme.GOLD;
        int radius = RenderSupport.clamp(width / 16, 14, 22);

        g2.setColor(new Color(0, 0, 0, 95));
        g2.fillRoundRect(x + 4, y + 6, width, height, radius, radius);
        g2.setPaint(new GradientPaint(x, y,
                equipped ? new Color(48, 54, 45, 246) : new Color(38, 45, 59, 244),
                x, y + height, new Color(14, 18, 28, 248)));
        g2.fillRoundRect(x, y, width, height, radius, radius);
        g2.setStroke(new BasicStroke(selected ? 3.0f : 2.0f));
        g2.setColor(selected ? UiTheme.GOLD : UiTheme.withAlpha(accent, equipped ? 230 : 160));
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
        g2.setPaint(new GradientPaint(imageX, imageY,
                entry.type == EquipmentService.Type.ROD ? new Color(23, 55, 78) : new Color(73, 53, 24),
                imageX, imageY + imageH, new Color(10, 23, 38)));
        g2.fillRect(imageX, imageY, imageW, imageH);
        if (entry.type == EquipmentService.Type.ROD) {
            Image image = entry.rodLevel > 0 && entry.rodLevel < panel.pancinganImages.length
                    ? panel.pancinganImages[entry.rodLevel] : null;
            if (image != null) {
                RenderSupport.drawImageContain(g2, image,
                        imageX + pad, imageY + pad / 2, imageW - pad * 2, imageH - pad);
            }
        } else {
            HookRenderSupport.drawHookPreview(g2, panel, entry.id, imageX, imageY, imageW, imageH);
        }
        g2.setClip(oldClip);

        drawBadge(g2, entry.type == EquipmentService.Type.ROD ? "JORAN" : "MATA KAIL",
                imageX + 8, imageY + 8, accent);
        if (equipped) {
            int badgeW = badgeWidth(g2, "DIPAKAI");
            drawBadge(g2, "DIPAKAI", imageX + imageW - badgeW - 8, imageY + 8, new Color(105, 235, 130));
        }

        int textX = x + pad;
        int infoY = imageY + imageH + RenderSupport.clamp(height / 16, 8, 14);
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 12, 14, 20)));
        g2.setColor(UiTheme.CREAM);
        UiText.drawString(g2, RenderSupport.fitText(g2, entry.name, width - pad * 2),
                textX, infoY + g2.getFontMetrics().getAscent());

        int detailY = infoY + g2.getFontMetrics().getHeight()
                + RenderSupport.clamp(height / 40, 3, 6);
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 16, 11, 14)));
        g2.setColor(equipped ? new Color(111, 235, 137) : new Color(170, 201, 225));
        String status = equipped ? "SEDANG DIPAKAI" : "ENTER UNTUK PASANG";
        UiText.drawString(g2, RenderSupport.fitText(g2, status, width - pad * 2), textX,
                detailY + g2.getFontMetrics().getAscent());
    }

    private static void drawEmptyCard(Graphics2D g2, int x, int y, int width, int height) {
        g2.setColor(new Color(255, 255, 255, 8));
        g2.fillRoundRect(x, y, width, height, 18, 18);
        g2.setColor(new Color(255, 255, 255, 20));
        g2.drawRoundRect(x, y, width, height, 18, 18);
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

        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 4, 12, 16)));
        g2.setColor(UiTheme.CREAM);
        UiTheme.drawCentered(g2, "HALAMAN " + (page + 1) + " / " + pageCount,
                x + width / 2, y + height - RenderSupport.clamp(height / 9, 5, 8));

        String hint = "ARAH / WASD PILIH   •   ENTER PASANG";
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 4, 12, 16)));
        g2.setColor(new Color(205, 211, 220));
        UiText.drawString(g2, hint, x + width - UiText.stringWidth(g2, hint),
                centerY + g2.getFontMetrics().getAscent() / 2 - 2);
    }
}
