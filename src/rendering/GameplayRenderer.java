import java.awt.*;

/** World renderer for river/sea gameplay plus the fishing minigame overlay. */
final class GameplayRenderer {
    private GameplayRenderer() {}

    static void renderWorld(Graphics2D g2, int cx, int cy, GamePanel p) {
        if ("laut".equals(p.selectedMap)) drawSeaWorld(g2, p);
        else drawRiverWorld(g2, p);
        HudRenderer.render(g2, cx, cy, p);
    }

    private static void drawRiverWorld(Graphics2D g2, GamePanel p) {
        Image background = selectRiverBackground(p);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        if (background != null) {
            drawImageCover(g2, background, p.SCREEN_WIDTH, p.SCREEN_HEIGHT);
        } else {
            g2.setPaint(new GradientPaint(0, 0, new Color(105, 178, 238),
                    0, p.SCREEN_HEIGHT, new Color(40, 100, 170)));
            g2.fillRect(0, 0, p.SCREEN_WIDTH, p.SCREEN_HEIGHT);
        }

        drawScrollingClouds(g2, p, p.bgClouds, 0.34f, 125);
        int platformY = WorldGeometry.riverPlatformY(p, p.playerX);
        int waterY = WorldGeometry.riverWaterY(p);
        drawRiverShimmer(g2, p, waterY);

        p.platformTopY = platformY;
        WorldObjectRenderer.drawRiverShop(g2, p);
        int playerTopY = drawPlayer(g2, p, platformY);
        FishingRodRenderer.RodPose rodPose = FishingRodRenderer.drawEquippedRod(
                g2, p, p.playerX, playerTopY, WorldGeometry.characterHeight(p));
        drawFishingLine(g2, p, p.playerX, playerTopY,
                WorldGeometry.characterWidth(p), WorldGeometry.characterHeight(p),
                waterY, null, rodPose);
    }

    private static void drawSeaWorld(Graphics2D g2, GamePanel p) {
        Image background = selectSeaBackground(p);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        if (background != null) {
            drawImageCover(g2, background, p.SCREEN_WIDTH, p.SCREEN_HEIGHT);
        } else {
            int horizonY = (int) Math.round(p.SCREEN_HEIGHT * 0.52);
            g2.setPaint(new GradientPaint(0, 0, new Color(42, 108, 192),
                    0, horizonY, new Color(118, 182, 228)));
            g2.fillRect(0, 0, p.SCREEN_WIDTH, horizonY);
            g2.setPaint(new GradientPaint(0, horizonY, new Color(16, 72, 152),
                    0, p.SCREEN_HEIGHT, new Color(4, 26, 72)));
            g2.fillRect(0, horizonY, p.SCREEN_WIDTH, p.SCREEN_HEIGHT - horizonY);
        }

        // The four supplied sea backgrounds already include their own clouds and lighting.
        WorldGeometry.BoatLayout boat = WorldGeometry.seaBoat(p);
        p.platformTopY = boat.deckY;
        WorldObjectRenderer.drawSeaBoat(g2, p, boat);
        int playerTopY = drawPlayer(g2, p, boat.deckY);
        FishingRodRenderer.RodPose rodPose = FishingRodRenderer.drawEquippedRod(
                g2, p, p.playerX, playerTopY, WorldGeometry.characterHeight(p));
        WorldObjectRenderer.drawSeaBoatForeground(g2, p, boat);
        WorldObjectRenderer.drawSeaForegroundWaves(g2, p, boat);

        // Draw the line after the hull foreground so the hook/bobber cannot be hidden by the boat.
        drawFishingLine(g2, p, p.playerX, playerTopY,
                WorldGeometry.characterWidth(p), WorldGeometry.characterHeight(p),
                boat.waterY, boat, rodPose);
    }

    private static Image selectRiverBackground(GamePanel p) {
        long second = (System.currentTimeMillis() / 1000L) % 45L;
        if (second < 15) return p.bgRiverMorning;
        if (second < 30) return p.bgWater;
        return p.bgRiverEvening;
    }

    private static Image selectSeaBackground(GamePanel p) {
        long second = (System.currentTimeMillis() / 1000L) % 80L;
        if (second < 20) return p.bgLautSunrise;
        if (second < 40) return p.bgLautPagi;
        if (second < 60) return p.bgLautSore;
        return p.bgLautMalam;
    }

    private static void drawImageCover(Graphics2D g2, Image image, int targetWidth, int targetHeight) {
        int sourceWidth = image.getWidth(null);
        int sourceHeight = image.getHeight(null);
        if (sourceWidth <= 0 || sourceHeight <= 0) {
            g2.drawImage(image, 0, 0, targetWidth, targetHeight, null);
            return;
        }
        double scale = Math.max(targetWidth / (double) sourceWidth,
                targetHeight / (double) sourceHeight);
        int drawWidth = (int) Math.ceil(sourceWidth * scale);
        int drawHeight = (int) Math.ceil(sourceHeight * scale);
        int drawX = (targetWidth - drawWidth) / 2;
        int drawY = (targetHeight - drawHeight) / 2;
        g2.drawImage(image, drawX, drawY, drawWidth, drawHeight, null);
    }


    // The river bridge is kept entirely in the background layer.  No rail or
    // post is repainted over the actor, so character and equipped rod sprites
    // remain intact at every X position.

    private static void drawScrollingClouds(Graphics2D g2, GamePanel p, Image clouds,
                                            float alpha, int height) {
        if (clouds == null) return;
        Composite previous = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g2.drawImage(clouds, (int) p.cloudScroll, 5, p.SCREEN_WIDTH, height, null);
        g2.drawImage(clouds, (int) p.cloudScroll + p.SCREEN_WIDTH, 5,
                p.SCREEN_WIDTH, height, null);
        g2.setComposite(previous);
    }

    private static void drawRiverShimmer(Graphics2D g2, GamePanel p, int waterY) {
        Composite previous = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
        int span = Math.max(1, (int) (p.SCREEN_WIDTH * (p.BRIDGE_RIGHT_PCT - p.BRIDGE_LEFT_PCT)));
        for (int index = 0; index < 6; index++) {
            double x = Math.sin(p.wavePhase * 0.8 + index * 1.1) * 30
                    + p.SCREEN_WIDTH * p.BRIDGE_LEFT_PCT + index * (span / 6.0);
            g2.setColor(new Color(200, 235, 255, 50));
            g2.fillRoundRect((int) x,
                    (int) (waterY + 6 + Math.sin(p.wavePhase + index) * 4),
                    90, 7, 7, 7);
        }
        g2.setComposite(previous);
    }

    private static void drawSeaWeather(Graphics2D g2, GamePanel p) {
        long second = (System.currentTimeMillis() / 1000L) % 60L;
        if (p.uiRainEffect == null || (second >= 15 && second < 45)) return;
        double rainOffset = (p.wavePhase * 18) % p.SCREEN_HEIGHT;
        Composite previous = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.10f));
        g2.drawImage(p.uiRainEffect, 0, (int) rainOffset,
                p.SCREEN_WIDTH, p.SCREEN_HEIGHT, null);
        g2.drawImage(p.uiRainEffect, 0, (int) rainOffset - p.SCREEN_HEIGHT,
                p.SCREEN_WIDTH, p.SCREEN_HEIGHT, null);
        g2.setComposite(previous);
    }

    private static int drawPlayer(Graphics2D g2, GamePanel p, int platformY) {
        int characterH = WorldGeometry.characterHeight(p);
        int characterW = WorldGeometry.characterWidth(p);
        int playerScreenX = p.playerX;
        boolean moving = p.currentState == GamePanel.State.WALKING
                && (p.movingLeft ^ p.movingRight);

        Image frame = CharacterAnimationController.currentFrame(p, moving);
        int playerScreenY = CharacterAnimationController.groundedTopY(
                p, frame, platformY, characterH);

        drawCharacterContactShadow(g2, playerScreenX, platformY, characterW, characterH);
        if (frame != null) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g2.drawImage(frame, playerScreenX - characterW / 2, playerScreenY,
                    characterW, characterH, null);
        } else {
            drawPlayerFallback(g2, p, playerScreenX, playerScreenY, characterW, characterH);
        }
        return playerScreenY;
    }

    private static void drawCharacterContactShadow(Graphics2D g2, int centerX, int platformY,
                                                   int characterW, int characterH) {
        Composite oldComposite = g2.getComposite();
        int shadowW = Math.max(18, (int) Math.round(characterW * 0.50));
        int shadowH = Math.max(4, (int) Math.round(characterH * 0.035));
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.24f));
        g2.setColor(new Color(4, 8, 12));
        g2.fillOval(centerX - shadowW / 2, platformY - shadowH / 2, shadowW, shadowH);
        g2.setComposite(oldComposite);
    }

    private static void drawPlayerFallback(Graphics2D g2, GamePanel p,
                                           int x, int y, int width, int height) {
        if (p.imgPlayerFishing != null) {
            g2.drawImage(p.imgPlayerFishing, x - width / 2, y, width, height, null);
            return;
        }
        int head = Math.max(18, width / 3);
        g2.setColor(new Color(200, 148, 98));
        g2.fillOval(x - head / 2, y, head, head);
        g2.fillRect(x - width / 4, y + head, width / 2, (int) (height * 0.55));
    }

    private static void drawFishingLine(Graphics2D g2, GamePanel p,
                                        int playerX, int playerY, int characterW,
                                        int characterH, int waterSurfaceY,
                                        WorldGeometry.BoatLayout seaBoat,
                                        FishingRodRenderer.RodPose rodPose) {
        if (p.currentState == GamePanel.State.FISH_SHOP
                || p.currentState == GamePanel.State.INVENTORY) return;

        int rodSideOffset = (int) (characterW * 0.45);
        int rodTipX = rodPose != null
                ? rodPose.tipX
                : (p.facingRight ? playerX + rodSideOffset : playerX - rodSideOffset);
        int rodTipY = rodPose != null
                ? rodPose.tipY
                : playerY + (int) (characterH * 0.30);
        int hookX;
        if (seaBoat != null) {
            hookX = WorldGeometry.seaFishingHookX(p, seaBoat, p.facingRight);
        } else {
            int castDistance = (int) (p.SCREEN_WIDTH * 0.12);
            hookX = p.facingRight
                    ? Math.min(p.SCREEN_WIDTH - 40, playerX + castDistance)
                    : Math.max(40, playerX - castDistance);
        }

        Stroke previousStroke = g2.getStroke();
        if (p.currentState == GamePanel.State.WALKING) {
            int hangX = p.facingRight ? rodTipX + 12 : rodTipX - 12;
            int hangY = rodTipY + (int) (characterH * 0.18);
            g2.setColor(new Color(230, 235, 242, 150));
            g2.setStroke(new BasicStroke(1.25f));
            g2.drawLine(rodTipX, rodTipY, hangX, hangY);
            HookRenderSupport.drawHookInUse(g2, p, p.getEquippedHookId(), hangX, hangY, UiTheme.uiScale(p, 28));
            g2.setStroke(previousStroke);
            return;
        }

        if (p.currentState == GamePanel.State.CASTING) {
            float time = Math.max(0f, Math.min(1f, p.castTimer / 45f));
            int endX = rodTipX + (int) (time * (hookX - rodTipX));
            int endY = (int) (rodTipY + time * (waterSurfaceY - rodTipY)
                    - Math.sin(Math.PI * time) * characterH * 0.55);
            drawVisibleLine(g2, rodTipX, rodTipY, endX, endY);
            HookRenderSupport.drawHookInUse(g2, p, p.getEquippedHookId(), endX, endY, UiTheme.uiScale(p, 28));
            g2.setStroke(previousStroke);
            return;
        }

        if (p.currentState == GamePanel.State.WAITING
                || p.currentState == GamePanel.State.MINIGAME) {
            int bobberY = (int) (waterSurfaceY + UiTheme.uiScale(p, 4)
                    + Math.sin(p.bobberPhase) * (p.isBaitBitten ? 11 : 5));
            drawVisibleLine(g2, rodTipX, rodTipY, hookX, bobberY);
            drawBobber(g2, p, hookX, bobberY);
            HookRenderSupport.drawHookInUse(g2, p, p.getEquippedHookId(),
                    hookX, bobberY + UiTheme.uiScale(p, 10), UiTheme.uiScale(p, 28));
        }
        g2.setStroke(previousStroke);
    }

    private static void drawVisibleLine(Graphics2D g2, int x1, int y1, int x2, int y2) {
        g2.setStroke(new BasicStroke(3.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(2, 12, 20, 145));
        g2.drawLine(x1 + 1, y1 + 1, x2 + 1, y2 + 1);
        g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(246, 248, 242, 235));
        g2.drawLine(x1, y1, x2, y2);
    }

    private static void drawBobber(Graphics2D g2, GamePanel p, int hookX, int bobberY) {
        int rippleW = UiTheme.uiScale(p, 76);
        int rippleH = UiTheme.uiScale(p, 28);
        if (p.uiWaterRipple != null) {
            g2.drawImage(p.uiWaterRipple, hookX - rippleW / 2, bobberY - rippleH / 5,
                    rippleW, rippleH, null);
        } else {
            g2.setColor(new Color(206, 241, 255, 120));
            g2.drawOval(hookX - rippleW / 2, bobberY, rippleW, rippleH / 2);
        }

        int pulse = UiTheme.uiScale(p, p.isBaitBitten ? 18 : 12);
        g2.setColor(p.isBaitBitten ? new Color(255, 220, 76, 65) : new Color(90, 214, 255, 55));
        g2.fillOval(hookX - pulse, bobberY - pulse, pulse * 2, pulse * 2);

        int bobberW = UiTheme.uiScale(p, 18);
        int bobberH = UiTheme.uiScale(p, 28);
        g2.setColor(new Color(250, 250, 244));
        g2.fillRoundRect(hookX - bobberW / 2, bobberY - bobberH + 6,
                bobberW, bobberH, bobberW, bobberW);
        g2.setColor(p.isBaitBitten ? new Color(255, 202, 44) : new Color(240, 72, 44));
        g2.fillRoundRect(hookX - bobberW / 2, bobberY - bobberH + 6,
                bobberW, bobberH / 2, bobberW, bobberW);
        g2.setColor(new Color(20, 35, 48, 185));
        g2.drawRoundRect(hookX - bobberW / 2, bobberY - bobberH + 6,
                bobberW, bobberH, bobberW, bobberW);

        if (p.isBaitBitten) {
            g2.setFont(UiTheme.font(Font.BOLD, UiTheme.uiScale(p, 30)));
            g2.setColor(UiTheme.GOLD);
            UiTheme.drawCentered(g2, "!", hookX, bobberY - bobberH - UiTheme.uiScale(p, 7));
        }
    }

    static void renderMinigame(Graphics2D g2, int cx, int cy, GamePanel p) {
            // Overlay
            g2.setColor(new Color(0, 0, 0, 145));
            g2.fillRect(0, 0, p.SCREEN_WIDTH, p.SCREEN_HEIGHT);

            int border  = 22;
            int panelX  = cx + 255;
            int panelY  = cy - p.MINI_PANEL_H / 2 - border;
            int panelW  = p.MINI_PANEL_INNER_W + border * 2;
            int panelH  = p.MINI_PANEL_H + border * 2;

            // Panel shadow
            g2.setColor(new Color(0, 0, 0, 110));
            g2.fillRoundRect(panelX + 6, panelY + 6, panelW, panelH, 20, 20);

            // Panel body
            g2.setColor(new Color(7, 16, 42, 238));
            g2.fillRoundRect(panelX, panelY, panelW, panelH, 20, 20);
            g2.setColor(new Color(198, 162, 38));
            g2.setStroke(new BasicStroke(3f));
            g2.drawRoundRect(panelX, panelY, panelW, panelH, 20, 20);

            // Inner area
            int innerX = panelX + border;
            int innerY = panelY + border;
            g2.setColor(new Color(3, 10, 28));
            g2.fillRect(innerX, innerY, p.MINI_PANEL_INNER_W, p.MINI_PANEL_H);
            g2.setColor(new Color(38, 68, 118));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRect(innerX, innerY, p.MINI_PANEL_INNER_W, p.MINI_PANEL_H);

            // Fish zone (green)
            int fzScreenY = innerY + (int)p.fishZoneY;
            g2.setPaint(new GradientPaint(innerX, fzScreenY, new Color(48, 195, 68, 215),
                    innerX, fzScreenY + p.fishZoneH, new Color(22, 138, 42, 188)));
            g2.fillRect(innerX, fzScreenY, p.MINI_PANEL_INNER_W, p.fishZoneH);
            // Glow
            g2.setColor(new Color(120, 255, 120, 48));
            g2.fillRect(innerX, fzScreenY, p.MINI_PANEL_INNER_W, p.fishZoneH);

            // Cursor (yellow/orange)
            int curScreenY = innerY + (int)p.cursorY;
            g2.setPaint(new GradientPaint(innerX, curScreenY, new Color(255, 208, 52),
                    innerX, curScreenY + p.CURSOR_H, new Color(238, 128, 18)));
            g2.fillRoundRect(innerX, curScreenY, p.MINI_PANEL_INNER_W, p.CURSOR_H, 9, 9);
            g2.setColor(new Color(255, 238, 175, 205));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(innerX, curScreenY, p.MINI_PANEL_INNER_W, p.CURSOR_H, 9, 9);

            // Vertical catch-progress bar rendered directly with Java2D.
            int pbX = innerX + p.MINI_PANEL_INNER_W + 12;
            int pbY = innerY + (p.MINI_PANEL_H - 235) / 2;
            int pbW = 30;
            int pbH = 235;
            double safeProgress = Math.max(0.0, Math.min(1.0, p.catchProgress));
            int fillH = (int) Math.round((pbH - 8) * safeProgress);

            g2.setColor(new Color(0, 0, 0, 150));
            g2.fillRoundRect(pbX + 3, pbY + 4, pbW, pbH, 12, 12);
            g2.setPaint(new GradientPaint(pbX, pbY, new Color(42, 34, 48),
                    pbX, pbY + pbH, new Color(12, 18, 31)));
            g2.fillRoundRect(pbX, pbY, pbW, pbH, 12, 12);
            if (fillH > 0) {
                int fillY = pbY + pbH - 4 - fillH;
                g2.setPaint(new GradientPaint(pbX, fillY, new Color(255, 218, 74),
                        pbX, pbY + pbH, new Color(69, 205, 118)));
                g2.fillRoundRect(pbX + 4, fillY, pbW - 8, fillH, 8, 8);
            }
            g2.setColor(new Color(213, 176, 92));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(pbX, pbY, pbW, pbH, 12, 12);

            // Fish info above panel
            if (p.targetFish != null) {
                int infoX = panelX - 8;
                int infoY = panelY - 72;
                g2.setColor(new Color(0, 0, 0, 195));
                g2.fillRoundRect(infoX, infoY, panelW + 16, 62, 13, 13);
                g2.setFont(UiTheme.font(Font.BOLD, 18));
                g2.setColor(Color.WHITE);
                UiText.drawString(g2, p.targetFish.name, infoX + 12, infoY + 24);
                g2.setFont(UiTheme.font(Font.BOLD, 14));
                g2.setColor(RenderSupport.rarityColor(p.targetFish.rarity));
                UiText.drawString(g2, "★ " + p.targetFish.rarity, infoX + 12, infoY + 47);
            }

            // Controls hint
            g2.setFont(UiTheme.font(Font.PLAIN, 13));
            g2.setColor(new Color(178, 210, 255, 198));
            int hintY = panelY + panelH + 20;
            UiText.drawString(g2, "Tahan SPASI = naik", panelX + 2, hintY);
            UiText.drawString(g2, "Lepas = turun", panelX + 12, hintY + 18);

            // Fish preview (left of panel)
            if (p.targetFish != null) {
                Image fi = p.fishImages.get(p.targetFish.name);
                if (fi != null) {
                    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.85f));
                    g2.drawImage(fi, cx - 290, cy - 105, 210, 210, null);
                    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
                }
                g2.setFont(UiTheme.font(Font.BOLD, 25));
                RenderSupport.drawShadowText(g2, "⚓ MANCING!", cx - 278, cy - 118, Color.WHITE, new Color(0, 78, 198, 150));
            }
        }
}
