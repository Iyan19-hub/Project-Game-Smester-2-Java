import java.awt.*;

/**
 * Compact credits pop-up. The member names remain centralized in CreditsData,
 * so content changes do not require editing this renderer.
 */
final class CreditsRenderer {
    private CreditsRenderer() {
    }

    static void render(Graphics2D g2, int cx, int cy, GamePanel panel) {
        drawStaticMenuBackdrop(g2, cx, cy, panel);
        drawScreenDimmer(g2, panel);
        drawPopup(g2, cx, cy, panel);
    }

    /**
     * Draws a static main-menu background while credits are open. This does not
     * invoke JavaFX video playback and therefore avoids loading the menu video.
     */
    private static void drawStaticMenuBackdrop(Graphics2D g2, int cx, int cy, GamePanel panel) {
        g2.setPaint(new GradientPaint(0, 0, new Color(11, 24, 43),
                0, panel.SCREEN_HEIGHT, new Color(13, 8, 28)));
        g2.fillRect(0, 0, panel.SCREEN_WIDTH, panel.SCREEN_HEIGHT);

        Composite oldComposite = g2.getComposite();
        g2.setComposite(AlphaComposite.SrcOver.derive(0.18f));
        g2.setColor(new Color(66, 149, 190));
        int waveGap = Math.max(36, UiTheme.uiScale(panel, 70));
        for (int y = panel.SCREEN_HEIGHT / 2; y < panel.SCREEN_HEIGHT; y += waveGap) {
            g2.drawArc(-panel.SCREEN_WIDTH / 4, y,
                    panel.SCREEN_WIDTH * 3 / 2, waveGap, 5, 170);
        }
        g2.setComposite(oldComposite);

        MainMenuRenderer.render(g2, cx, cy, panel);
    }

    private static void drawScreenDimmer(Graphics2D g2, GamePanel panel) {
        Composite oldComposite = g2.getComposite();
        g2.setComposite(AlphaComposite.SrcOver.derive(0.76f));
        g2.setPaint(new GradientPaint(0, 0, new Color(3, 6, 15),
                0, panel.SCREEN_HEIGHT, new Color(13, 5, 20)));
        g2.fillRect(0, 0, panel.SCREEN_WIDTH, panel.SCREEN_HEIGHT);
        g2.setComposite(oldComposite);
        UiTheme.drawVignette(g2, panel.SCREEN_WIDTH, panel.SCREEN_HEIGHT);
    }

    private static void drawPopup(Graphics2D g2, int cx, int cy, GamePanel panel) {
        int horizontalMargin = UiTheme.uiScale(panel, 80);
        int popupW = Math.min(UiTheme.uiScale(panel, 760),
                panel.SCREEN_WIDTH - horizontalMargin * 2);
        int popupH = Math.min(UiTheme.uiScale(panel, 590),
                panel.SCREEN_HEIGHT - UiTheme.uiScale(panel, 120));
        int popupX = cx - popupW / 2;
        int popupY = cy - popupH / 2;
        int radius = UiTheme.uiScale(panel, 28);

        g2.setColor(new Color(0, 0, 0, 150));
        g2.fillRoundRect(popupX + UiTheme.uiScale(panel, 10),
                popupY + UiTheme.uiScale(panel, 13), popupW, popupH, radius, radius);

        g2.setPaint(new GradientPaint(popupX, popupY,
                new Color(62, 29, 35, 248),
                popupX + popupW, popupY + popupH,
                new Color(11, 22, 40, 248)));
        g2.fillRoundRect(popupX, popupY, popupW, popupH, radius, radius);

        g2.setStroke(new BasicStroke(UiTheme.uiScale(panel, 2)));
        g2.setColor(new Color(244, 174, 73, 220));
        g2.drawRoundRect(popupX, popupY, popupW, popupH, radius, radius);
        g2.setStroke(new BasicStroke(1f));

        int inset = UiTheme.uiScale(panel, 8);
        g2.setColor(new Color(255, 255, 255, 25));
        g2.drawRoundRect(popupX + inset, popupY + inset,
                popupW - inset * 2, popupH - inset * 2,
                radius - inset / 2, radius - inset / 2);

        int pad = UiTheme.uiScale(panel, 34);
        int contentX = popupX + pad;
        int contentW = popupW - pad * 2;

        drawHeader(g2, panel, contentX, popupY + UiTheme.uiScale(panel, 30), contentW);
        drawMemberList(g2, panel, contentX,
                popupY + UiTheme.uiScale(panel, 160), contentW);
        drawFooter(g2, panel, contentX,
                popupY + popupH - UiTheme.uiScale(panel, 72), contentW);
    }

    private static void drawHeader(Graphics2D g2, GamePanel panel,
                                   int x, int y, int width) {
        int badgeW = UiTheme.uiScale(panel, 190);
        int badgeH = UiTheme.uiScale(panel, 34);
        UiTheme.drawPill(g2, x, y, badgeW, badgeH, UiTheme.GOLD);

        g2.setFont(UiTheme.font(Font.BOLD, UiTheme.uiScale(panel, 13)));
        g2.setColor(UiTheme.CREAM);
        UiText.drawString(g2, CreditsData.GROUP_TITLE,
                x + UiTheme.uiScale(panel, 16), y + UiTheme.uiScale(panel, 23));

        g2.setFont(UiTheme.displayFont(Font.BOLD, UiTheme.uiScale(panel, 38)));
        g2.setColor(UiTheme.CREAM);
        UiText.drawString(g2, "CREDITS", x, y + UiTheme.uiScale(panel, 78));

        g2.setColor(new Color(255, 206, 104, 185));
        g2.fillRoundRect(x, y + UiTheme.uiScale(panel, 92),
                width, UiTheme.uiScale(panel, 3), 3, 3);

        g2.setFont(UiTheme.font(Font.PLAIN, UiTheme.uiScale(panel, 14)));
        g2.setColor(new Color(220, 228, 238));
        String description = RenderSupport.fitText(g2, CreditsData.DESCRIPTION, width);
        UiText.drawString(g2, description, x, y + UiTheme.uiScale(panel, 120));
    }

    private static void drawMemberList(Graphics2D g2, GamePanel panel,
                                       int x, int y, int width) {
        int rowH = UiTheme.uiScale(panel, 68);
        int gap = UiTheme.uiScale(panel, 12);

        for (int index = 0; index < CreditsData.MEMBERS.size(); index++) {
            int rowY = y + index * (rowH + gap);
            drawMemberRow(g2, panel, x, rowY, width, rowH,
                    index + 1, CreditsData.MEMBERS.get(index));
        }
    }

    private static void drawMemberRow(Graphics2D g2, GamePanel panel,
                                      int x, int y, int width, int height,
                                      int number, String memberText) {
        int radius = UiTheme.uiScale(panel, 16);
        boolean even = number % 2 == 0;

        g2.setColor(new Color(0, 0, 0, 60));
        g2.fillRoundRect(x + UiTheme.uiScale(panel, 3),
                y + UiTheme.uiScale(panel, 5), width, height, radius, radius);

        g2.setPaint(new GradientPaint(x, y,
                even ? new Color(25, 31, 52, 235) : new Color(43, 27, 43, 235),
                x + width, y + height,
                new Color(10, 19, 34, 235)));
        g2.fillRoundRect(x, y, width, height, radius, radius);

        g2.setColor(new Color(230, 171, 76, 135));
        g2.drawRoundRect(x, y, width, height, radius, radius);

        int accentW = UiTheme.uiScale(panel, 6);
        g2.setColor(UiTheme.GOLD);
        g2.fillRoundRect(x + UiTheme.uiScale(panel, 12),
                y + UiTheme.uiScale(panel, 12), accentW,
                height - UiTheme.uiScale(panel, 24), accentW, accentW);

        int badgeSize = UiTheme.uiScale(panel, 40);
        int badgeX = x + UiTheme.uiScale(panel, 30);
        int badgeY = y + (height - badgeSize) / 2;
        g2.setPaint(new GradientPaint(badgeX, badgeY,
                new Color(255, 226, 130),
                badgeX, badgeY + badgeSize,
                new Color(211, 137, 55)));
        g2.fillOval(badgeX, badgeY, badgeSize, badgeSize);
        g2.setColor(new Color(98, 48, 18));
        g2.drawOval(badgeX, badgeY, badgeSize, badgeSize);

        g2.setFont(UiTheme.strongFont(UiTheme.uiScale(panel, 15)));
        g2.setColor(new Color(91, 42, 16));
        UiTheme.drawCentered(g2, String.valueOf(number),
                badgeX + badgeSize / 2,
                badgeY + badgeSize / 2 + UiTheme.uiScale(panel, 6));

        String cleanName = memberText.replaceFirst("^\\d+\\.\\s*", "");
        int nameX = badgeX + badgeSize + UiTheme.uiScale(panel, 18);
        g2.setFont(UiTheme.strongFont(UiTheme.uiScale(panel, 18)));
        g2.setColor(UiTheme.CREAM);
        UiText.drawString(g2, RenderSupport.fitText(g2, cleanName,
                        width - (nameX - x) - UiTheme.uiScale(panel, 20)),
                nameX, y + height / 2 + UiTheme.uiScale(panel, 7));
    }

    private static void drawFooter(Graphics2D g2, GamePanel panel,
                                   int x, int y, int width) {
        g2.setFont(UiTheme.font(Font.BOLD, UiTheme.uiScale(panel, 13)));
        g2.setColor(new Color(205, 214, 225));
        UiText.drawString(g2, CreditsData.FOOTER,
                x, y + UiTheme.uiScale(panel, 28));

        int hintW = UiTheme.uiScale(panel, 250);
        int hintH = UiTheme.uiScale(panel, 42);
        int hintX = x + width - hintW;
        UiTheme.drawGlassPanel(g2, hintX, y, hintW, hintH, hintH);
        UiTheme.drawKeyCap(g2, "ESC",
                hintX + UiTheme.uiScale(panel, 12),
                y + UiTheme.uiScale(panel, 5),
                UiTheme.uiScale(panel, 48),
                UiTheme.uiScale(panel, 32));
        g2.setFont(UiTheme.font(Font.BOLD, UiTheme.uiScale(panel, 12)));
        g2.setColor(UiTheme.CREAM);
        UiText.drawString(g2, "Tutup credits",
                hintX + UiTheme.uiScale(panel, 74),
                y + UiTheme.uiScale(panel, 26));
    }
}
