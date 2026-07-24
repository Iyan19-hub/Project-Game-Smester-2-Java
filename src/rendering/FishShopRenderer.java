import java.awt.*;
import java.util.List;

/** Modal shop screen that sells fish from the inventory. */
final class FishShopRenderer {
    private FishShopRenderer() {}

    static void render(Graphics2D g2, int cx, int cy, GamePanel panel) {
        g2.setColor(new Color(0, 0, 0, 165));
        g2.fillRect(0, 0, panel.SCREEN_WIDTH, panel.SCREEN_HEIGHT);

        List<InventoryService.InventoryEntry> entries = InventoryService.entries(panel);
        panel.shopInventorySelection = InventoryRenderer.clampSelection(
                panel.shopInventorySelection, entries.size());

        int margin = Math.max(28, panel.SCREEN_WIDTH / 28);
        int width = Math.min(1080, panel.SCREEN_WIDTH - margin * 2);
        int height = Math.min(680, panel.SCREEN_HEIGHT - margin * 2);
        int x = cx - width / 2;
        int y = cy - height / 2;
        UiTheme.drawPanel(g2, x, y, width, height, 28);

        g2.setFont(UiTheme.displayFont(Font.BOLD, 30));
        g2.setColor(UiTheme.GOLD);
        UiText.drawString(g2, WorldInteractionService.shopName(panel).toUpperCase(), x + 30, y + 45);
        g2.setFont(UiTheme.font(Font.PLAIN, 14));
        g2.setColor(UiTheme.MUTED);
        UiText.drawString(g2, "Pilih ikan dari inventory untuk dijual. Harga jual mengikuti nilai ikan.",
                x + 31, y + 70);

        String goldText = "KOIN Rp " + String.format("%,d", panel.gold);
        g2.setFont(UiTheme.font(Font.BOLD, 18));
        g2.setColor(UiTheme.GOLD);
        UiText.drawString(g2, goldText,
                x + width - 30 - UiText.stringWidth(g2, goldText), y + 48);

        int bodyY = y + 92;
        int footerH = 68;
        int bodyH = height - 92 - footerH - 18;
        int listW = Math.max(360, width * 48 / 100);
        int detailX = x + listW + 28;
        int detailW = width - listW - 58;

        UiTheme.drawGlassPanel(g2, x + 20, bodyY, listW - 8, bodyH, 20);
        UiTheme.drawGlassPanel(g2, detailX, bodyY, detailW, bodyH, 20);

        if (entries.isEmpty()) {
            drawEmptyListState(g2, x + 42, bodyY + 34, listW - 52, bodyH - 68);
            drawEmptySummary(g2, detailX + 28, bodyY + 34, detailW - 56, bodyH - 68);
        } else {
            drawList(g2, panel, entries, x + 34, bodyY + 22, listW - 36, bodyH - 44);
            drawDetails(g2, panel, entries.get(panel.shopInventorySelection), detailX + 22,
                    bodyY + 22, detailW - 44, bodyH - 44);
        }

        int footerY = y + height - footerH;
        g2.setColor(new Color(255, 255, 255, 32));
        g2.fillRect(x + 24, footerY - 2, width - 48, 1);
        g2.setFont(UiTheme.font(Font.BOLD, 13));
        if (entries.isEmpty()) {
            g2.setColor(UiTheme.MUTED);
            UiText.drawString(g2, "Belum ada transaksi yang dapat dilakukan.", x + 30, footerY + 30);
        } else {
            g2.setColor(UiTheme.CREAM);
            UiText.drawString(g2, "↑/↓ Pilih   ENTER Jual 1   X Jual semua jenis   R Jual seluruh inventory",
                    x + 30, footerY + 30);
        }
        g2.setColor(UiTheme.MUTED);
        UiText.drawString(g2, "E / ESC Tutup toko", x + 30, footerY + 53);
    }

    private static void drawEmptyListState(Graphics2D g2, int x, int y, int width, int height) {
        int iconSize = Math.max(44, Math.min(68, height / 5));
        int iconX = x + 4;
        int iconY = y + 2;
        g2.setColor(new Color(255, 255, 255, 22));
        g2.fillOval(iconX, iconY, iconSize, iconSize);
        g2.setColor(new Color(164, 181, 199));
        g2.setFont(UiTheme.font(Font.BOLD, Math.max(24, iconSize / 2)));
        UiTheme.drawCentered(g2, "—", iconX + iconSize / 2,
                iconY + iconSize / 2 + g2.getFontMetrics().getAscent() / 3);

        int textX = iconX + iconSize + 18;
        int titleY = iconY + 24;
        g2.setFont(UiTheme.font(Font.BOLD, 21));
        g2.setColor(UiTheme.CREAM);
        UiText.drawString(g2, "Belum ada ikan", textX, titleY);
        g2.setFont(UiTheme.font(Font.PLAIN, 14));
        g2.setColor(UiTheme.MUTED);
        UiText.drawString(g2, "Inventory penjualan masih kosong.", textX, titleY + 25);

        int dividerY = iconY + iconSize + 26;
        g2.setColor(new Color(255, 255, 255, 24));
        g2.fillRect(x, dividerY, width, 1);

        g2.setFont(UiTheme.font(Font.BOLD, 14));
        g2.setColor(new Color(205, 214, 226));
        UiText.drawString(g2, "CARA MENAMBAH STOK", x, dividerY + 34);
        g2.setFont(UiTheme.font(Font.PLAIN, 14));
        g2.setColor(UiTheme.MUTED);
        UiText.drawString(g2, "1. Tutup toko dan mulai memancing.", x, dividerY + 62);
        UiText.drawString(g2, "2. Ikan yang tertangkap masuk ke inventory.", x, dividerY + 87);
        UiText.drawString(g2, "3. Kembali ke toko untuk menjualnya.", x, dividerY + 112);
    }

    private static void drawEmptySummary(Graphics2D g2, int x, int y, int width, int height) {
        g2.setFont(UiTheme.font(Font.BOLD, 18));
        g2.setColor(UiTheme.CREAM);
        UiText.drawString(g2, "RINGKASAN INVENTORY", x, y + 22);

        int cardY = y + 48;
        int cardH = 82;
        g2.setColor(new Color(255, 255, 255, 13));
        g2.fillRoundRect(x, cardY, width, cardH, 16, 16);
        g2.setColor(new Color(255, 255, 255, 32));
        g2.drawRoundRect(x, cardY, width, cardH, 16, 16);

        g2.setFont(UiTheme.font(Font.BOLD, 13));
        g2.setColor(UiTheme.MUTED);
        UiText.drawString(g2, "JUMLAH IKAN", x + 18, cardY + 28);
        UiText.drawString(g2, "TOTAL NILAI", x + width / 2 + 10, cardY + 28);
        g2.setFont(UiTheme.font(Font.BOLD, 24));
        g2.setColor(UiTheme.WATER);
        UiText.drawString(g2, "0", x + 18, cardY + 61);
        g2.setColor(UiTheme.GOLD);
        UiText.drawString(g2, "Rp 0", x + width / 2 + 10, cardY + 61);

        g2.setFont(UiTheme.font(Font.PLAIN, 14));
        g2.setColor(UiTheme.MUTED);
        String note = "Panel detail akan menampilkan berat, rarity, harga satuan, dan nilai total ikan yang dipilih.";
        drawWrapped(g2, note, x, cardY + cardH + 34, width, 22);
    }

    private static void drawWrapped(Graphics2D g2, String text, int x, int y,
                                    int width, int lineHeight) {
        StringBuilder line = new StringBuilder();
        int currentY = y;
        for (String word : text.split(" ")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (UiText.stringWidth(g2, candidate) > width && line.length() > 0) {
                UiText.drawString(g2, line.toString(), x, currentY);
                currentY += lineHeight;
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0) UiText.drawString(g2, line.toString(), x, currentY);
    }

    private static void drawList(Graphics2D g2, GamePanel panel,
                                 List<InventoryService.InventoryEntry> entries,
                                 int x, int y, int width, int height) {
        int visibleRows = Math.max(4, Math.min(7, height / 64));
        int first = Math.max(0, Math.min(panel.shopInventorySelection - visibleRows / 2,
                Math.max(0, entries.size() - visibleRows)));
        int rowH = height / visibleRows;
        for (int row = 0; row < visibleRows && first + row < entries.size(); row++) {
            int index = first + row;
            InventoryService.InventoryEntry entry = entries.get(index);
            boolean selected = index == panel.shopInventorySelection;
            int rowY = y + row * rowH;
            if (selected) {
                g2.setColor(new Color(255, 190, 64, 45));
                g2.fillRoundRect(x, rowY + 3, width, rowH - 6, 14, 14);
                g2.setColor(UiTheme.GOLD);
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(x, rowY + 3, width, rowH - 6, 14, 14);
                g2.setStroke(new BasicStroke(1f));
            }
            g2.setFont(UiTheme.font(Font.BOLD, 15));
            g2.setColor(UiTheme.CREAM);
            UiText.drawString(g2, RenderSupport.fitText(g2, entry.fish.name, width - 155),
                    x + 14, rowY + 25);
            g2.setFont(UiTheme.font(Font.PLAIN, 12));
            g2.setColor(RenderSupport.rarityColor(entry.fish.rarity));
            UiText.drawString(g2, entry.fish.rarity, x + 14, rowY + 45);
            g2.setFont(UiTheme.font(Font.BOLD, 14));
            g2.setColor(UiTheme.GOLD);
            String count = "x" + entry.count;
            UiText.drawString(g2, count,
                    x + width - 14 - UiText.stringWidth(g2, count), rowY + 25);
            g2.setFont(UiTheme.font(Font.PLAIN, 12));
            g2.setColor(UiTheme.MUTED);
            String price = "Rp " + String.format("%,d", entry.fish.price) + " / ekor";
            UiText.drawString(g2, price,
                    x + width - 14 - UiText.stringWidth(g2, price), rowY + 45);
        }
    }

    private static void drawDetails(Graphics2D g2, GamePanel panel,
                                    InventoryService.InventoryEntry entry,
                                    int x, int y, int width, int height) {
        int previewH = Math.max(150, height * 52 / 100);
        RenderSupport.drawImageContain(g2, panel.fishImages.get(entry.fish.name),
                x, y, width, previewH);
        int textY = y + previewH + 18;
        g2.setFont(UiTheme.font(Font.BOLD, 24));
        g2.setColor(UiTheme.CREAM);
        UiText.drawString(g2, RenderSupport.fitText(g2, entry.fish.name, width), x, textY);
        g2.setFont(UiTheme.font(Font.BOLD, 14));
        g2.setColor(RenderSupport.rarityColor(entry.fish.rarity));
        UiText.drawString(g2, entry.fish.rarity.toUpperCase(), x, textY + 26);
        g2.setFont(UiTheme.font(Font.PLAIN, 14));
        g2.setColor(UiTheme.MUTED);
        UiText.drawString(g2, "Berat: " + entry.fish.weight + " Kg", x, textY + 54);
        UiText.drawString(g2, "Jumlah inventory: " + entry.count, x, textY + 78);
        g2.setFont(UiTheme.font(Font.BOLD, 17));
        g2.setColor(UiTheme.GOLD);
        UiText.drawString(g2, "Harga satuan: Rp " + String.format("%,d", entry.fish.price),
                x, textY + 110);
        UiText.drawString(g2, "Total jenis ini: Rp " + String.format("%,d", entry.totalValue()),
                x, textY + 137);
    }
}
