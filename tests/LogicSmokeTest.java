import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.event.KeyEvent;

public final class LogicSmokeTest {
    private static GamePanel sharedPanel;
    public static void main(String[] args) {
        testQueue();
        testStack();
        testHashTable();
        testGraph();
        testUpgradeTree();
        testDatabase();
        testUiRendering();
        testRenderRouter();
        testInputController();
        testCatchGoesToInventoryWithoutAutoSale();
        testInventoryTransactions();
        testWorldGeometryAndInteraction();
        testCharacterAssets();
        testEquippedRodRendering();
        testEquipmentLoadoutAndInventory();
        testCharacterGrounding();
        testMusicRoutingAndResources();
        testSoundEffectResources();
        if (sharedPanel != null) sharedPanel.shutdownAudio();
        System.out.println("ALL_SMOKE_TESTS_PASSED (ui=Java2D, modular-equipment-loadout-v10)");
    }

    private static void testQueue() {
        MyQueue<Integer> queue = new MyQueue<>();
        queue.enqueue(10);
        queue.enqueue(20);
        require(queue.dequeue() == 10, "Queue must be FIFO");
        require(queue.peek() == 20, "Queue peek failed");
    }

    private static void testStack() {
        MyStack<String> stack = new MyStack<>();
        stack.push("menu");
        stack.push("map");
        require("map".equals(stack.pop()), "Stack must be LIFO");
    }

    private static void testHashTable() {
        MyHashTable<String, Integer> table = new MyHashTable<>();
        table.put("Ikan Mas", 1);
        table.put("Ikan Mas", 2);
        require(table.get("Ikan Mas") == 2, "Hash table update failed");
    }

    private static void testGraph() {
        LocationGraph graph = new LocationGraph();
        require(graph.hasRoute("danau", "laut"), "Graph route missing");
        require(graph.findNode("laut") != null, "Graph node missing");
    }

    private static void testUpgradeTree() {
        UpgradeTree tree = new UpgradeTree();
        require(tree.findNode("rod_2") != null, "rod_2 missing");
        require(tree.findNode("barbed_hook") != null, "barbed_hook missing");
        require(tree.findNode("poison_hook") != null, "poison_hook missing");
    }

    private static void testDatabase() {
        GameDatabase.initDatabase();
        require(GameDatabase.findFishByName("Ikan Mas") != null, "Fish database missing Ikan Mas");
        require(!GameDatabase.mapDatabase.isEmpty(), "Map database empty");
    }

    private static void testUiRendering() {
        GamePanel panel = testPanel();
        BufferedImage canvas = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            GameRenderer.drawMainMenu(graphics, 640, 360, panel);
            GameRenderer.drawGraphMap(graphics, 640, 360, panel);
            GameRenderer.drawUpgradeTree(graphics, 640, 360, panel);
            GameRenderer.drawQteScreen(graphics, 640, 360, panel);
            GameRenderer.drawPauseMenu(graphics, 640, 360, panel);
        } finally {
            graphics.dispose();
        }
    }


    private static void testRenderRouter() {
        GamePanel panel = testPanel();
        panel.targetFish = GameDatabase.findFishByName("Ikan Mas");
        panel.selectedMap = "danau";
        BufferedImage canvas = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            for (GamePanel.State state : GamePanel.State.values()) {
                panel.currentState = state;
                GameRenderer.renderCurrentState(graphics, 640, 360, panel);
            }
        } finally {
            graphics.dispose();
        }
    }

    private static void testInputController() {
        GamePanel panel = testPanel();
        panel.currentState = GamePanel.State.MAIN_MENU;
        int initialIndex = panel.menuIndex;
        panel.keyPressed(new KeyEvent(panel, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), 0,
                KeyEvent.VK_DOWN, KeyEvent.CHAR_UNDEFINED));
        require(panel.menuIndex == (initialIndex + 1) % 6, "Input controller menu navigation failed");
        panel.menuIndex = 5;
        panel.keyPressed(new KeyEvent(panel, KeyEvent.KEY_PRESSED, System.currentTimeMillis(), 0,
                KeyEvent.VK_DOWN, KeyEvent.CHAR_UNDEFINED));
        require(panel.menuIndex == 0, "Six-item main menu wrap failed");
        panel.keyReleased(new KeyEvent(panel, KeyEvent.KEY_RELEASED, System.currentTimeMillis(), 0,
                KeyEvent.VK_DOWN, KeyEvent.CHAR_UNDEFINED));
    }

    private static void testCatchGoesToInventoryWithoutAutoSale() {
        try {
            GamePanel panel = testPanel();
            panel.playerInventoryTable.clear();
            panel.gold = 321;
            panel.totalFishCaught = 0;
            panel.targetFish = GameDatabase.findFishByName("Ikan Mas");
            panel.catchProgress = 1.10f;
            panel.fishZoneY = 0;
            panel.cursorY = 300;
            java.lang.reflect.Method updateMinigame = GamePanel.class.getDeclaredMethod("updateMinigame");
            updateMinigame.setAccessible(true);
            updateMinigame.invoke(panel);
            require(panel.playerInventoryTable.get("Ikan Mas") == 1,
                    "Caught fish must enter inventory");
            require(panel.gold == 321, "Caught fish must not be sold automatically");
            require(panel.totalFishCaught == 1, "Lifetime caught statistic should increment");
            require(panel.currentState == GamePanel.State.SHOW_FISH,
                    "Successful catch should open result screen");
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Unable to test catch flow", exception);
        }
    }

    private static void testInventoryTransactions() {
        GamePanel panel = testPanel();
        panel.playerInventoryTable.clear();
        panel.gold = 100;
        panel.totalFishSold = 0;
        panel.playerInventoryTable.put("Ikan Mas", 2);

        InventoryService.SaleResult first = InventoryService.sellOne(panel, "Ikan Mas");
        require(first.success, "Selling one fish should succeed");
        require(panel.playerInventoryTable.get("Ikan Mas") == 1, "Inventory count should decrement");
        require(panel.gold == 800, "Gold should increase only when fish is sold");
        require(panel.totalFishSold == 1, "Sold statistic should increment");

        InventoryService.SaleResult rest = InventoryService.sellAllOfType(panel, "Ikan Mas");
        require(rest.success, "Selling remaining fish should succeed");
        require(panel.playerInventoryTable.get("Ikan Mas") == null, "Sold-out fish should be removed");
        require(panel.gold == 1500, "Second sale revenue is incorrect");
    }

    private static void testWorldGeometryAndInteraction() {
        GamePanel panel = testPanel();
        panel.currentState = GamePanel.State.WALKING;
        panel.selectedMap = "laut";
        WorldGeometry.BoatLayout boat = WorldGeometry.seaBoat(panel);
        panel.playerX = boat.walkLeft;
        panel.movingLeft = true;
        PlayerMovementController.update(panel);
        require(panel.playerX >= boat.walkLeft, "Sea player escaped left deck boundary");
        panel.playerX = boat.walkRight;
        panel.movingLeft = false;
        panel.movingRight = true;
        PlayerMovementController.update(panel);
        require(panel.playerX <= boat.walkRight, "Sea player escaped right deck boundary");

        panel.movingRight = false;
        panel.playerX = (boat.shopLeft + boat.shopRight) / 2;
        require(WorldInteractionService.isNearShop(panel), "Sea shop proximity should be detected");

        require(boat.x < panel.SCREEN_WIDTH / 5, "Sea boat should be left-aligned");
        require(boat.width <= (int) (panel.SCREEN_WIDTH * 0.50), "Sea boat is still too large");
        require(boat.waterY > boat.deckY, "Sea wave line must remain below the walking deck");
        require(boat.waterY < (int) (panel.SCREEN_HEIGHT * 0.81), "Sea boat must appear farther away");
        int hookRight = WorldGeometry.seaFishingHookX(panel, boat, true);
        require(hookRight > boat.x + boat.width, "Sea fishing bobber must be outside the hull");
        panel.playerX = boat.shopLeft - 8;
        require(!WorldInteractionService.isNearShop(panel), "Sea shop must be limited to the canopy zone");

        panel.selectedMap = "danau";
        panel.playerX = WorldGeometry.riverShop(panel).interactionX;
        require(WorldInteractionService.isNearShop(panel), "River shop proximity should be detected");
        int leftY = WorldGeometry.riverPlatformY(panel, WorldGeometry.riverWalkLeft(panel));
        int rightY = WorldGeometry.riverPlatformY(panel, WorldGeometry.riverWalkRight(panel));
        require(leftY != rightY, "River bridge must use a curved walk surface instead of a constant Y");
        int centerY = WorldGeometry.riverPlatformY(panel, panel.SCREEN_WIDTH / 2);
        require(centerY < (int) (panel.SCREEN_HEIGHT * 0.59),
                "River character must walk through the middle of the bridge surface, not its front edge");
        require(Math.abs(WorldGeometry.riverDefaultSpawnX(panel) - panel.SCREEN_WIDTH / 2)
                        <= UiTheme.uiScale(panel, 4),
                "River character default spawn must remain centered along the bridge");
        WorldGeometry.ShopLayout riverShop = WorldGeometry.riverShop(panel);
        require(riverShop.x >= 0 && riverShop.x < (int) (panel.SCREEN_WIDTH * 0.03),
                "River shop should sit naturally near the left edge");
    }

    private static void testCharacterAssets() {
        GamePanel panel = testPanel();
        require(panel.characterFramesLoaded, "New modular character animation set was not loaded");
        require(CharacterAnimationController.currentFrame(panel, false) != null,
                "Idle character frame is missing");
        require(CharacterAnimationController.currentFrame(panel, true) != null,
                "Walk character frame is missing");
        require(panel.riverShopImage != null, "River shop image is missing");
        require(panel.seaShopBoatImage != null, "Sea shop boat image is missing");
        require(panel.basicHookImage != null, "Kail Super I asset is missing");
        require(panel.barbedHookImage != null, "Kail Super II asset is missing");
        require(panel.poisonHookImage != null, "Kail Beracun asset is missing");
        require(panel.bgLautSunrise != null, "Sea sunrise background is missing");
        require(panel.bgLautPagi != null, "Sea morning background is missing");
        require(panel.bgLautSore != null, "Sea evening background is missing");
        require(panel.bgLautMalam != null, "Sea night background is missing");
    }

    private static void testEquippedRodRendering() {
        GamePanel panel = testPanel();
        UpgradeTree.UpgradeNode rod7 = panel.upgradeTree.findNode("rod_7");
        require(rod7 != null, "rod_7 must exist");
        rod7.purchased = true;
        require(EquipmentService.equip(panel, "rod_7"), "Owned rod_7 must be equipable");
        require(panel.getCurrentRodLevel() == 7, "Current rod level must follow the selected loadout");
        require(FishingRodRenderer.currentRodImage(panel) == panel.pancinganImages[7],
                "Visible rod must use the selected rod asset");
        require(EquipmentService.equip(panel, "rod_1"), "Starter rod must remain selectable");
        require(panel.getCurrentRodLevel() == 1, "Player must be able to return to a previous rod");

        BufferedImage canvas = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            panel.selectedMap = "danau";
            panel.currentState = GamePanel.State.WAITING;
            panel.playerX = 640;
            GameRenderer.renderCurrentState(graphics, 640, 360, panel);
        } finally {
            graphics.dispose();
        }
    }

    private static void testEquipmentLoadoutAndInventory() {
        GamePanel panel = testPanel();
        UpgradeTree.UpgradeNode barbed = panel.upgradeTree.findNode("barbed_hook");
        UpgradeTree.UpgradeNode poison = panel.upgradeTree.findNode("poison_hook");
        require(barbed != null && poison != null, "Hook upgrades must exist");
        barbed.purchased = true;
        poison.purchased = true;

        require(EquipmentService.equip(panel, "barbed_hook"), "Purchased barbed hook must be equipable");
        require(panel.isHookEquipped("barbed_hook"), "Barbed hook selection was not applied");
        require(EquipmentService.equip(panel, "basic_hook"), "Basic hook must remain selectable");
        require(panel.isHookEquipped("basic_hook"), "Player must be able to restore the basic hook");
        require(EquipmentService.ownedEntries(panel).size() >= 5,
                "Equipment inventory should expose owned rods and hooks");

        BufferedImage canvas = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            panel.inventoryTab = GamePanel.InventoryTab.EQUIPMENT;
            panel.currentState = GamePanel.State.INVENTORY;
            GameRenderer.renderCurrentState(graphics, 640, 360, panel);
            panel.inventoryTab = GamePanel.InventoryTab.FISH;
        } finally {
            graphics.dispose();
        }
    }

    private static void testCharacterGrounding() {
        GamePanel panel = testPanel();
        panel.currentState = GamePanel.State.WALKING;
        panel.movingLeft = false;
        panel.movingRight = false;

        for (String map : new String[]{"danau", "laut"}) {
            panel.selectedMap = map;
            int height = WorldGeometry.characterHeight(panel);
            java.awt.Image frame = CharacterAnimationController.currentFrame(panel, false);
            int platformY = "laut".equals(map)
                    ? WorldGeometry.seaBoat(panel).deckY
                    : WorldGeometry.riverPlatformY(panel, panel.SCREEN_WIDTH / 2);
            int topY = CharacterAnimationController.groundedTopY(panel, frame, platformY, height);
            int visibleBottom = topY + height
                    - CharacterAnimationController.scaledTransparentBottom(frame, height);
            require(visibleBottom >= platformY && visibleBottom <= platformY + 3,
                    "Character visible feet must touch the platform on " + map);
        }
    }

    private static void testMusicRoutingAndResources() {
        GamePanel panel = testPanel();

        panel.currentState = GamePanel.State.MAIN_MENU;
        require(MusicDirector.trackFor(panel, 0L) == MusicTrack.HARBOR_AFTERGLOW,
                "Main menu music routing failed");

        panel.currentState = GamePanel.State.WALKING;
        panel.selectedMap = "danau";
        require(MusicDirector.trackFor(panel, 0L) == MusicTrack.RIVER_CANOPY,
                "River music routing failed");

        panel.selectedMap = "laut";
        require(MusicDirector.trackFor(panel, 0L) == MusicTrack.SEA_FIRST_LIGHT,
                "Sea sunrise music routing failed");
        require(MusicDirector.trackFor(panel, 20_000L) == MusicTrack.BLUEWATER_CRUISE,
                "Sea day music routing failed");
        require(MusicDirector.trackFor(panel, 40_000L) == MusicTrack.CORAL_SUNSET,
                "Sea sunset music routing failed");
        require(MusicDirector.trackFor(panel, 60_000L) == MusicTrack.MOONLIT_DEPTHS,
                "Sea night music routing failed");

        panel.currentState = GamePanel.State.FISH_SHOP;
        require(MusicDirector.trackFor(panel, 0L) == MusicTrack.DOCKSIDE_MARKET,
                "Shop music routing failed");

        for (MusicTrack track : MusicTrack.values()) {
            require(LogicSmokeTest.class.getResource(track.resourcePath) != null,
                    "Music resource missing: " + track.resourcePath);
        }

        panel.currentState = GamePanel.State.WALKING;
        panel.selectedMap = "danau";
        require(AmbientDirector.trackFor(panel, 0L) == AmbientTrack.FOREST_RIVER,
                "River map should use forest and stream ambience");

        panel.selectedMap = "laut";
        require(AmbientDirector.trackFor(panel, 0L) == AmbientTrack.SEA_DAWN,
                "Sea dawn ambience routing failed");
        require(AmbientDirector.trackFor(panel, 20_000L) == AmbientTrack.SEA_DAY,
                "Sea day ambience routing failed");
        require(AmbientDirector.trackFor(panel, 40_000L) == AmbientTrack.SEA_SUNSET,
                "Sea sunset ambience routing failed");
        require(AmbientDirector.trackFor(panel, 60_000L) == AmbientTrack.SEA_NIGHT,
                "Sea night ambience routing failed");

        panel.currentState = GamePanel.State.MAIN_MENU;
        require(AmbientDirector.trackFor(panel, 0L) == null,
                "Main menu should not play map ambience");

        for (AmbientTrack track : AmbientTrack.values()) {
            require(LogicSmokeTest.class.getResource(track.resourcePath()) != null,
                    "Ambience resource missing: " + track.resourcePath());
        }
    }


    private static void testSoundEffectResources() {
        GamePanel panel = testPanel();
        for (SoundEffect effect : SoundEffect.values()) {
            require(panel.hasSfxResource(effect), "Missing SFX resource: " + effect.resourcePath);
        }
        require(SoundEffect.values().length >= 20,
                "Complete audio build should include at least 20 contextual sound effects");
    }

    private static GamePanel testPanel() {
        if (sharedPanel == null) sharedPanel = new GamePanel(1280, 720);
        return sharedPanel;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
