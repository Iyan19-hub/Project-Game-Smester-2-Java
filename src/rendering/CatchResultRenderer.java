import java.awt.*;

final class CatchResultRenderer {
    private CatchResultRenderer() {}

    static void render(Graphics2D g2, int cx, int cy, GamePanel p) {
            g2.setPaint(new GradientPaint(0, 0, new Color(3, 10, 32),
                    0, p.SCREEN_HEIGHT, new Color(7, 26, 66)));
            g2.fillRect(0, 0, p.SCREEN_WIDTH, p.SCREEN_HEIGHT);

            if (p.uiCatchSuccess != null) {
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.12f));
                g2.drawImage(p.uiCatchSuccess, 0, 0, p.SCREEN_WIDTH, p.SCREEN_HEIGHT, null);
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
            }

            if (p.targetFish == null) {
                g2.setFont(UiTheme.font(Font.BOLD, 24));
                g2.setColor(Color.WHITE);
                String message = "Data ikan tidak tersedia.";
                UiText.drawString(g2, message, cx - UiText.stringWidth(g2, message) / 2, cy);
                return;
            }

            Color borderColor = RenderSupport.rarityColor(p.targetFish.rarity);
            int outerMargin = Math.max(24, Math.min(48, p.SCREEN_WIDTH / 30));
            int cardW = Math.min(920, p.SCREEN_WIDTH - outerMargin * 2);
            int cardH = Math.min(430, p.SCREEN_HEIGHT - 76);
            int cardX = cx - cardW / 2;
            int cardY = cy - cardH / 2;
            int radius = 26;

            g2.setColor(new Color(0, 0, 0, 130));
            g2.fillRoundRect(cardX + 8, cardY + 10, cardW, cardH, radius, radius);
            g2.setPaint(new GradientPaint(cardX, cardY,
                    new Color(8, 22, 54, 245), cardX, cardY + cardH,
                    new Color(7, 15, 34, 248)));
            g2.fillRoundRect(cardX, cardY, cardW, cardH, radius, radius);
            g2.setColor(borderColor);
            g2.setStroke(new BasicStroke(3.2f));
            g2.drawRoundRect(cardX, cardY, cardW, cardH, radius, radius);
            g2.setStroke(new BasicStroke(1f));

            int titleSize = Math.max(19, Math.min(28, cardW / 32));
            g2.setFont(UiTheme.displayFont(Font.BOLD, titleSize));
            g2.setColor(new Color(255, 216, 55));
            String title = "IKAN BERHASIL DITANGKAP!";
            UiText.drawString(g2, title,
                    cx - UiText.stringWidth(g2, title) / 2,
                    cardY + 43);

            int pad = Math.max(18, Math.min(28, cardW / 34));
            int contentY = cardY + 62;
            int footerH = 46;
            int contentH = cardH - (contentY - cardY) - footerH;
            int gap = Math.max(16, Math.min(26, cardW / 38));
            int previewW = Math.min(330, Math.max(230, cardW * 37 / 100));
            int detailW = cardW - pad * 2 - previewW - gap;
            int previewX = cardX + pad;
            int detailX = previewX + previewW + gap;

            g2.setPaint(new GradientPaint(previewX, contentY,
                    new Color(22, 48, 82, 238), previewX, contentY + contentH,
                    new Color(10, 25, 55, 242)));
            g2.fillRoundRect(previewX, contentY, previewW, contentH, 20, 20);
            g2.setColor(new Color(borderColor.getRed(), borderColor.getGreen(),
                    borderColor.getBlue(), 175));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(previewX, contentY, previewW, contentH, 20, 20);
            g2.setStroke(new BasicStroke(1f));

            int haloSize = Math.min(previewW - 34, contentH - 34);
            int haloX = previewX + (previewW - haloSize) / 2;
            int haloY = contentY + (contentH - haloSize) / 2;
            g2.setColor(new Color(borderColor.getRed(), borderColor.getGreen(),
                    borderColor.getBlue(), 28));
            g2.fillOval(haloX, haloY, haloSize, haloSize);
            g2.setColor(new Color(borderColor.getRed(), borderColor.getGreen(),
                    borderColor.getBlue(), 120));
            g2.drawOval(haloX, haloY, haloSize, haloSize);

            Image fishImage = p.fishImages.get(p.targetFish.name);
            if (fishImage != null) {
                int imageW = fishImage.getWidth(null);
                int imageH = fishImage.getHeight(null);
                if (imageW > 0 && imageH > 0) {
                    int boxW = Math.max(1, haloSize - 28);
                    int boxH = Math.max(1, haloSize - 28);
                    double scale = Math.min(boxW / (double) imageW, boxH / (double) imageH);
                    int drawW = Math.max(1, (int) Math.round(imageW * scale));
                    int drawH = Math.max(1, (int) Math.round(imageH * scale));
                    int drawX = haloX + (haloSize - drawW) / 2;
                    int drawY = haloY + (haloSize - drawH) / 2;
                    g2.drawImage(fishImage, drawX, drawY, drawW, drawH, null);
                }
            }

            g2.setPaint(new GradientPaint(detailX, contentY,
                    new Color(48, 27, 31, 244), detailX, contentY + contentH,
                    new Color(18, 23, 38, 246)));
            g2.fillRoundRect(detailX, contentY, detailW, contentH, 20, 20);
            g2.setColor(new Color(borderColor.getRed(), borderColor.getGreen(),
                    borderColor.getBlue(), 210));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(detailX, contentY, detailW, contentH, 20, 20);
            g2.setStroke(new BasicStroke(1f));

            int detailPad = Math.max(18, Math.min(26, detailW / 18));
            g2.setColor(borderColor);
            g2.fillRoundRect(detailX + detailPad, contentY + 18,
                    5, contentH - 36, 5, 5);

            int textX = detailX + detailPad + 20;
            int textW = detailW - detailPad * 2 - 20;
            g2.setFont(UiTheme.font(Font.BOLD, Math.max(20, Math.min(28, detailW / 18))));
            g2.setColor(Color.WHITE);
            String fishName = fitTextToWidth(g2, p.targetFish.name, textW);
            UiText.drawString(g2, fishName, textX, contentY + 43);

            String rarityText = p.targetFish.rarity.toUpperCase();
            g2.setFont(UiTheme.font(Font.BOLD, 13));
            int badgeW = Math.max(86, UiText.stringWidth(g2, rarityText) + 28);
            int badgeX = detailX + detailW - badgeW - detailPad;
            int badgeY = contentY + 58;
            g2.setColor(new Color(borderColor.getRed(), borderColor.getGreen(),
                    borderColor.getBlue(), 48));
            g2.fillRoundRect(badgeX, badgeY, badgeW, 30, 30, 30);
            g2.setColor(borderColor);
            g2.drawRoundRect(badgeX, badgeY, badgeW, 30, 30, 30);
            UiText.drawString(g2, rarityText,
                    badgeX + (badgeW - UiText.stringWidth(g2, rarityText)) / 2,
                    badgeY + 20);

            int dividerY = contentY + Math.max(102, contentH / 2);
            g2.setColor(new Color(255, 255, 255, 35));
            g2.fillRect(textX, dividerY, Math.max(1, detailW - detailPad * 2 - 20), 1);

            int colGap = 22;
            int statW = Math.max(80, (textW - colGap) / 2);
            int valueY = Math.min(contentY + contentH - 28, dividerY + 58);
            g2.setFont(UiTheme.font(Font.BOLD, 14));
            g2.setColor(new Color(190, 220, 248));
            UiText.drawString(g2, "BERAT", textX, dividerY + 28);
            UiText.drawString(g2, "NILAI", textX + statW + colGap, dividerY + 28);

            g2.setFont(UiTheme.font(Font.BOLD, Math.max(19, Math.min(25, detailW / 20))));
            g2.setColor(new Color(255, 244, 213));
            UiText.drawString(g2, p.targetFish.weight + " Kg", textX, valueY);
            String priceText = "Rp " + String.format("%,d", p.targetFish.price);
            UiText.drawString(g2, fitTextToWidth(g2, priceText, statW),
                    textX + statW + colGap, valueY);

            String continueText = "Ikan masuk ke INVENTORY • Tekan ENTER untuk lanjut";
            g2.setFont(UiTheme.font(Font.ITALIC,
                    Math.max(13, Math.min(16, cardW / 55))));
            g2.setColor(new Color(155, 210, 255, 230));
            UiText.drawString(g2, continueText,
                    cx - UiText.stringWidth(g2, continueText) / 2,
                    cardY + cardH - 18);
        }

    private static String fitTextToWidth(Graphics2D g2, String text, int maxWidth) {
            if (text == null || text.isEmpty() || maxWidth <= 0) return "";
            FontMetrics metrics = g2.getFontMetrics();
            if (UiText.stringWidth(g2, text) <= maxWidth) return text;
            String ellipsis = "…";
            int low = 0;
            int high = text.length();
            while (low < high) {
                int mid = (low + high + 1) / 2;
                String candidate = text.substring(0, mid).trim() + ellipsis;
                if (UiText.stringWidth(g2, candidate) <= maxWidth) low = mid;
                else high = mid - 1;
            }
            return text.substring(0, Math.max(0, low)).trim() + ellipsis;
        }
}
