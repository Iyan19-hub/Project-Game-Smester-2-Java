import java.awt.*;
import java.util.Random;

final class MapScreenRenderer {
    private MapScreenRenderer() {}

    static void render(Graphics2D g2, int cx, int cy, GamePanel p) {
            g2.setPaint(new GradientPaint(0, 0, new Color(7, 17, 45),
                    0, p.SCREEN_HEIGHT, new Color(4, 31, 70)));
            g2.fillRect(0, 0, p.SCREEN_WIDTH, p.SCREEN_HEIGHT);

            Random starRand = new Random(42);
            g2.setColor(new Color(255, 255, 255, 55));
            for (int i = 0; i < 70; i++) {
                int sx = starRand.nextInt(Math.max(1, p.SCREEN_WIDTH));
                int sy = starRand.nextInt(Math.max(1, p.SCREEN_HEIGHT * 2 / 3));
                int sr = starRand.nextInt(2) + 1;
                g2.fillOval(sx, sy, sr, sr);
            }
            UiTheme.drawVignette(g2, p.SCREEN_WIDTH, p.SCREEN_HEIGHT);

            int margin = RenderSupport.clamp(p.SCREEN_WIDTH / 28, 28, 56);
            int titleSize = RenderSupport.clamp(p.SCREEN_WIDTH / 34, 28, 44);
            g2.setFont(UiTheme.displayFont(Font.BOLD, titleSize));
            String mapTitle = "PETA NAVIGASI RUTE LAUT";
            int titleY = RenderSupport.clamp(p.SCREEN_HEIGHT / 11, 58, 92);
            int mapTitleX = cx - UiText.stringWidth(g2, mapTitle) / 2;
            RenderSupport.drawShadowText(g2, mapTitle, mapTitleX, titleY,
                    Color.WHITE, new Color(0, 80, 185, 180));

            int pairWidth = Math.min(1120, p.SCREEN_WIDTH - margin * 2);
            int cardGap = RenderSupport.clamp(p.SCREEN_WIDTH / 32, 30, 54);
            int cardW = (pairWidth - cardGap) / 2;
            int cardH = RenderSupport.clamp(p.SCREEN_HEIGHT * 29 / 100, 155, 250);
            int previewY = titleY + RenderSupport.clamp(p.SCREEN_HEIGHT / 20, 34, 54);
            int leftX = cx - pairWidth / 2;
            int rightX = leftX + cardW + cardGap;

            int routeY = previewY + cardH / 2;
            g2.setColor(new Color(190, 215, 245, 120));
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND, 0, new float[]{10f, 9f}, 0));
            g2.drawLine(leftX + cardW + 8, routeY, rightX - 8, routeY);
            g2.setStroke(new BasicStroke(1f));

            LocationGraph.LocationNode danau = p.locationGraph.findNode("danau");
            LocationGraph.LocationNode laut = p.locationGraph.findNode("laut");
            Image danauPreview = p.bgRiverMorning != null ? p.bgRiverMorning : p.bgWater;
            Image lautPreview = p.bgLautPagi != null ? p.bgLautPagi
                    : (p.bgLautSore != null ? p.bgLautSore : p.bgRiverEvening);

            if (danau != null) {
                drawLocationPreviewCard(g2, p, danau, danauPreview,
                        leftX, previewY, cardW, cardH,
                        danau.id.equals(p.currentGraphNode),
                        danau.id.equals(p.graphTargetNode));
            }
            if (laut != null) {
                drawLocationPreviewCard(g2, p, laut, lautPreview,
                        rightX, previewY, cardW, cardH,
                        laut.id.equals(p.currentGraphNode),
                        laut.id.equals(p.graphTargetNode));
            }

            LocationGraph.LocationNode targetNode = p.locationGraph.findNode(p.graphTargetNode);
            if (targetNode != null) {
                int footerReserve = 48;
                int infoY = previewY + cardH + RenderSupport.clamp(p.SCREEN_HEIGHT / 35, 18, 28);
                int infoW = Math.min(1040, p.SCREEN_WIDTH - margin * 2);
                int maxInfoH = p.SCREEN_HEIGHT - infoY - footerReserve - 12;
                int infoH = RenderSupport.clamp(maxInfoH, 122, 160);
                int infoX = cx - infoW / 2;

                g2.setColor(new Color(0, 0, 0, 115));
                g2.fillRoundRect(infoX + 6, infoY + 8, infoW, infoH, 18, 18);
                g2.setPaint(new GradientPaint(infoX, infoY,
                        new Color(4, 12, 27, 242), infoX, infoY + infoH,
                        new Color(6, 22, 43, 244)));
                g2.fillRoundRect(infoX, infoY, infoW, infoH, 18, 18);
                g2.setColor(new Color(210, 168, 48));
                g2.setStroke(new BasicStroke(2.5f));
                g2.drawRoundRect(infoX, infoY, infoW, infoH, 18, 18);
                g2.setStroke(new BasicStroke(1f));

                int pad = 24;
                int textW = infoW - pad * 2;
                g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(infoH / 7, 19, 24)));
                g2.setColor(Color.WHITE);
                UiText.drawString(g2, RenderSupport.fitText(g2, targetNode.name, textW),
                        infoX + pad, infoY + 34);

                g2.setFont(UiTheme.font(Font.PLAIN, RenderSupport.clamp(infoH / 10, 13, 16)));
                g2.setColor(new Color(195, 218, 245));
                RenderSupport.drawWrappedStringLimited(g2, "Keterangan: " + targetNode.description,
                        infoX + pad, infoY + 61, textW, 2);

                String requirementText;
                Color requirementColor;
                if ("gear_root".equals(targetNode.requiredRodClass)) {
                    requirementText = "Peralatan: Bebas (Keahlian Awal)";
                    requirementColor = new Color(80, 225, 105);
                } else {
                    UpgradeTree.UpgradeNode requirement = p.upgradeTree.findNode(targetNode.requiredRodClass);
                    boolean owned = requirement != null && requirement.purchased;
                    String requirementName = requirement == null
                            ? targetNode.requiredRodClass : requirement.name;
                    requirementText = "Joran diperlukan: " + requirementName
                            + (owned ? " (Dimiliki)" : " (Belum dimiliki)");
                    requirementColor = owned ? new Color(80, 225, 105) : new Color(255, 105, 105);
                }

                int requirementY = infoY + infoH - 50;
                g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(infoH / 11, 12, 15)));
                g2.setColor(requirementColor);
                UiText.drawString(g2, RenderSupport.fitText(g2, requirementText, textW),
                        infoX + pad, requirementY);

                String actionText;
                Color actionColor;
                if (p.graphTargetNode.equals(p.currentGraphNode)) {
                    actionText = "Posisi Anda berada di sini. Tekan [ENTER] untuk mulai memancing.";
                    actionColor = new Color(255, 226, 74);
                } else if (p.locationGraph.hasRoute(p.currentGraphNode, p.graphTargetNode)) {
                    actionText = "Rute langsung tersedia. Tekan [ENTER] untuk berlayar.";
                    actionColor = new Color(85, 220, 240);
                } else {
                    actionText = "Tidak ada jalur langsung. Pilih node transit terdekat.";
                    actionColor = new Color(255, 155, 60);
                }
                g2.setColor(actionColor);
                UiText.drawString(g2, RenderSupport.fitText(g2, actionText, textW),
                        infoX + pad, infoY + infoH - 20);
            }

            String controls = "[A] / [D] Pilih lokasi     [ENTER] Berlayar / Mulai     [ESC] Menu Utama";
            g2.setFont(UiTheme.font(Font.PLAIN, RenderSupport.clamp(p.SCREEN_WIDTH / 95, 12, 16)));
            g2.setColor(new Color(175, 205, 235, 220));
            UiText.drawString(g2, RenderSupport.fitText(g2, controls, p.SCREEN_WIDTH - margin * 2),
                    margin, p.SCREEN_HEIGHT - 18);
        }

    private static void drawLocationPreviewCard(Graphics2D g2, GamePanel p,
                                                    LocationGraph.LocationNode node,
                                                    Image previewImage,
                                                    int x, int y, int width, int height,
                                                    boolean current, boolean selected) {
            int radius = 22;
            g2.setColor(new Color(0, 0, 0, 125));
            g2.fillRoundRect(x + 7, y + 8, width, height, radius, radius);

            Shape oldClip = g2.getClip();
            Shape cardClip = new java.awt.geom.RoundRectangle2D.Float(
                    x, y, width, height, radius, radius);
            g2.setClip(cardClip);
            if (previewImage != null) {
                RenderSupport.drawImageCover(g2, previewImage, x, y, width, height);
            } else {
                g2.setPaint(new GradientPaint(x, y, new Color(35, 70, 110),
                        x, y + height, new Color(10, 26, 55)));
                g2.fillRect(x, y, width, height);
            }
            g2.setPaint(new GradientPaint(x, y,
                    new Color(3, 8, 20, 25), x, y + height,
                    new Color(2, 8, 18, 230)));
            g2.fillRect(x, y, width, height);
            g2.setClip(oldClip);

            Color border = selected ? new Color(255, 215, 55)
                    : current ? new Color(70, 225, 115)
                    : new Color(105, 155, 220);
            g2.setColor(border);
            g2.setStroke(new BasicStroke(selected ? 4f : 2.5f));
            g2.drawRoundRect(x, y, width, height, radius, radius);
            g2.setStroke(new BasicStroke(1f));

            int badgeSize = RenderSupport.clamp(height / 4, 38, 58);
            int badgeX = x + 16;
            int badgeY = y + 15;
            g2.setColor(new Color(3, 13, 28, 205));
            g2.fillOval(badgeX, badgeY, badgeSize, badgeSize);
            g2.setColor(border);
            g2.setStroke(new BasicStroke(2f));
            g2.drawOval(badgeX, badgeY, badgeSize, badgeSize);
            g2.setStroke(new BasicStroke(1f));
            String icon = "laut".equals(node.id) ? "≈" : "♣";
            g2.setFont(UiTheme.font(Font.BOLD, badgeSize / 2));
            g2.setColor(border);
            int iconX = badgeX + (badgeSize - UiText.stringWidth(g2, icon)) / 2;
            UiText.drawString(g2, icon, iconX, badgeY + badgeSize * 2 / 3);

            String status = current ? "POSISI ANDA" : selected ? "DIPILIH" : "LOKASI";
            g2.setFont(UiTheme.font(Font.BOLD, RenderSupport.clamp(height / 17, 10, 13)));
            int statusW = UiText.stringWidth(g2, status) + 24;
            int statusX = x + width - statusW - 14;
            int statusY = y + 16;
            g2.setColor(new Color(0, 0, 0, 170));
            g2.fillRoundRect(statusX, statusY, statusW, 28, 28, 28);
            g2.setColor(border);
            g2.drawRoundRect(statusX, statusY, statusW, 28, 28, 28);
            UiText.drawString(g2, status, statusX + 12, statusY + 19);

            int textX = x + 18;
            int textY = y + height - 45;
            g2.setFont(UiTheme.displayFont(Font.BOLD, RenderSupport.clamp(height / 10, 17, 23)));
            g2.setColor(Color.WHITE);
            UiText.drawString(g2, RenderSupport.fitText(g2, node.name, width - 36), textX, textY);

            g2.setFont(UiTheme.font(Font.PLAIN, RenderSupport.clamp(height / 15, 11, 14)));
            g2.setColor(new Color(202, 222, 242));
            String subtitle = "laut".equals(node.id)
                    ? "Preview perairan laut lepas" : "Preview perairan sungai dan danau";
            UiText.drawString(g2, RenderSupport.fitText(g2, subtitle, width - 36), textX, textY + 24);
        }
}
