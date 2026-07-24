import java.awt.*;

final class MainMenuRenderer {
    private MainMenuRenderer() {}

    static void render(Graphics2D g2, int cx, int cy, GamePanel p) {
        UiTheme.drawVignette(g2, p.SCREEN_WIDTH, p.SCREEN_HEIGHT);

        int margin = UiTheme.uiScale(p, 48);
        int brandW = Math.min(UiTheme.uiScale(p, 620), p.SCREEN_WIDTH / 2);
        int brandH = UiTheme.uiScale(p, 230);
        int brandX = margin;
        int brandY = UiTheme.uiScale(p, 54);
        UiTheme.drawGlassPanel(g2, brandX, brandY, brandW, brandH, UiTheme.uiScale(p, 28));

        g2.setFont(UiTheme.displayFont(Font.BOLD, UiTheme.uiScale(p, 47)));
        RenderSupport.drawShadowText(g2, "ARCANE ANGLER", brandX + UiTheme.uiScale(p, 34),
                brandY + UiTheme.uiScale(p, 69), UiTheme.CREAM, new Color(0, 0, 0, 170));
        g2.setFont(UiTheme.font(Font.BOLD, UiTheme.uiScale(p, 19)));
        g2.setColor(UiTheme.GOLD);
        UiText.drawString(g2, "TRADITIONAL BOAT FISHING", brandX + UiTheme.uiScale(p, 37),
                brandY + UiTheme.uiScale(p, 105));
        g2.setFont(UiTheme.font(Font.PLAIN, UiTheme.uiScale(p, 16)));
        g2.setColor(new Color(225, 232, 240));
        RenderSupport.drawWrappedString(g2,
                "Jelajahi Sungai Danau dan Laut Lepas, simpan hasil tangkapan di inventory, "
                        + "lalu jual ikan melalui toko.",
                brandX + UiTheme.uiScale(p, 37), brandY + UiTheme.uiScale(p, 142),
                brandW - UiTheme.uiScale(p, 74));

        int statsY = brandY + brandH - UiTheme.uiScale(p, 57);
        UiTheme.drawPill(g2, brandX + UiTheme.uiScale(p, 34), statsY,
                UiTheme.uiScale(p, 205), UiTheme.uiScale(p, 38), UiTheme.WATER);
        UiTheme.drawPill(g2, brandX + UiTheme.uiScale(p, 251), statsY,
                UiTheme.uiScale(p, 230), UiTheme.uiScale(p, 38), UiTheme.GOLD);
        g2.setFont(UiTheme.font(Font.BOLD, UiTheme.uiScale(p, 14)));
        g2.setColor(UiTheme.CREAM);
        UiText.drawString(g2, "INVENTORY  " + InventoryService.totalCount(p),
                brandX + UiTheme.uiScale(p, 52), statsY + UiTheme.uiScale(p, 25));
        UiText.drawString(g2, "KOIN  Rp " + String.format("%,d", p.gold),
                brandX + UiTheme.uiScale(p, 271), statsY + UiTheme.uiScale(p, 25));

        String[] labels = {"Mainkan", "Upgrade", "Album", "Inventory", "Credits", "Keluar"};
        String[] descriptions = {
                "Pilih lokasi dan mulai memancing",
                "Tingkatkan perlengkapan",
                "Lihat ikan yang pernah ditemukan",
                "Lihat ikan yang sedang dimiliki",
                "Lihat anggota Kelompok 02",
                "Tutup permainan"
        };

        int menuW = UiTheme.uiScale(p, 400);
        int menuH = Math.min(UiTheme.uiScale(p, 570), p.SCREEN_HEIGHT - margin * 2 - UiTheme.uiScale(p, 30));
        int menuX = p.SCREEN_WIDTH - margin - menuW;
        int menuY = Math.max(UiTheme.uiScale(p, 30), cy - menuH / 2);
        UiTheme.drawPanel(g2, menuX, menuY, menuW, menuH, UiTheme.uiScale(p, 30));

        g2.setFont(UiTheme.strongFont(UiTheme.uiScale(p, 18)));
        g2.setColor(UiTheme.GOLD);
        UiText.drawString(g2, "MENU UTAMA", menuX + UiTheme.uiScale(p, 31), menuY + UiTheme.uiScale(p, 43));
        g2.setColor(new Color(255, 255, 255, 45));
        g2.fillRoundRect(menuX + UiTheme.uiScale(p, 30), menuY + UiTheme.uiScale(p, 56),
                menuW - UiTheme.uiScale(p, 60), 2, 2, 2);

        int firstY = menuY + UiTheme.uiScale(p, 72);
        int bottomPadding = UiTheme.uiScale(p, 18);
        int gap = UiTheme.uiScale(p, 7);
        int buttonW = menuW - UiTheme.uiScale(p, 78);
        int available = menuH - (firstY - menuY) - bottomPadding - gap * (labels.length - 1);
        int buttonH = Math.max(UiTheme.uiScale(p, 67), available / labels.length);
        for (int index = 0; index < labels.length; index++) {
            int x = menuX + (menuW - buttonW) / 2;
            int y = firstY + index * (buttonH + gap);
            drawMenuButton(g2, p, x, y, buttonW, buttonH,
                    labels[index], descriptions[index], p.menuIndex == index);
        }

        int footerW = UiTheme.uiScale(p, 455);
        int footerH = UiTheme.uiScale(p, 54);
        int footerX = p.SCREEN_WIDTH - margin - footerW;
        int footerY = p.SCREEN_HEIGHT - margin - footerH;
        if (footerY > menuY + menuH + 8) {
            UiTheme.drawGlassPanel(g2, footerX, footerY, footerW, footerH, footerH);
            int keySize = UiTheme.uiScale(p, 34);
            UiTheme.drawKeyCap(g2, "↑", footerX + UiTheme.uiScale(p, 18), footerY + UiTheme.uiScale(p, 10), keySize, keySize);
            UiTheme.drawKeyCap(g2, "↓", footerX + UiTheme.uiScale(p, 58), footerY + UiTheme.uiScale(p, 10), keySize, keySize);
            g2.setFont(UiTheme.strongFont(UiTheme.uiScale(p, 13)));
            g2.setColor(UiTheme.MUTED);
            UiText.drawString(g2, "PILIH", footerX + UiTheme.uiScale(p, 103), footerY + UiTheme.uiScale(p, 33));
            UiTheme.drawKeyCap(g2, "ENTER", footerX + UiTheme.uiScale(p, 176), footerY + UiTheme.uiScale(p, 10),
                    UiTheme.uiScale(p, 76), keySize);
            UiText.drawString(g2, "KONFIRMASI", footerX + UiTheme.uiScale(p, 267), footerY + UiTheme.uiScale(p, 33));
        }
    }

    private static void drawMenuButton(Graphics2D g2, GamePanel p,
                                       int x, int y, int width, int height,
                                       String label, String description, boolean selected) {
        if (selected) {
            g2.setColor(new Color(255, 194, 74, 42));
            g2.fillRoundRect(x - UiTheme.uiScale(p, 10), y - UiTheme.uiScale(p, 4),
                    width + UiTheme.uiScale(p, 20), height + UiTheme.uiScale(p, 8),
                    UiTheme.uiScale(p, 18), UiTheme.uiScale(p, 18));
        }
        g2.setPaint(new GradientPaint(x, y,
                selected ? new Color(184, 83, 42) : new Color(112, 49, 36),
                x, y + height,
                selected ? new Color(112, 45, 31) : new Color(54, 29, 31)));
        g2.fillRoundRect(x, y, width, height, UiTheme.uiScale(p, 16), UiTheme.uiScale(p, 16));
        g2.setColor(selected ? new Color(255, 219, 124) : new Color(193, 130, 74));
        g2.setStroke(new BasicStroke(selected ? UiTheme.uiScale(p, 3) : UiTheme.uiScale(p, 2)));
        g2.drawRoundRect(x, y, width, height, UiTheme.uiScale(p, 16), UiTheme.uiScale(p, 16));
        g2.setStroke(new BasicStroke(1f));

        int accentW = UiTheme.uiScale(p, 7);
        g2.setColor(selected ? UiTheme.GOLD : new Color(122, 75, 59));
        g2.fillRoundRect(x + UiTheme.uiScale(p, 12), y + UiTheme.uiScale(p, 11),
                accentW, height - UiTheme.uiScale(p, 22), accentW, accentW);

        int labelY = y + Math.max(UiTheme.uiScale(p, 29), height * 45 / 100);
        g2.setFont(UiTheme.strongFont(UiTheme.uiScale(p, 18)));
        g2.setColor(UiTheme.CREAM);
        UiText.drawString(g2, label, x + UiTheme.uiScale(p, 36), labelY);
        g2.setFont(UiTheme.font(Font.PLAIN, UiTheme.uiScale(p, 12)));
        g2.setColor(selected ? new Color(255, 226, 166) : UiTheme.MUTED);
        UiText.drawString(g2, RenderSupport.fitText(g2, description, width - UiTheme.uiScale(p, 55)),
                x + UiTheme.uiScale(p, 36), Math.min(y + height - UiTheme.uiScale(p, 12), labelY + UiTheme.uiScale(p, 23)));

        if (selected) {
            int markerX = x - UiTheme.uiScale(p, 24);
            int markerY = y + height / 2;
            Polygon marker = new Polygon(
                    new int[]{markerX, markerX - UiTheme.uiScale(p, 12), markerX - UiTheme.uiScale(p, 12)},
                    new int[]{markerY, markerY - UiTheme.uiScale(p, 9), markerY + UiTheme.uiScale(p, 9)}, 3);
            g2.setColor(UiTheme.GOLD);
            g2.fillPolygon(marker);
        }
    }
}
