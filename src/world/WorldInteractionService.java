/** Proximity-based interaction rules for the river shop and sea shop boat. */
final class WorldInteractionService {
    private WorldInteractionService() {}

    static boolean isNearShop(GamePanel panel) {
        if (panel.currentState != GamePanel.State.WALKING) return false;
        if ("laut".equals(panel.selectedMap)) {
            WorldGeometry.BoatLayout boat = WorldGeometry.seaBoat(panel);
            return panel.playerX >= boat.shopLeft && panel.playerX <= boat.shopRight;
        }
        int shopX = WorldGeometry.riverShop(panel).interactionX;
        return Math.abs(panel.playerX - shopX) <= WorldGeometry.shopInteractionThreshold(panel);
    }

    static int interactionX(GamePanel panel) {
        if ("laut".equals(panel.selectedMap)) return WorldGeometry.seaBoat(panel).shopPromptX;
        return WorldGeometry.riverShop(panel).interactionX;
    }

    static String shopName(GamePanel panel) {
        return "laut".equals(panel.selectedMap) ? "Toko Kapal Laut" : "Toko Sungai";
    }

    static void tryOpenShop(GamePanel panel) {
        if (!isNearShop(panel)) {
            panel.showNotif("Dekati area toko terlebih dahulu untuk berinteraksi.");
            return;
        }
        panel.movingLeft = false;
        panel.movingRight = false;
        panel.shopInventorySelection = 0;
        panel.interactionAnimTicks = 34;
        panel.pushState(GamePanel.State.FISH_SHOP);
    }
}
