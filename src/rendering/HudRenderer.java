import java.awt.*;

final class HudRenderer {
    private HudRenderer() {}

    static void render(Graphics2D g2, int cx, int cy, GamePanel p) {
        int margin = UiTheme.uiScale(p, 22);
        int topH = UiTheme.uiScale(p, 58);
        int topW = Math.min(UiTheme.uiScale(p, 1030), p.SCREEN_WIDTH - margin * 2);
        int topX = cx - topW / 2;
        UiTheme.drawGlassPanel(g2, topX, margin, topW, topH, UiTheme.uiScale(p, 18));

        String instruction = instructionFor(p);
        Color instructionColor = instructionColorFor(p);
        g2.setFont(UiTheme.font(Font.BOLD, UiTheme.uiScale(p, 14)));
        g2.setColor(instructionColor);
        String fittedInstruction = RenderSupport.fitText(g2, instruction, topW - UiTheme.uiScale(p, 42));
        UiTheme.drawCentered(g2, fittedInstruction, cx, margin + UiTheme.uiScale(p, 36));

        int pillH = UiTheme.uiScale(p, 48);
        int fishW = UiTheme.uiScale(p, 240);
        int goldW = UiTheme.uiScale(p, 245);
        int pillY = p.SCREEN_HEIGHT - margin - pillH;
        UiTheme.drawPill(g2, margin, pillY, fishW, pillH, UiTheme.WATER);
        UiTheme.drawPill(g2, p.SCREEN_WIDTH - margin - goldW, pillY, goldW, pillH, UiTheme.GOLD);

        g2.setFont(UiTheme.font(Font.BOLD, UiTheme.uiScale(p, 14)));
        g2.setColor(UiTheme.CREAM);
        UiText.drawString(g2, "INVENTORY", margin + UiTheme.uiScale(p, 17), pillY + UiTheme.uiScale(p, 20));
        g2.setFont(UiTheme.font(Font.BOLD, UiTheme.uiScale(p, 18)));
        g2.setColor(new Color(140, 228, 255));
        UiText.drawString(g2, InventoryService.totalCount(p) + " IKAN", margin + UiTheme.uiScale(p, 17),
                pillY + UiTheme.uiScale(p, 39));

        int goldX = p.SCREEN_WIDTH - margin - goldW;
        g2.setFont(UiTheme.font(Font.BOLD, UiTheme.uiScale(p, 14)));
        g2.setColor(UiTheme.CREAM);
        UiText.drawString(g2, "KOIN", goldX + UiTheme.uiScale(p, 18), pillY + UiTheme.uiScale(p, 20));
        g2.setFont(UiTheme.font(Font.BOLD, UiTheme.uiScale(p, 18)));
        g2.setColor(UiTheme.GOLD);
        UiText.drawString(g2, "Rp " + String.format("%,d", p.gold), goldX + UiTheme.uiScale(p, 18),
                pillY + UiTheme.uiScale(p, 39));

        drawQuickActions(g2, p, cx, pillY, pillH);
        drawNotification(g2, p, margin, pillY);
    }

    private static String instructionFor(GamePanel p) {
        return switch (p.currentState) {
            case WALKING -> WorldInteractionService.isNearShop(p)
                    ? "A / D Bergerak   •   E Buka toko   •   I Inventory   •   SPASI Memancing"
                    : "A / D Bergerak   •   I Inventory   •   SPASI Lempar kail   •   Dekati toko untuk menjual";
            case CASTING -> "Melempar kail ke titik pancing...";
            case WAITING -> p.isBaitBitten
                    ? "IKAN MENGGIGIT! Tekan SPASI sekarang."
                    : "Menunggu ikan menggigit umpan...";
            case MINIGAME -> "Tahan SPASI untuk naik, lepaskan untuk turun. Pertahankan cursor pada zona ikan.";
            case FISH_SHOP -> "Transaksi toko sedang dibuka.";
            default -> "";
        };
    }

    private static Color instructionColorFor(GamePanel p) {
        if (p.currentState == GamePanel.State.WAITING && p.isBaitBitten) return UiTheme.GOLD;
        if (p.currentState == GamePanel.State.CASTING) return new Color(112, 220, 255);
        if (p.currentState == GamePanel.State.MINIGAME) return new Color(255, 213, 116);
        return new Color(222, 235, 247);
    }

    private static void drawQuickActions(Graphics2D g2, GamePanel p, int centerX, int y, int height) {
        int inventoryW = measureActionWidth(g2, p, "INVENTORY");
        boolean showShop = WorldInteractionService.isNearShop(p);
        int shopW = showShop ? measureActionWidth(g2, p, "TOKO") : 0;
        int gap = showShop ? UiTheme.uiScale(p, 10) : 0;
        int totalW = inventoryW + shopW + gap;
        int startX = centerX - totalW / 2;

        drawActionButton(g2, p, startX, y, inventoryW, height, "I", "INVENTORY", UiTheme.WATER);
        if (showShop) {
            int shopX = startX + inventoryW + gap;
            drawActionButton(g2, p, shopX, y, shopW, height, "E", "TOKO", UiTheme.GOLD);
        }
    }

    private static int measureActionWidth(Graphics2D g2, GamePanel p, String label) {
        int keySize = UiTheme.uiScale(p, 32);
        int gap = UiTheme.uiScale(p, 10);
        int horizontalPadding = UiTheme.uiScale(p, 11);
        g2.setFont(UiTheme.font(Font.BOLD, UiTheme.uiScale(p, 12)));
        int labelWidth = UiText.stringWidth(g2, label);
        return horizontalPadding * 2 + keySize + gap + labelWidth;
    }

    private static void drawActionButton(Graphics2D g2, GamePanel p,
                                         int x, int y, int width, int height,
                                         String key, String label, Color accent) {
        UiTheme.drawPill(g2, x, y, width, height, accent);
        int keySize = UiTheme.uiScale(p, 32);
        int keyX = x + UiTheme.uiScale(p, 10);
        int keyY = y + (height - keySize) / 2;
        UiTheme.drawKeyCap(g2, key, keyX, keyY, keySize, keySize);

        int textX = keyX + keySize + UiTheme.uiScale(p, 10);
        int textAreaW = x + width - UiTheme.uiScale(p, 11) - textX;
        g2.setFont(UiTheme.font(Font.BOLD, UiTheme.uiScale(p, 12)));
        FontMetrics metrics = g2.getFontMetrics();
        String fitted = RenderSupport.fitText(g2, label, textAreaW);
        int baseline = y + (height - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.setColor(UiTheme.CREAM);
        UiText.drawString(g2, fitted, textX, baseline);
    }

    private static void drawNotification(Graphics2D g2, GamePanel p, int margin, int pillY) {
        if (p.saveNotifTimer <= 0 || p.saveNotifText.isEmpty()) return;
        float alpha = Math.min(1f, p.saveNotifTimer / 45f);
        int width = Math.min(UiTheme.uiScale(p, 500), p.SCREEN_WIDTH - margin * 2);
        int height = UiTheme.uiScale(p, 48);
        int x = p.SCREEN_WIDTH - margin - width;
        int y = pillY - UiTheme.uiScale(p, 62);
        Composite old = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        UiTheme.drawGlassPanel(g2, x, y, width, height, UiTheme.uiScale(p, 14));
        g2.setFont(UiTheme.font(Font.BOLD, UiTheme.uiScale(p, 13)));
        g2.setColor(new Color(210, 247, 220));
        FontMetrics metrics = g2.getFontMetrics();
        String fitted = RenderSupport.fitText(g2, p.saveNotifText, width - UiTheme.uiScale(p, 34));
        int baseline = y + (height - metrics.getHeight()) / 2 + metrics.getAscent();
        UiText.drawString(g2, fitted, x + UiTheme.uiScale(p, 17), baseline);
        g2.setComposite(old);
    }
}
