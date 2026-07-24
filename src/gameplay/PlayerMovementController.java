/** Constrains player movement to the river bridge or the deck of the idle sea shop boat. */
final class PlayerMovementController {
    private PlayerMovementController() {}

    static boolean update(GamePanel panel) {
        int left;
        int right;
        if ("laut".equals(panel.selectedMap)) {
            WorldGeometry.BoatLayout layout = WorldGeometry.seaBoat(panel);
            left = layout.walkLeft;
            right = layout.walkRight;
        } else {
            left = WorldGeometry.riverWalkLeft(panel);
            right = WorldGeometry.riverWalkRight(panel);
        }

        boolean moving = false;
        if (panel.movingLeft && !panel.movingRight) {
            panel.playerX = Math.max(left, panel.playerX - panel.WALK_SPEED);
            panel.facingRight = false;
            moving = true;
        } else if (panel.movingRight && !panel.movingLeft) {
            panel.playerX = Math.min(right, panel.playerX + panel.WALK_SPEED);
            panel.facingRight = true;
            moving = true;
        }
        panel.playerX = Math.max(left, Math.min(right, panel.playerX));
        return moving;
    }

    static void placeAtDefaultSpawn(GamePanel panel) {
        if ("laut".equals(panel.selectedMap)) {
            WorldGeometry.BoatLayout layout = WorldGeometry.seaBoat(panel);
            panel.playerX = (layout.walkLeft + layout.walkRight) / 2;
        } else {
            panel.playerX = WorldGeometry.riverDefaultSpawnX(panel);
        }
    }
}
