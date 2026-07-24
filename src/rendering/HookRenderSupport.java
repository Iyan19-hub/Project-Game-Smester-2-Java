import java.awt.*;
import java.awt.geom.Arc2D;

/** Shared renderer for custom hook assets in shop, inventory, and gameplay. */
final class HookRenderSupport {
    private HookRenderSupport() {
    }

    static void drawHookPreview(Graphics2D g2, GamePanel panel, String hookId, int x, int y, int width, int height) {
        Image image = panel.getHookImage(hookId);
        if (image != null) {
            int pad = Math.max(4, Math.min(width, height) / 14);
            drawSoftShadow(g2, image, x + pad + 2, y + pad + 3, width - pad * 2, height - pad * 2);
            RenderSupport.drawImageContain(g2, image, x + pad, y + pad, width - pad * 2, height - pad * 2);
            return;
        }
        drawFallbackHook(g2, hookId, x, y, width, height);
    }

    static void drawHookInUse(Graphics2D g2, GamePanel panel, String hookId, int centerX, int anchorY, int size) {
        int drawSize = Math.max(18, size);
        Image image = panel.getHookImage(hookId);
        if (image != null) {
            int drawX = centerX - drawSize / 2;
            int drawY = anchorY - drawSize / 3;
            drawSoftShadow(g2, image, drawX + 2, drawY + 3, drawSize, drawSize);
            g2.drawImage(image, drawX, drawY, drawSize, drawSize, null);
            return;
        }
        drawFallbackHook(g2, hookId, centerX - drawSize / 2, anchorY - drawSize / 3, drawSize, drawSize);
    }

    private static void drawSoftShadow(Graphics2D g2, Image image, int x, int y, int width, int height) {
        Composite oldComposite = g2.getComposite();
        g2.setComposite(AlphaComposite.SrcOver.derive(0.18f));
        g2.drawImage(image, x, y, width, height, null);
        g2.setComposite(oldComposite);
    }

    private static void drawFallbackHook(Graphics2D g2, String id, int x, int y, int width, int height) {
        int centerX = x + width / 2;
        int centerY = y + height / 2;
        int size = Math.min(width, height) * 2 / 3;
        Color metal = "poison_hook".equals(id)
                ? new Color(134, 233, 123)
                : ("barbed_hook".equals(id) ? new Color(222, 225, 232) : new Color(150, 186, 211));
        Stroke oldStroke = g2.getStroke();
        g2.setStroke(new BasicStroke(Math.max(4f, size / 16f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(0, 0, 0, 85));
        g2.drawLine(centerX + 3, centerY - size / 2 + 3, centerX + 3, centerY + size / 8 + 3);
        g2.draw(new Arc2D.Double(centerX - size / 4 + 3, centerY - size / 12 + 3,
                size / 2.0, size / 2.0, 90, -245, Arc2D.OPEN));
        g2.setColor(metal);
        g2.drawLine(centerX, centerY - size / 2, centerX, centerY + size / 8);
        g2.draw(new Arc2D.Double(centerX - size / 4, centerY - size / 12,
                size / 2.0, size / 2.0, 90, -245, Arc2D.OPEN));
        if ("barbed_hook".equals(id) || "poison_hook".equals(id)) {
            g2.drawLine(centerX + size / 6, centerY + size / 4,
                    centerX + size / 3, centerY + size / 12);
        }
        g2.setStroke(oldStroke);
    }
}
