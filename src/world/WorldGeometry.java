/** Shared world-space geometry so rendering, collision, and interaction use identical bounds. */
final class WorldGeometry {
    private WorldGeometry() {}

    static final class BoatLayout {
        final int x;
        final int y;
        final int width;
        final int height;
        final int deckY;
        final int walkLeft;
        final int walkRight;
        final int shopLeft;
        final int shopRight;
        final int shopPromptX;
        final int shopPromptY;
        final int foregroundY;
        final int waterY;
        final double tiltRadians;

        BoatLayout(int x, int y, int width, int height, int deckY,
                   int walkLeft, int walkRight,
                   int shopLeft, int shopRight, int shopPromptX, int shopPromptY,
                   int foregroundY, int waterY, double tiltRadians) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.deckY = deckY;
            this.walkLeft = walkLeft;
            this.walkRight = walkRight;
            this.shopLeft = shopLeft;
            this.shopRight = shopRight;
            this.shopPromptX = shopPromptX;
            this.shopPromptY = shopPromptY;
            this.foregroundY = foregroundY;
            this.waterY = waterY;
            this.tiltRadians = tiltRadians;
        }
    }

    static final class ShopLayout {
        final int x;
        final int y;
        final int width;
        final int height;
        final int interactionX;
        final int promptY;

        ShopLayout(int x, int y, int width, int height, int interactionX, int promptY) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.interactionX = interactionX;
            this.promptY = promptY;
        }
    }

    /** Character size follows map perspective: the sea boat is visually farther away. */
    static int characterHeight(GamePanel panel) {
        double ratio = "laut".equals(panel.selectedMap) ? 0.108 : 0.158;
        int minimum = "laut".equals(panel.selectedMap) ? 70 : 90;
        return Math.max(minimum, (int) Math.round(panel.SCREEN_HEIGHT * ratio));
    }

    static int characterWidth(GamePanel panel) {
        return Math.max(46, (int) Math.round(characterHeight(panel) * 0.70));
    }

    /**
     * Foot line measured from the upper bridge boards. The foreground railing is
     * redrawn after the actor, so the actor appears inside the bridge rather than
     * pasted in front of its handrails.
     */
    static int riverPlatformY(GamePanel panel, int playerX) {
        double normalizedX = playerX / (double) Math.max(1, panel.SCREEN_WIDTH);
        // Bridge profile retuned for the balanced river backgrounds so the
        // player's shoe line stays on the upper planks instead of dipping into
        // the wood. The path below follows the visible top surface of the bridge.
        double[] xPoints = {0.274, 0.334, 0.410, 0.500, 0.592, 0.684};
        // The actor walks through the visual middle of the bridge's top surface,
        // not on the lower/front lip of the planks.
        double[] yPoints = {0.604, 0.595, 0.585, 0.576, 0.570, 0.566};

        if (normalizedX <= xPoints[0]) {
            return (int) Math.round(panel.SCREEN_HEIGHT * yPoints[0]);
        }
        for (int index = 1; index < xPoints.length; index++) {
            if (normalizedX <= xPoints[index]) {
                double range = xPoints[index] - xPoints[index - 1];
                double t = range <= 0.0 ? 0.0 : (normalizedX - xPoints[index - 1]) / range;
                double y = yPoints[index - 1] + (yPoints[index] - yPoints[index - 1]) * t;
                return (int) Math.round(panel.SCREEN_HEIGHT * y);
            }
        }
        return (int) Math.round(panel.SCREEN_HEIGHT * yPoints[yPoints.length - 1]);
    }

    static int riverPlatformY(GamePanel panel) {
        return riverPlatformY(panel, panel.playerX > 0 ? panel.playerX : panel.SCREEN_WIDTH / 2);
    }

    static int riverWaterY(GamePanel panel) {
        return (int) Math.round(panel.SCREEN_HEIGHT * 0.78);
    }

    static int riverWalkLeft(GamePanel panel) {
        int bridgeStart = (int) Math.round(panel.SCREEN_WIDTH * 0.274);
        return bridgeStart + characterWidth(panel) / 2;
    }

    static int riverWalkRight(GamePanel panel) {
        int bridgeEnd = (int) Math.round(panel.SCREEN_WIDTH * 0.684);
        return bridgeEnd - characterWidth(panel) / 2;
    }

    /**
     * Default river spawn is deliberately biased toward the visual middle of the bridge,
     * so the character does not appear stuck on the far edge after entering the river map
     * or after loading an older save with a stale bridge position.
     */
    static int riverDefaultSpawnX(GamePanel panel) {
        int preferred = (int) Math.round(panel.SCREEN_WIDTH * 0.500);
        return Math.max(riverWalkLeft(panel), Math.min(riverWalkRight(panel), preferred));
    }

    /** Side-view shop placement: brought slightly forward while remaining anchored to the bridge. */
    static ShopLayout riverShop(GamePanel panel) {
        int width = (int) Math.round(panel.SCREEN_WIDTH * 0.295);
        width = Math.min(width, (int) Math.round(panel.SCREEN_HEIGHT * 0.61 * 709.0 / 532.0));
        width = Math.max(330, width);
        int height = (int) Math.round(width * 532.0 / 709.0);
        // Move the shop toward the bridge entrance so its right dock visually
        // overlaps the bridge landing instead of looking recessed in the background.
        int x = (int) Math.round(panel.SCREEN_WIDTH * 0.028);

        int interactionX = Math.max(riverWalkLeft(panel) + UiTheme.uiScale(panel, 14),
                x + width - UiTheme.uiScale(panel, 52));
        // The shop dock remains connected to the bridge's front edge even though
        // the character lane is placed farther back, in the middle of the boards.
        int bridgeY = riverPlatformY(panel, interactionX)
                + (int) Math.round(panel.SCREEN_HEIGHT * 0.022);

        // Align the shop's visible walking deck (source Y ~= 394) with the
        // bridge board surface. This makes the shop feel connected to the bridge
        // rather than tilted backward or floating behind it.
        double deckSurfaceRatio = 394.0 / 532.0;
        int y = bridgeY - (int) Math.round(height * deckSurfaceRatio)
                + UiTheme.uiScale(panel, 1);
        int promptY = bridgeY - characterHeight(panel) - UiTheme.uiScale(panel, 60);
        return new ShopLayout(x, y, width, height, interactionX, promptY);
    }

    /**
     * Smaller and farther left-aligned idle boat. All collision, deck, shop, foreground,
     * and wave positions derive from this single layout.
     */
    static BoatLayout seaBoat(GamePanel panel) {
        int widthByScreen = (int) Math.round(panel.SCREEN_WIDTH * 0.480);
        int widthByHeight = (int) Math.round(panel.SCREEN_HEIGHT * 0.900);
        int width = Math.max(510, Math.min(widthByScreen, widthByHeight));
        int height = (int) Math.round(width * 941.0 / 1672.0);

        int x = Math.max(UiTheme.uiScale(panel, 34), (int) Math.round(panel.SCREEN_WIDTH * 0.055));
        int waterY = (int) Math.round(panel.SCREEN_HEIGHT * 0.792);
        int bob = (int) Math.round(Math.sin(panel.wavePhase * 0.72)
                * Math.max(1.5, panel.SCREEN_HEIGHT * 0.0028));
        int y = waterY - (int) Math.round(height * 0.880) + bob;

        int deckY = y + (int) Math.round(height * 0.730);
        int walkLeft = x + (int) Math.round(width * 0.390) + characterWidth(panel) / 2;
        int walkRight = x + (int) Math.round(width * 0.790) - characterWidth(panel) / 2;

        // Interaction remains restricted to the covered/canopy section and is biased left.
        int shopLeft = x + (int) Math.round(width * 0.455);
        int shopRight = x + (int) Math.round(width * 0.605);
        int shopPromptX = x + (int) Math.round(width * 0.505);
        int shopPromptY = y + (int) Math.round(height * 0.300);

        int foregroundY = y + (int) Math.round(height * 0.665);
        double tilt = Math.sin(panel.wavePhase * 0.47) * 0.004;
        return new BoatLayout(x, y, width, height, deckY,
                walkLeft, walkRight,
                shopLeft, shopRight, shopPromptX, shopPromptY,
                foregroundY, waterY, tilt);
    }

    /** Fishing bobber is placed outside the hull so it remains visible. */
    static int seaFishingHookX(GamePanel panel, BoatLayout boat, boolean facingRight) {
        int offset = UiTheme.uiScale(panel, 46);
        if (facingRight) return Math.min(panel.SCREEN_WIDTH - offset, boat.x + boat.width + offset);
        return Math.max(offset, boat.x - offset);
    }

    static int shopInteractionThreshold(GamePanel panel) {
        return Math.max(64, UiTheme.uiScale(panel, 82));
    }
}
