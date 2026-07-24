import java.awt.*;

final class QteScreenRenderer {
    private QteScreenRenderer() {}

    static void render(Graphics2D g2, int cx, int cy, GamePanel p) {
            g2.setColor(new Color(0, 0, 0, 215));
            g2.fillRect(0, 0, p.SCREEN_WIDTH, p.SCREEN_HEIGHT);

            int w = 540, h = 280;
            int x = cx - w / 2, y = cy - h / 2;

            g2.setColor(new Color(22, 6, 38, 245));
            g2.fillRoundRect(x, y, w, h, 20, 20);
            g2.setColor(new Color(145, 45, 235));
            g2.setStroke(new BasicStroke(3.5f));
            g2.drawRoundRect(x, y, w, h, 20, 20);

            g2.setFont(UiTheme.displayFont(Font.BOLD, 32));
            g2.setColor(new Color(190, 95, 255));
            UiText.drawString(g2, "☠ RACUN MATA KAIL!", cx - 140, y + 55);

            g2.setFont(UiTheme.font(Font.PLAIN, 15));
            g2.setColor(new Color(210, 200, 235));
            UiText.drawString(g2, "Tekan urutan tombol panah berikut secepatnya!", cx - 165, y + 90);

            int count = p.targetQteList.size();
            int keyW = 60, gap = 15;
            int startX = cx - ((count * keyW) + ((count - 1) * gap)) / 2;
            g2.setFont(UiTheme.font(Font.BOLD, 30));

            for (int i = 0; i < count; i++) {
                char targetKey = p.targetQteList.get(i);
                boolean isTyped = i < p.qteInputLog.length();

                int kx = startX + i * (keyW + gap);
                int ky = y + 125;

                g2.setColor(isTyped ? new Color(90, 220, 90, 80) : new Color(32, 20, 48));
                g2.fillRoundRect(kx, ky, keyW, keyW, 12, 12);
                g2.setColor(isTyped ? new Color(80, 210, 100) : new Color(138, 80, 215));
                g2.setStroke(new BasicStroke(2.5f));
                g2.drawRoundRect(kx, ky, keyW, keyW, 12, 12);

                g2.setColor(isTyped ? new Color(120, 255, 120) : Color.WHITE);
                String btn = String.valueOf(targetKey);
                if (targetKey == 'W') btn = "↑";
                if (targetKey == 'A') btn = "←";
                if (targetKey == 'S') btn = "↓";
                if (targetKey == 'D') btn = "→";

                UiText.drawString(g2, btn, kx + (keyW - UiText.stringWidth(g2, btn)) / 2, ky + 42);

                // Centang hijau sebagai bukti tombol telah ditekan
                if (isTyped) {
                    Font oldFont = g2.getFont();
                    g2.setFont(UiTheme.font(Font.BOLD, 17));
                    g2.setColor(new Color(80, 255, 100));
                    UiText.drawString(g2, "✓", kx + keyW - 16, ky + 18);
                    g2.setFont(oldFont);
                }
            }

            // Timer
            int barW = w - 80;
            int barH = 14;
            int bx = cx - barW / 2;
            int by = y + 215;
            float ratio = 1.0f - (float) p.qteTimer / p.qteMaxTime;
            ratio = Math.max(0f, Math.min(1f, ratio));

            g2.setColor(new Color(35, 10, 48));
            g2.fillRoundRect(bx, by, barW, barH, 7, 7);

            if (ratio > 0.4f) {
                g2.setColor(new Color(145, 45, 235));
            } else {
                g2.setColor(new Color(255, 65, 65));
            }
            g2.fillRoundRect(bx, by, (int)(barW * ratio), barH, 7, 7);
            g2.setColor(new Color(255, 255, 255, 60));
            g2.drawRoundRect(bx, by, barW, barH, 7, 7);
        }
}
