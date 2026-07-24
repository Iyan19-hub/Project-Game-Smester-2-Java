import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.GeneralPath;
import java.awt.image.BufferedImage;

/** Renders static world interactables: river shop and idle sea shop boat. */
final class WorldObjectRenderer {
    private WorldObjectRenderer() {}

    static void drawRiverShop(Graphics2D g2, GamePanel panel) {
        WorldGeometry.ShopLayout shop = WorldGeometry.riverShop(panel);
        if (panel.riverShopImage != null) {
            Object oldInterpolation = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(panel.riverShopImage, shop.x, shop.y, shop.width, shop.height, null);
            restoreInterpolation(g2, oldInterpolation);
        }
        if (WorldInteractionService.isNearShop(panel)) {
            int centerX = Math.max(shop.interactionX + UiTheme.uiScale(panel, 46), panel.playerX);
            drawInteractionPrompt(g2, panel, centerX, shop.promptY, "E", "BUKA TOKO");
        }
    }

    static void drawSeaBoat(Graphics2D g2, GamePanel panel, WorldGeometry.BoatLayout boat) {
        if (panel.seaShopBoatImage == null) return;
        drawBoatLayer(g2, panel.seaShopBoatImage, boat,
                0, 0, imageWidth(panel.seaShopBoatImage), imageHeight(panel.seaShopBoatImage),
                boat.x, boat.y, boat.x + boat.width, boat.y + boat.height);
    }

    /**
     * Redraws only the lower hull after the character. This gives correct depth:
     * feet/lower legs are hidden by the boat side instead of floating over it.
     */
    static void drawSeaBoatForeground(Graphics2D g2, GamePanel panel, WorldGeometry.BoatLayout boat) {
        if (panel.seaShopBoatImage == null) return;
        int sourceW = imageWidth(panel.seaShopBoatImage);
        int sourceH = imageHeight(panel.seaShopBoatImage);
        if (sourceW <= 0 || sourceH <= 0) return;

        int sourceY = (int) Math.round(sourceH * 0.675);
        int destinationY = boat.foregroundY;
        drawBoatLayer(g2, panel.seaShopBoatImage, boat,
                0, sourceY, sourceW, sourceH,
                boat.x, destinationY, boat.x + boat.width, boat.y + boat.height);
    }

    static void drawSeaForegroundWaves(Graphics2D g2, GamePanel panel, WorldGeometry.BoatLayout boat) {
        int waveY = boat.waterY + (int) Math.round(Math.sin(panel.wavePhase * 0.72) * 4);
        int startX = boat.x + (int) Math.round(boat.width * 0.08);
        int endX = boat.x + (int) Math.round(boat.width * 0.91);

        GeneralPath wave = new GeneralPath();
        wave.moveTo(startX, waveY);
        int segments = 18;
        for (int index = 1; index <= segments; index++) {
            double ratio = index / (double) segments;
            int x = startX + (int) Math.round((endX - startX) * ratio);
            int y = waveY + (int) Math.round(Math.sin(panel.wavePhase * 2.2 + index * 0.85) * 5);
            wave.lineTo(x, y);
        }
        Stroke oldStroke = g2.getStroke();
        g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(235, 250, 255, 105));
        g2.draw(wave);
        g2.setColor(new Color(255, 255, 255, 38));
        g2.fillOval(startX + boat.width / 8, waveY - 8,
                Math.max(100, endX - startX - boat.width / 4), 18);
        g2.setStroke(oldStroke);

        if (WorldInteractionService.isNearShop(panel)) {
            drawInteractionPrompt(g2, panel, boat.shopPromptX,
                    boat.shopPromptY, "E", "BUKA TOKO");
        }
    }

    private static void drawBoatLayer(Graphics2D g2, Image image, WorldGeometry.BoatLayout boat,
                                      int sx1, int sy1, int sx2, int sy2,
                                      int dx1, int dy1, int dx2, int dy2) {
        Object oldInterpolation = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        AffineTransform oldTransform = g2.getTransform();
        try {
            double pivotX = boat.x + boat.width / 2.0;
            double pivotY = boat.y + boat.height * 0.76;
            g2.rotate(boat.tiltRadians, pivotX, pivotY);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(image, dx1, dy1, dx2, dy2, sx1, sy1, sx2, sy2, null);
        } finally {
            g2.setTransform(oldTransform);
            restoreInterpolation(g2, oldInterpolation);
        }
    }

    private static int imageWidth(Image image) {
        if (image instanceof BufferedImage buffered) return buffered.getWidth();
        return image.getWidth(null);
    }

    private static int imageHeight(Image image) {
        if (image instanceof BufferedImage buffered) return buffered.getHeight();
        return image.getHeight(null);
    }

    private static void restoreInterpolation(Graphics2D g2, Object oldInterpolation) {
        if (oldInterpolation != null) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldInterpolation);
        }
    }

    private static void drawInteractionPrompt(Graphics2D g2, GamePanel panel,
                                              int centerX, int y, String key, String text) {
        int scalePadding = UiTheme.uiScale(panel, 12);
        int height = UiTheme.uiScale(panel, 52);
        int keySize = UiTheme.uiScale(panel, 36);
        int gap = UiTheme.uiScale(panel, 12);
        int fontSize = UiTheme.uiScale(panel, 14);

        g2.setFont(UiTheme.strongFont(fontSize));
        FontMetrics metrics = g2.getFontMetrics();
        int textWidth = UiText.stringWidth(g2, text);
        int width = scalePadding * 2 + keySize + gap + textWidth;
        width = Math.max(UiTheme.uiScale(panel, 176), width);
        width = Math.min(width, panel.SCREEN_WIDTH - UiTheme.uiScale(panel, 30));

        int x = Math.max(UiTheme.uiScale(panel, 15),
                Math.min(panel.SCREEN_WIDTH - width - UiTheme.uiScale(panel, 15), centerX - width / 2));
        int topLimit = UiTheme.uiScale(panel, 92);
        int bottomLimit = panel.SCREEN_HEIGHT - UiTheme.uiScale(panel, 120) - height;
        int promptY = Math.max(topLimit, Math.min(bottomLimit, y));

        UiTheme.drawGlassPanel(g2, x, promptY, width, height, UiTheme.uiScale(panel, 15));
        int keyY = promptY + (height - keySize) / 2;
        UiTheme.drawKeyCap(g2, key, x + scalePadding, keyY, keySize, keySize);

        // drawKeyCap uses its own key font; restore the label font before measuring/drawing.
        g2.setFont(UiTheme.strongFont(fontSize));
        metrics = g2.getFontMetrics();
        int textAreaX = x + scalePadding + keySize + gap;
        int textAreaW = width - (textAreaX - x) - scalePadding;
        String fitted = RenderSupport.fitText(g2, text, textAreaW);
        int baseline = promptY + (height - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.setColor(UiTheme.CREAM);
        UiText.drawString(g2, fitted, textAreaX, baseline);

        int pointerHalf = UiTheme.uiScale(panel, 8);
        int pointerTop = promptY + height - 1;
        Polygon pointer = new Polygon(
                new int[]{centerX - pointerHalf, centerX + pointerHalf, centerX},
                new int[]{pointerTop, pointerTop, pointerTop + UiTheme.uiScale(panel, 10)}, 3);
        int minPointerX = x + UiTheme.uiScale(panel, 18);
        int maxPointerX = x + width - UiTheme.uiScale(panel, 18);
        if (centerX >= minPointerX && centerX <= maxPointerX) {
            g2.setColor(new Color(8, 20, 34, 220));
            g2.fillPolygon(pointer);
            g2.setColor(new Color(164, 226, 255, 95));
            g2.drawLine(centerX - pointerHalf, pointerTop, centerX, pointerTop + UiTheme.uiScale(panel, 10));
            g2.drawLine(centerX, pointerTop + UiTheme.uiScale(panel, 10), centerX + pointerHalf, pointerTop);
        }
    }
}
