import java.awt.*;

final class PauseOverlayRenderer {
    private PauseOverlayRenderer() {}

    static void render(Graphics2D g2, int cx, int cy, GamePanel p) {
            g2.setColor(new Color(4, 7, 13, 218));
            g2.fillRect(0, 0, p.SCREEN_WIDTH, p.SCREEN_HEIGHT);
            UiTheme.drawVignette(g2, p.SCREEN_WIDTH, p.SCREEN_HEIGHT);

            int width = UiTheme.uiScale(p, 510);
            int height = UiTheme.uiScale(p, 430);
            int x = cx - width / 2;
            int y = cy - height / 2;
            UiTheme.drawPanel(g2, x, y, width, height, UiTheme.uiScale(p, 30));

            int iconSize = UiTheme.uiScale(p, 56);
            int iconX = cx - iconSize / 2;
            int iconY = y + UiTheme.uiScale(p, 25);
            g2.setColor(new Color(255, 205, 91, 38));
            g2.fillOval(iconX, iconY, iconSize, iconSize);
            g2.setColor(UiTheme.GOLD);
            g2.setStroke(new BasicStroke(UiTheme.uiScale(p, 2)));
            g2.drawOval(iconX, iconY, iconSize, iconSize);
            g2.setFont(UiTheme.font(Font.BOLD, UiTheme.uiScale(p, 27)));
            UiTheme.drawCentered(g2, "Ⅱ", cx, iconY + UiTheme.uiScale(p, 38));

            g2.setFont(UiTheme.displayFont(Font.BOLD, UiTheme.uiScale(p, 28)));
            g2.setColor(UiTheme.GOLD);
            UiTheme.drawCentered(g2, "GAME DIJEDA", cx, y + UiTheme.uiScale(p, 112));
            g2.setFont(UiTheme.font(Font.PLAIN, UiTheme.uiScale(p, 14)));
            g2.setColor(UiTheme.MUTED);
            UiTheme.drawCentered(g2, "Progress akan tersimpan saat kembali ke menu atau keluar.",
                    cx, y + UiTheme.uiScale(p, 140));

            String[] labels = {"LANJUTKAN", "MENU UTAMA", "KELUAR"};
            int buttonW = UiTheme.uiScale(p, 275);
            int buttonH = UiTheme.uiScale(p, 78);
            int firstY = y + UiTheme.uiScale(p, 162);
            int gap = UiTheme.uiScale(p, 13);

            for (int index = 0; index < labels.length; index++) {
                boolean selected = p.pauseMenuIndex == index;
                int buttonX = cx - buttonW / 2;
                int buttonY = firstY + index * (buttonH + gap);
                drawPauseButton(g2, p, buttonX, buttonY, buttonW, buttonH,
                        labels[index], selected);
            }

            g2.setFont(UiTheme.strongFont(UiTheme.uiScale(p, 13)));
            g2.setColor(UiTheme.MUTED);
            UiTheme.drawCentered(g2, "↑ ↓ Navigasi   •   ENTER Konfirmasi   •   P Kembali",
                    cx, y + height - UiTheme.uiScale(p, 21));
        }

    private static void drawPauseButton(Graphics2D g2, GamePanel p,
                                            int x, int y, int width, int height,
                                            String label, boolean selected) {
            g2.setPaint(new GradientPaint(x, y,
                    selected ? new Color(178, 80, 42) : new Color(92, 43, 35),
                    x, y + height,
                    selected ? new Color(94, 37, 31) : new Color(42, 26, 31)));
            g2.fillRoundRect(x, y, width, height,
                    UiTheme.uiScale(p, 16), UiTheme.uiScale(p, 16));
            g2.setColor(selected ? new Color(255, 218, 120) : new Color(174, 112, 70));
            g2.setStroke(new BasicStroke(selected ? UiTheme.uiScale(p, 3) : UiTheme.uiScale(p, 2)));
            g2.drawRoundRect(x, y, width, height,
                    UiTheme.uiScale(p, 16), UiTheme.uiScale(p, 16));
            g2.setFont(UiTheme.strongFont(UiTheme.uiScale(p, 18)));
            g2.setColor(UiTheme.CREAM);
            UiTheme.drawCentered(g2, label, x + width / 2,
                    y + height / 2 + UiTheme.uiScale(p, 7));
        }
}
