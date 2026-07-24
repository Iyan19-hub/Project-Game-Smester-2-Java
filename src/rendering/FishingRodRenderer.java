import java.awt.*;

/**
 * Renders the currently equipped rod and exposes its world-space tip so the
 * fishing line always starts from the visible rod instead of the character.
 */
final class FishingRodRenderer {
    private FishingRodRenderer() {}

    static final class RodPose {
        final int tipX;
        final int tipY;
        final int handleX;
        final int handleY;
        final int level;

        RodPose(int tipX, int tipY, int handleX, int handleY, int level) {
            this.tipX = tipX;
            this.tipY = tipY;
            this.handleX = handleX;
            this.handleY = handleY;
            this.level = level;
        }
    }

    static RodPose drawEquippedRod(Graphics2D g2, GamePanel panel,
                                   int playerX, int playerTop, int characterHeight) {
        int characterWidth = WorldGeometry.characterWidth(panel);

        int level = clampRodLevel(panel.getCurrentRodLevel(), panel);
        Image rodImage = level >= 0 && level < panel.pancinganImages.length
                ? panel.pancinganImages[level] : null;
        if (rodImage == null) {
            level = clampRodLevel(1, panel);
            rodImage = level >= 0 && level < panel.pancinganImages.length
                    ? panel.pancinganImages[level] : null;
        }

        int handDirection = panel.facingRight ? 1 : -1;
        int handleX = playerX + handDirection * Math.max(8, (int) Math.round(characterWidth * 0.24));
        int handleY = playerTop + (int) Math.round(characterHeight * 0.61);

        int rodSize = Math.max(UiTheme.uiScale(panel, 68),
                (int) Math.round(characterHeight * 0.82));
        int drawY = handleY - (int) Math.round(rodSize * 0.86);
        int drawX;
        int tipX;
        int tipY = drawY + (int) Math.round(rodSize * 0.10);

        Object oldInterpolation = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        try {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

            if (panel.facingRight) {
                drawX = handleX - (int) Math.round(rodSize * 0.12);
                tipX = drawX + (int) Math.round(rodSize * 0.87);
                if (rodImage != null) {
                    g2.drawImage(rodImage, drawX, drawY, rodSize, rodSize, null);
                } else {
                    drawFallbackRod(g2, handleX, handleY, tipX, tipY);
                }
            } else {
                drawX = handleX - (int) Math.round(rodSize * 0.88);
                tipX = drawX + (int) Math.round(rodSize * 0.13);
                if (rodImage != null) {
                    g2.drawImage(rodImage,
                            drawX + rodSize, drawY,
                            drawX, drawY + rodSize,
                            0, 0, rodImage.getWidth(null), rodImage.getHeight(null), null);
                } else {
                    drawFallbackRod(g2, handleX, handleY, tipX, tipY);
                }
            }
        } finally {
            if (oldInterpolation != null) {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldInterpolation);
            }
        }

        return new RodPose(tipX, tipY, handleX, handleY, level);
    }

    static Image currentRodImage(GamePanel panel) {
        int level = clampRodLevel(panel.getCurrentRodLevel(), panel);
        return level >= 0 && level < panel.pancinganImages.length
                ? panel.pancinganImages[level] : null;
    }

    private static int clampRodLevel(int requested, GamePanel panel) {
        int level = Math.max(1, Math.min(16, requested));
        if (level == 6) level = 5;
        if (level >= panel.pancinganImages.length) return 1;
        return level;
    }

    private static void drawFallbackRod(Graphics2D g2,
                                        int handleX, int handleY,
                                        int tipX, int tipY) {
        Stroke oldStroke = g2.getStroke();
        g2.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(55, 35, 22));
        g2.drawLine(handleX, handleY, tipX, tipY);
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(120, 205, 225));
        g2.drawLine(handleX, handleY, tipX, tipY);
        g2.setStroke(oldStroke);
    }
}
