import java.awt.*;

final class UpgradeScreenRenderer {
    private UpgradeScreenRenderer() {}

    static void render(Graphics2D g2, int cx, int cy, GamePanel p) {
        g2.setPaint(new GradientPaint(0, 0, new Color(12, 10, 32),
                0, p.SCREEN_HEIGHT, new Color(42, 28, 66)));
        g2.fillRect(0, 0, p.SCREEN_WIDTH, p.SCREEN_HEIGHT);
        UiTheme.drawVignette(g2, p.SCREEN_WIDTH, p.SCREEN_HEIGHT);

        int margin = RenderSupport.clamp(p.SCREEN_WIDTH / 34, 24, 48);
        int contentW = Math.min(1280, p.SCREEN_WIDTH - margin * 2);
        int contentX = cx - contentW / 2;
        int headerY = RenderSupport.clamp(p.SCREEN_HEIGHT / 30, 20, 32);

        g2.setFont(UiTheme.displayFont(Font.BOLD, RenderSupport.clamp(p.SCREEN_WIDTH / 42, 25, 38)));
        g2.setColor(new Color(255, 232, 175));
        UiText.drawString(g2, "TOKO UPGRADE PERALATAN", contentX, headerY + 34);

        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(p.SCREEN_WIDTH / 95, 12, 16)));
        g2.setColor(new Color(190, 170, 215));
        String pageText = "HALAMAN " + (p.shopPage + 1) + " / " + UpgradeShopCatalog.PAGE_COUNT;
        UiText.drawString(g2, pageText, contentX, headerY + 58);

        String goldText = "KOIN  Rp " + String.format("%,d", p.gold);
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(p.SCREEN_WIDTH / 86, 13, 18)));
        int goldW = Math.max(190, UiText.stringWidth(g2, goldText) + 38);
        int goldH = 42;
        int goldX = contentX + contentW - goldW;
        int goldY = headerY + 10;
        g2.setColor(new Color(0, 0, 0, 145));
        g2.fillRoundRect(goldX, goldY, goldW, goldH, 16, 16);
        g2.setColor(new Color(255, 215, 0));
        g2.setStroke(new BasicStroke(1.8f));
        g2.drawRoundRect(goldX, goldY, goldW, goldH, 16, 16);
        UiText.drawString(g2, goldText, goldX + 19, goldY + 27);
        g2.setStroke(new BasicStroke(1f));

        int footerH = 34;
        int specH = RenderSupport.clamp(p.SCREEN_HEIGHT / 5, 112, 150);
        int specY = p.SCREEN_HEIGHT - footerH - specH - 18;
        int gridTop = headerY + 82;
        int gridBottom = specY - 18;
        int colGap = RenderSupport.clamp(contentW / 70, 10, 18);
        int rowGap = RenderSupport.clamp(p.SCREEN_HEIGHT / 45, 12, 20);

        int rowOneCount = UpgradeShopCatalog.rowItemCount(p.shopPage, 0);
        int rowTwoCount = UpgradeShopCatalog.rowItemCount(p.shopPage, 1);
        int visibleRows = rowTwoCount > 0 ? 2 : 1;
        int widestRow = Math.max(1, Math.max(rowOneCount, rowTwoCount));
        int cardW = Math.min(240, (contentW - colGap * (widestRow - 1)) / widestRow);

        int availableGridH = Math.max(180, gridBottom - gridTop);
        int cardH = visibleRows == 1
                ? Math.min(230, Math.max(120, availableGridH - 8))
                : Math.min(210, Math.max(92, (availableGridH - rowGap) / 2));
        int usedGridH = cardH * visibleRows + rowGap * (visibleRows - 1);
        int firstRowY = gridTop + Math.max(0, (availableGridH - usedGridH) / 2);

        drawUpgradeRow(g2, p, p.shopPage, 0, rowOneCount, cx, firstRowY, cardW, cardH, colGap);
        if (rowTwoCount > 0) {
            int secondRowY = firstRowY + cardH + rowGap;
            drawUpgradeRow(g2, p, p.shopPage, 1, rowTwoCount, cx, secondRowY, cardW, cardH, colGap);
        }

        if (p.selectedUpgradeNode != null) {
            int panelX = contentX;
            int panelW = contentW;
            g2.setColor(new Color(0, 0, 0, 125));
            g2.fillRoundRect(panelX + 6, specY + 7, panelW, specH, 18, 18);
            g2.setPaint(new GradientPaint(panelX, specY,
                    new Color(8, 8, 16, 238), panelX, specY + specH,
                    new Color(18, 12, 28, 242)));
            g2.fillRoundRect(panelX, specY, panelW, specH, 18, 18);
            g2.setColor(new Color(207, 166, 43));
            g2.setStroke(new BasicStroke(2.2f));
            g2.drawRoundRect(panelX, specY, panelW, specH, 18, 18);
            g2.setStroke(new BasicStroke(1f));

            UpgradeTree.UpgradeNode node = p.selectedUpgradeNode;
            int previewSize = Math.min(specH - 24, RenderSupport.clamp(panelW / 10, 74, 112));
            int previewX = panelX + 18;
            int previewY = specY + (specH - previewSize) / 2;
            g2.setColor(new Color(35, 28, 50, 225));
            g2.fillRoundRect(previewX, previewY, previewSize, previewSize, 14, 14);
            g2.setColor(new Color(145, 115, 60, 190));
            g2.drawRoundRect(previewX, previewY, previewSize, previewSize, 14, 14);

            if (node.id.startsWith("rod_")) {
                int rodLevel = p.getRodLevelFromId(node.id);
                if (rodLevel >= 1 && rodLevel < p.pancinganImages.length
                        && p.pancinganImages[rodLevel] != null) {
                    RenderSupport.drawImageContain(g2, p.pancinganImages[rodLevel],
                            previewX + 8, previewY + 8,
                            previewSize - 16, previewSize - 16);
                }
            } else {
                HookRenderSupport.drawHookPreview(g2, p, node.id, previewX, previewY, previewSize, previewSize);
            }

            int textX = previewX + previewSize + 20;
            int textW = panelX + panelW - textX - 20;
            g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(specH / 7, 16, 21)));
            g2.setColor(new Color(255, 215, 0));
            UiText.drawString(g2, RenderSupport.fitText(g2, "SPESIFIKASI: " + node.name, textW),
                    textX, specY + 29);

            String category = "Kategori: Mata Kail Khusus";
            if (node.id.startsWith("rod_")) {
                int level = p.getRodLevelFromId(node.id);
                category = level >= 12
                        ? "Kategori: Carbon Fiber & Titanium (Professional)"
                        : level >= 7
                        ? "Kategori: Fiberglass (Medium)"
                        : "Kategori: Bambu & Kayu (Wooden)";
            }
            g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(specH / 11, 11, 14)));
            g2.setColor(new Color(140, 185, 255));
            UiText.drawString(g2, RenderSupport.fitText(g2, category, textW), textX, specY + 51);

            g2.setFont(UiTheme.font(Font.PLAIN, RenderSupport.clamp(specH / 11, 11, 14)));
            g2.setColor(new Color(238, 238, 242));
            RenderSupport.drawWrappedStringLimited(g2, node.description,
                    textX, specY + 73, textW, specH >= 140 ? 2 : 1);

            String statusText;
            Color statusColor;
            boolean equipped = node.id.equals(p.equippedRodId) || node.id.equals(p.equippedHookId);
            if (node.purchased && equipped) {
                statusText = "STATUS: SEDANG DIPAKAI";
                statusColor = new Color(255, 215, 80);
            } else if (node.purchased) {
                statusText = "STATUS: SUDAH DIMILIKI";
                statusColor = new Color(95, 230, 115);
            } else if (node.canUpgrade()) {
                statusText = "[ENTER] Beli seharga Rp " + String.format("%,d", node.cost)
                        + "   |   Koin Anda: Rp " + String.format("%,d", p.gold);
                statusColor = new Color(255, 205, 75);
            } else {
                statusText = "TERKUNCI: beli upgrade sebelumnya untuk membuka item ini.";
                statusColor = new Color(255, 105, 105);
            }
            g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(specH / 11, 11, 14)));
            g2.setColor(statusColor);
            UiText.drawString(g2, RenderSupport.fitText(g2, statusText, textW),
                    textX, specY + specH - 17);
        }

        String controls = "[W][A][S][D] Pilih Upgrade     [ENTER] Beli     [ESC] Menu Utama";
        g2.setFont(UiTheme.font(Font.PLAIN, RenderSupport.clamp(p.SCREEN_WIDTH / 100, 11, 15)));
        g2.setColor(new Color(210, 210, 220, 210));
        int controlsX = cx - UiText.stringWidth(g2, controls) / 2;
        UiText.drawString(g2, RenderSupport.fitText(g2, controls, p.SCREEN_WIDTH - margin * 2),
                Math.max(margin, controlsX), p.SCREEN_HEIGHT - 15);
    }

    private static void drawUpgradeRow(Graphics2D g2, GamePanel p, int page, int row, int itemCount,
                                       int centerX, int y, int cardW, int cardH, int colGap) {
        if (itemCount <= 0) {
            return;
        }
        int rowWidth = itemCount * cardW + (itemCount - 1) * colGap;
        int startX = centerX - rowWidth / 2;

        for (int col = 0; col < itemCount; col++) {
            String itemId = UpgradeShopCatalog.idAt(page, row, col);
            UpgradeTree.UpgradeNode node = itemId == null ? null : p.upgradeTree.findNode(itemId);
            boolean selected = p.shopRow == row && p.shopCol == col;
            int x = startX + col * (cardW + colGap);
            drawUpgradeCard(g2, p, node, x, y, cardW, cardH, selected);
        }
    }

    private static void drawUpgradeCard(Graphics2D g2, GamePanel p,
                                        UpgradeTree.UpgradeNode node,
                                        int x, int y, int width, int height,
                                        boolean selected) {
        if (node == null) {
            return;
        }

        int radius = RenderSupport.clamp(height / 9, 12, 18);
        if (selected) {
            g2.setColor(new Color(255, 215, 0, 35));
            g2.fillRoundRect(x - 7, y - 7, width + 14, height + 14,
                    radius + 4, radius + 4);
        }

        g2.setPaint(new GradientPaint(x, y, new Color(55, 40, 75, 245),
                x, y + height, new Color(19, 17, 36, 245)));
        g2.fillRoundRect(x, y, width, height, radius, radius);
        g2.setColor(selected ? new Color(255, 215, 0)
                : new Color(190, 145, 70, 190));
        g2.setStroke(new BasicStroke(selected ? 3.2f : 2f));
        g2.drawRoundRect(x, y, width, height, radius, radius);
        g2.setStroke(new BasicStroke(1f));

        int pad = RenderSupport.clamp(width / 18, 9, 14);
        int statusH = RenderSupport.clamp(height / 6, 22, 32);
        int titleH = RenderSupport.clamp(height / 7, 20, 27);
        int statusY = y + height - statusH - pad;
        int titleBaseline = statusY - 10;
        int imageTop = y + pad;
        int imageBottom = titleBaseline - titleH;
        int imageAreaH = Math.max(30, imageBottom - imageTop);

        if (node.id.startsWith("rod_")) {
            int rodLevel = p.getRodLevelFromId(node.id);
            if (rodLevel >= 1 && rodLevel < p.pancinganImages.length
                    && p.pancinganImages[rodLevel] != null) {
                RenderSupport.drawImageContain(g2, p.pancinganImages[rodLevel],
                        x + pad + 4, imageTop + 3,
                        width - (pad + 4) * 2, imageAreaH - 5);
            }
        } else {
            HookRenderSupport.drawHookPreview(g2, p, node.id,
                    x + pad + 4, imageTop + 3, width - (pad + 4) * 2, imageAreaH - 5);
        }

        if (!node.purchased && !node.canUpgrade()) {
            g2.setColor(new Color(0, 0, 0, 118));
            g2.fillRoundRect(x + 5, y + 5, width - 10,
                    Math.max(30, imageBottom - y), radius, radius);
        }

        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(width / 18, 11, 15)));
        g2.setColor(node.purchased || node.canUpgrade()
                ? new Color(245, 237, 218) : new Color(158, 151, 145));
        String title = RenderSupport.fitText(g2, node.name, width - pad * 2);
        UiText.drawString(g2, title,
                x + (width - UiText.stringWidth(g2, title)) / 2,
                titleBaseline);

        int statusX = x + pad;
        int statusW = width - pad * 2;
        Color statusBorder;
        String statusText;
        Color statusTextColor;
        boolean equipped = node.id.equals(p.equippedRodId) || node.id.equals(p.equippedHookId);
        if (node.purchased && equipped) {
            statusBorder = new Color(235, 190, 65);
            statusText = "DIPAKAI";
            statusTextColor = new Color(255, 225, 115);
        } else if (node.purchased) {
            statusBorder = new Color(70, 205, 100);
            statusText = "DIMILIKI";
            statusTextColor = new Color(120, 245, 140);
        } else if (node.canUpgrade()) {
            statusBorder = new Color(226, 177, 70);
            statusText = "Rp " + String.format("%,d", node.cost);
            statusTextColor = Color.WHITE;
        } else {
            statusBorder = new Color(150, 115, 55);
            statusText = "TERKUNCI";
            statusTextColor = new Color(205, 205, 210);
        }
        g2.setColor(new Color(10, 8, 18, 225));
        g2.fillRoundRect(statusX, statusY, statusW, statusH, 10, 10);
        g2.setColor(statusBorder);
        g2.drawRoundRect(statusX, statusY, statusW, statusH, 10, 10);
        g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(statusH / 2, 10, 13)));
        g2.setColor(statusTextColor);
        String fittedStatus = RenderSupport.fitText(g2, statusText, statusW - 10);
        int textX = statusX + (statusW - UiText.stringWidth(g2, fittedStatus)) / 2;
        int textY = statusY + (statusH + g2.getFontMetrics().getAscent()
                - g2.getFontMetrics().getDescent()) / 2;
        UiText.drawString(g2, fittedStatus, textX, textY);
    }
}
