import java.awt.*;

/** Compatibility facade. Concrete renderers are split by screen. */
public final class GameRenderer {
    private GameRenderer() {}

    public static void renderCurrentState(Graphics2D g2, int cx, int cy, GamePanel p) {
        switch (p.currentState) {
            case MAIN_MENU -> MainMenuRenderer.render(g2, cx, cy, p);
            case CREDITS -> CreditsRenderer.render(g2, cx, cy, p);
            case MAP_GRAPH -> MapScreenRenderer.render(g2, cx, cy, p);
            case WALKING, CASTING, WAITING -> GameplayRenderer.renderWorld(g2, cx, cy, p);
            case MINIGAME -> {
                GameplayRenderer.renderWorld(g2, cx, cy, p);
                GameplayRenderer.renderMinigame(g2, cx, cy, p);
            }
            case SHOW_FISH -> CatchResultRenderer.render(g2, cx, cy, p);
            case ALBUM -> AlbumRenderer.render(g2, cx, cy, p);
            case INVENTORY -> InventoryRenderer.render(g2, cx, cy, p);
            case FISH_SHOP -> {
                GameplayRenderer.renderWorld(g2, cx, cy, p);
                FishShopRenderer.render(g2, cx, cy, p);
            }
            case UPGRADE_TREE -> UpgradeScreenRenderer.render(g2, cx, cy, p);
            case POISON_QTE -> QteScreenRenderer.render(g2, cx, cy, p);
        }
    }

    public static void drawMainMenu(Graphics2D g2, int cx, int cy, GamePanel p) { MainMenuRenderer.render(g2, cx, cy, p); }
    public static void drawGraphMap(Graphics2D g2, int cx, int cy, GamePanel p) { MapScreenRenderer.render(g2, cx, cy, p); }
    public static void drawUpgradeTree(Graphics2D g2, int cx, int cy, GamePanel p) { UpgradeScreenRenderer.render(g2, cx, cy, p); }
    public static void drawQteScreen(Graphics2D g2, int cx, int cy, GamePanel p) { QteScreenRenderer.render(g2, cx, cy, p); }
    public static void drawHUD(Graphics2D g2, int cx, int cy, GamePanel p) { HudRenderer.render(g2, cx, cy, p); }
    public static void drawPauseMenu(Graphics2D g2, int cx, int cy, GamePanel p) { PauseOverlayRenderer.render(g2, cx, cy, p); }
    public static void drawShadowText(Graphics2D g2, String text, int x, int y, Color main, Color shadow) {
        RenderSupport.drawShadowText(g2, text, x, y, main, shadow);
    }
}
