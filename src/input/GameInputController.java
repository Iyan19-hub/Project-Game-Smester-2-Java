import java.awt.event.KeyEvent;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Keyboard input and state transitions. */
final class GameInputController {
    private static final int MAIN_MENU_ITEM_COUNT = 6;
    private final GamePanel p;

    GameInputController(GamePanel panel) {
        this.p = Objects.requireNonNull(panel);
    }

    void keyPressed(KeyEvent event) {
        int code = event.getKeyCode();
        if (code == KeyEvent.VK_M) {
            p.toggleMusic();
            return;
        }
        if (code == KeyEvent.VK_SPACE) p.spaceHeld = true;

        if (p.isPaused) {
            handlePauseInput(code);
            return;
        }

        if (code == KeyEvent.VK_P && isPausableState(p.currentState)) {
            p.isPaused = true;
            p.pauseMenuIndex = 0;
            return;
        }

        if (code == KeyEvent.VK_ESCAPE && handleEscape()) {
            p.playSfx(SoundEffect.UI_BACK);
            return;
        }

        playUiKeyFeedback(code);
        switch (p.currentState) {
            case MAIN_MENU -> handleMainMenu(code);
            case CREDITS -> handleCredits(code);
            case MAP_GRAPH -> handleMap(code);
            case UPGRADE_TREE -> handleUpgrade(code);
            case WALKING -> handleWalking(code);
            case CASTING -> handleCasting(code);
            case WAITING -> handleWaiting(code);
            case POISON_QTE -> handlePoisonQte(event);
            case SHOW_FISH -> handleCatchResult(code);
            case ALBUM -> handleAlbum(code);
            case INVENTORY -> handleInventory(code);
            case FISH_SHOP -> handleFishShop(code);
            default -> {
                // MINIGAME uses held-space state and requires no discrete key action.
            }
        }
    }

    void keyReleased(KeyEvent event) {
        int code = event.getKeyCode();
        if (code == KeyEvent.VK_SPACE) p.spaceHeld = false;
        if (code == KeyEvent.VK_LEFT || code == KeyEvent.VK_A) p.movingLeft = false;
        if (code == KeyEvent.VK_RIGHT || code == KeyEvent.VK_D) p.movingRight = false;
    }

    private void handlePauseInput(int code) {
        if (code == KeyEvent.VK_UP || code == KeyEvent.VK_W) {
            p.pauseMenuIndex = p.pauseMenuIndex == 0 ? 2 : p.pauseMenuIndex - 1;
        } else if (code == KeyEvent.VK_DOWN || code == KeyEvent.VK_S) {
            p.pauseMenuIndex = p.pauseMenuIndex == 2 ? 0 : p.pauseMenuIndex + 1;
        } else if (code == KeyEvent.VK_ENTER) {
            switch (p.pauseMenuIndex) {
                case 0 -> p.isPaused = false;
                case 1 -> {
                    p.isPaused = false;
                    p.goToMainMenu();
                }
                case 2 -> System.exit(0);
                default -> { }
            }
        }
    }

    private boolean handleEscape() {
        switch (p.currentState) {
            case MAP_GRAPH, ALBUM, INVENTORY, FISH_SHOP, UPGRADE_TREE, WALKING, CREDITS -> {
                p.closeOverlayState();
                return true;
            }
            case CASTING -> {
                p.castTimer = 0;
                p.currentState = GamePanel.State.WALKING;
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    private void handleMainMenu(int code) {
        if (code == KeyEvent.VK_UP || code == KeyEvent.VK_W) {
            p.menuIndex = Math.floorMod(p.menuIndex - 1, MAIN_MENU_ITEM_COUNT);
        } else if (code == KeyEvent.VK_DOWN || code == KeyEvent.VK_S) {
            p.menuIndex = (p.menuIndex + 1) % MAIN_MENU_ITEM_COUNT;
        } else if (code == KeyEvent.VK_ENTER) {
            p.leaveMainMenu();
            switch (p.menuIndex) {
                case 0 -> p.pushState(GamePanel.State.MAP_GRAPH);
                case 1 -> p.pushState(GamePanel.State.UPGRADE_TREE);
                case 2 -> p.pushState(GamePanel.State.ALBUM);
                case 3 -> p.openInventory();
                case 4 -> p.pushState(GamePanel.State.CREDITS);
                case 5 -> System.exit(0);
                default -> { }
            }
        }
    }


    private void handleCredits(int code) {
        if (code == KeyEvent.VK_ENTER || code == KeyEvent.VK_ESCAPE
                || code == KeyEvent.VK_BACK_SPACE) {
            p.closeOverlayState();
        }
    }

    private void handleMap(int code) {
        List<LocationGraph.LocationNode> nodes = p.locationGraph.getNodes();
        if (nodes.isEmpty()) return;

        if (code == KeyEvent.VK_LEFT || code == KeyEvent.VK_A) {
            p.graphTargetNode = nodes.get(Math.floorMod(indexOfNode(nodes, p.graphTargetNode) - 1, nodes.size())).id;
        } else if (code == KeyEvent.VK_RIGHT || code == KeyEvent.VK_D) {
            p.graphTargetNode = nodes.get((indexOfNode(nodes, p.graphTargetNode) + 1) % nodes.size()).id;
        } else if (code == KeyEvent.VK_ENTER) {
            enterSelectedLocation();
        }
    }

    private int indexOfNode(List<LocationGraph.LocationNode> nodes, String nodeId) {
        for (int index = 0; index < nodes.size(); index++) {
            if (nodes.get(index).id.equals(nodeId)) return index;
        }
        return 0;
    }

    private void enterSelectedLocation() {
        LocationGraph.LocationNode target = p.locationGraph.findNode(p.graphTargetNode);
        if (target == null) return;

        if (!p.graphTargetNode.equals(p.currentGraphNode)) {
            if (!p.locationGraph.hasRoute(p.currentGraphNode, p.graphTargetNode)) {
                p.playSfx(SoundEffect.UI_BACK);
                p.showNotif("Tidak ada rute langsung ke " + target.name + ".");
                return;
            }
            if (!"gear_root".equals(target.requiredRodClass)) {
                UpgradeTree.UpgradeNode requirement = p.upgradeTree.findNode(target.requiredRodClass);
                if (requirement != null && !requirement.purchased) {
                    p.playSfx(SoundEffect.UI_BACK);
                    p.showNotif("Butuh " + requirement.name + " untuk menuju lokasi ini.");
                    return;
                }
            }
            p.currentGraphNode = p.graphTargetNode;
            p.playSfx(SoundEffect.AREA_TRAVEL);
            p.showNotif("Berlayar ke " + target.name + ".");
        }

        p.selectedMap = p.currentGraphNode;
        p.movingLeft = false;
        p.movingRight = false;
        p.spaceHeld = false;
        p.animFrame = 0;
        p.animTimer = 0;
        p.facingRight = true;
        PlayerMovementController.placeAtDefaultSpawn(p);
        p.preloadFishQueue(p.selectedMap);
        p.currentState = GamePanel.State.WALKING;
    }

    private void handleUpgrade(int code) {
        if (code == KeyEvent.VK_LEFT || code == KeyEvent.VK_A) {
            if (p.shopCol > 0) p.shopCol--;
            else if (p.shopPage > 0) {
                p.shopPage--;
                p.shopCol = UpgradeShopCatalog.COLUMNS - 1;
            }
            p.updateSelectedNodeFromShop();
        } else if (code == KeyEvent.VK_RIGHT || code == KeyEvent.VK_D) {
            if (p.shopCol < UpgradeShopCatalog.COLUMNS - 1) p.shopCol++;
            else if (p.shopPage < UpgradeShopCatalog.PAGE_COUNT - 1) {
                p.shopPage++;
                p.shopCol = 0;
            }
            p.updateSelectedNodeFromShop();
        } else if (code == KeyEvent.VK_UP || code == KeyEvent.VK_W) {
            if (p.shopRow > 0) p.shopRow--;
            p.updateSelectedNodeFromShop();
        } else if (code == KeyEvent.VK_DOWN || code == KeyEvent.VK_S) {
            if (p.shopRow < UpgradeShopCatalog.ROWS - 1) p.shopRow++;
            p.updateSelectedNodeFromShop();
        } else if (code == KeyEvent.VK_ENTER) {
            buySelectedUpgrade();
        }
    }

    private void buySelectedUpgrade() {
        UpgradeTree.UpgradeNode selected = p.selectedUpgradeNode;
        if (selected == null) return;
        if (selected.purchased) {
            p.playSfx(SoundEffect.UI_BACK);
            p.showNotif("Item sudah dibeli.");
        } else if (!selected.canUpgrade()) {
            p.playSfx(SoundEffect.UI_BACK);
            p.showNotif("Upgrade sebelumnya belum dibeli.");
        } else if (p.gold < selected.cost) {
            p.playSfx(SoundEffect.UI_BACK);
            p.showNotif("Koin kurang. Butuh Rp " + String.format("%,d", selected.cost) + ".");
        } else {
            p.gold -= selected.cost;
            selected.purchased = true;
            EquipmentService.autoEquipPurchased(p, selected.id);
            p.playSfx(SoundEffect.BUY_UPGRADE);
            p.saveGame();
            p.showNotif("Membeli dan memasang " + selected.name + ".");
        }
    }

    private void handleWalking(int code) {
        if (code == KeyEvent.VK_LEFT || code == KeyEvent.VK_A) {
            p.movingLeft = true;
        } else if (code == KeyEvent.VK_RIGHT || code == KeyEvent.VK_D) {
            p.movingRight = true;
        } else if (code == KeyEvent.VK_I) {
            p.openInventory();
        } else if (code == KeyEvent.VK_E) {
            WorldInteractionService.tryOpenShop(p);
        } else if (code == KeyEvent.VK_SPACE) {
            p.castTimer = 0;
            p.movingLeft = false;
            p.movingRight = false;
            p.currentState = GamePanel.State.CASTING;
        }
    }

    private void handleCasting(int code) {
        // Casting completes through the game loop; ESC is handled globally.
    }

    private void handleWaiting(int code) {
        if (p.isBaitBitten && code == KeyEvent.VK_SPACE) {
            if (p.isHookEquipped("poison_hook")) {
                p.startQteMinigame();
            } else {
                p.isFishPoisoned = false;
                p.setupMinigame(p.targetFish);
                p.currentState = GamePanel.State.MINIGAME;
            }
        }
    }

    private void handlePoisonQte(KeyEvent event) {
        char pressed = switch (event.getKeyCode()) {
            case KeyEvent.VK_UP, KeyEvent.VK_W -> 'W';
            case KeyEvent.VK_LEFT, KeyEvent.VK_A -> 'A';
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> 'S';
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> 'D';
            default -> ' ';
        };
        if (pressed == ' ' || p.qteQueue.isEmpty()) return;

        char expected = p.qteQueue.peek();
        if (pressed == expected) {
            p.playSfx(SoundEffect.QTE_CORRECT);
            p.qteQueue.dequeue();
            p.qteInputLog += pressed;
            if (p.qteQueue.isEmpty()) {
                p.isFishPoisoned = true;
                p.showNotif("Racun aktif. Ikan melambat.");
                p.setupMinigame(p.targetFish);
                p.fishZoneMaxSpeed *= 0.5f;
                p.fishZoneVelocity *= 0.5f;
                p.currentState = GamePanel.State.MINIGAME;
            }
        } else {
            p.playSfx(SoundEffect.QTE_WRONG);
            p.showNotif("Urutan salah. QTE diulang.");
            p.qteQueue.clear();
            p.qteInputLog = "";
            for (char character : p.targetQteList) p.qteQueue.enqueue(character);
        }
    }

    private void handleCatchResult(int code) {
        if (code != KeyEvent.VK_ENTER) return;
        p.playSfx(SoundEffect.UI_CONFIRM);
        p.animFrame = 0;
        p.animTimer = 0;
        p.castTimer = 0;
        p.movingLeft = false;
        p.movingRight = false;
        p.spaceHeld = false;
        p.isBaitBitten = false;
        p.fishWaitTimer = 0;
        p.bobberPhase = 0;
        p.saveGame();
        p.showNotif("Ikan tersimpan di inventory. Dekati toko untuk menjualnya.");
        p.currentState = GamePanel.State.WALKING;
    }

    private void handleAlbum(int code) {
        if (code == KeyEvent.VK_LEFT || code == KeyEvent.VK_A) {
            if (p.albumPage > 0) p.albumPage--;
        } else if (code == KeyEvent.VK_RIGHT || code == KeyEvent.VK_D) {
            Map<String, Fish> allFish = new LinkedHashMap<>();
            for (List<Fish> fishList : GameDatabase.mapDatabase.values()) {
                for (Fish fish : fishList) allFish.put(fish.name, fish);
            }
            int maxPage = Math.max(0, (allFish.size() - 1) / 8);
            if (p.albumPage < maxPage) p.albumPage++;
        }
    }

    private void handleInventory(int code) {
        if (code == KeyEvent.VK_I) {
            p.closeOverlayState();
            return;
        }
        if (code == KeyEvent.VK_Q || code == KeyEvent.VK_E || code == KeyEvent.VK_TAB) {
            p.inventoryTab = p.inventoryTab == GamePanel.InventoryTab.FISH
                    ? GamePanel.InventoryTab.EQUIPMENT
                    : GamePanel.InventoryTab.FISH;
            p.playSfx(SoundEffect.PAGE_OPEN);
            return;
        }

        if (p.inventoryTab == GamePanel.InventoryTab.EQUIPMENT) {
            handleEquipmentInventory(code);
            return;
        }

        List<InventoryService.InventoryEntry> entries = InventoryService.entries(p);
        int size = entries.size();
        if (size == 0) return;
        if (code == KeyEvent.VK_LEFT || code == KeyEvent.VK_A) {
            p.inventorySelection = Math.max(0, p.inventorySelection - 1);
        } else if (code == KeyEvent.VK_RIGHT || code == KeyEvent.VK_D) {
            p.inventorySelection = Math.min(size - 1, p.inventorySelection + 1);
        } else if (code == KeyEvent.VK_UP || code == KeyEvent.VK_W) {
            p.inventorySelection = Math.max(0, p.inventorySelection - 4);
        } else if (code == KeyEvent.VK_DOWN || code == KeyEvent.VK_S) {
            p.inventorySelection = Math.min(size - 1, p.inventorySelection + 4);
        }
    }

    private void handleEquipmentInventory(int code) {
        List<EquipmentService.Entry> entries = EquipmentService.ownedEntries(p);
        int size = entries.size();
        p.equipmentSelection = InventoryRenderer.clampSelection(p.equipmentSelection, size);
        if (size == 0) return;

        if (code == KeyEvent.VK_LEFT || code == KeyEvent.VK_A) {
            p.equipmentSelection = Math.max(0, p.equipmentSelection - 1);
        } else if (code == KeyEvent.VK_RIGHT || code == KeyEvent.VK_D) {
            p.equipmentSelection = Math.min(size - 1, p.equipmentSelection + 1);
        } else if (code == KeyEvent.VK_UP || code == KeyEvent.VK_W) {
            p.equipmentSelection = Math.max(0, p.equipmentSelection - 4);
        } else if (code == KeyEvent.VK_DOWN || code == KeyEvent.VK_S) {
            p.equipmentSelection = Math.min(size - 1, p.equipmentSelection + 4);
        } else if (code == KeyEvent.VK_ENTER) {
            EquipmentService.Entry selected = entries.get(p.equipmentSelection);
            if (selected.isEquipped(p)) {
                p.playSfx(SoundEffect.UI_BACK);
                p.showNotif(selected.name + " sudah dipakai.");
            } else if (EquipmentService.equip(p, selected.id)) {
                p.playSfx(SoundEffect.UI_CONFIRM);
                p.saveGame();
                p.showNotif("Memasang " + selected.name + ".");
                if (selected.type == EquipmentService.Type.ROD && !p.selectedMap.isBlank()) {
                    p.preloadFishQueue(p.selectedMap);
                }
            }
        }
    }

    private void handleFishShop(int code) {
        List<InventoryService.InventoryEntry> entries = InventoryService.entries(p);
        int size = entries.size();
        if (code == KeyEvent.VK_E) {
            p.closeOverlayState();
            return;
        }
        if (size == 0) return;

        p.shopInventorySelection = InventoryRenderer.clampSelection(p.shopInventorySelection, size);
        if (code == KeyEvent.VK_UP || code == KeyEvent.VK_W) {
            p.shopInventorySelection = Math.floorMod(p.shopInventorySelection - 1, size);
        } else if (code == KeyEvent.VK_DOWN || code == KeyEvent.VK_S) {
            p.shopInventorySelection = (p.shopInventorySelection + 1) % size;
        } else if (code == KeyEvent.VK_ENTER) {
            InventoryService.InventoryEntry selected = entries.get(p.shopInventorySelection);
            p.applySaleResult(InventoryService.sellOne(p, selected.fish.name));
        } else if (code == KeyEvent.VK_X) {
            InventoryService.InventoryEntry selected = entries.get(p.shopInventorySelection);
            p.applySaleResult(InventoryService.sellAllOfType(p, selected.fish.name));
        } else if (code == KeyEvent.VK_R) {
            p.applySaleResult(InventoryService.sellAll(p));
        }
    }

    private void playUiKeyFeedback(int code) {
        GamePanel.State state = p.currentState;
        boolean navigable = state == GamePanel.State.MAIN_MENU
                || state == GamePanel.State.MAP_GRAPH
                || state == GamePanel.State.UPGRADE_TREE
                || state == GamePanel.State.ALBUM
                || state == GamePanel.State.INVENTORY
                || state == GamePanel.State.FISH_SHOP
                || state == GamePanel.State.CREDITS;
        if (!navigable) return;

        boolean navigationKey = code == KeyEvent.VK_UP || code == KeyEvent.VK_DOWN
                || code == KeyEvent.VK_LEFT || code == KeyEvent.VK_RIGHT
                || code == KeyEvent.VK_W || code == KeyEvent.VK_A
                || code == KeyEvent.VK_S || code == KeyEvent.VK_D;
        if (navigationKey) {
            p.playSfx(SoundEffect.UI_MOVE);
        } else if (code == KeyEvent.VK_ENTER && state != GamePanel.State.FISH_SHOP) {
            p.playSfx(SoundEffect.UI_CONFIRM);
        }
    }

    private boolean isPausableState(GamePanel.State state) {
        return state == GamePanel.State.WALKING
                || state == GamePanel.State.WAITING
                || state == GamePanel.State.MINIGAME;
    }
}
