import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.util.*;
import java.util.List;

public class GamePanel extends JPanel implements Runnable, KeyListener {

    int SCREEN_WIDTH, SCREEN_HEIGHT;
    private volatile Thread gameThread;
    private final GameInputController inputController;
    private final AudioManager audioManager;
    private final MusicDirector musicDirector;
    private final AudioManager ambientAudioManager;
    private final AmbientDirector ambientDirector;
    private final SoundEffectManager soundEffectManager;
    private final SoundDirector soundDirector;

    enum State { MAIN_MENU, CREDITS, MAP_GRAPH, WALKING, CASTING, WAITING, MINIGAME, SHOW_FISH,
        ALBUM, INVENTORY, FISH_SHOP, UPGRADE_TREE, POISON_QTE }
    enum InventoryTab { FISH, EQUIPMENT }
    State currentState = State.MAIN_MENU;

    MyHashTable<String, Integer> playerInventoryTable = new MyHashTable<>(); // Inventory: Nama -> Jumlah
    MyHashTable<String, Fish>    fishDexTable         = new MyHashTable<>(); // Fishdex: Nama -> Object
    MyHashTable<String, Boolean> unlockedFishNamesTable = new MyHashTable<>(); // Album: Nama -> Ada
    MyQueue<Fish>           nextFishQueue    = new MyQueue<>();
    MyStack<String>         baitHistory      = new MyStack<>();
    MyStack<State>          uiStack          = new MyStack<>();

    // Custom game states & structures
    int gold = 2000; // Mulai dengan 2000 gold
    int totalFishCaught = 0; // Statistik seumur save; tidak berkurang saat ikan dijual
    int totalFishSold = 0;   // Statistik transaksi toko
    UpgradeTree upgradeTree = new UpgradeTree();
    LocationGraph locationGraph = new LocationGraph();
    UpgradeTree.UpgradeNode selectedUpgradeNode;
    String currentGraphNode = "danau";
    String graphTargetNode = "danau";
    
    // Showcase shop navigation variables
    public int shopPage = 0;
    public int shopRow = 0;
    public int shopCol = 0;
    int inventorySelection = 0;
    int equipmentSelection = 0;
    int shopInventorySelection = 0;
    InventoryTab inventoryTab = InventoryTab.FISH;
    String equippedRodId = "rod_1";
    String equippedHookId = "basic_hook";

    // QTE fields
    MyQueue<Character> qteQueue = new MyQueue<>();
    List<Character> targetQteList = new ArrayList<>();
    String qteInputLog = "";
    int qteTimer = 0;
    int qteMaxTime = 240; // 4 detik
    boolean isFishPoisoned = false;

    // ================================================================
    //  GAME VARS
    // ================================================================
    String selectedMap = "";
    Fish   targetFish;
    int    menuIndex      = 0;
    int    albumPage      = 0;
    boolean isPaused      = false;
    int     pauseMenuIndex = 0;

    // --- Walking ---
    // playerX = posisi karakter di layar (screen X), bukan world X.
    // Batas gerak = area jembatan yang terlihat di gambar map.
    // bridgeLeftPct / bridgeRightPct = proporsi lebar jembatan dari SCREEN_WIDTH.
    int     playerX      = 0;   // akan diinit di startWalking() berdasar SCREEN_WIDTH
    boolean movingLeft   = false;
    boolean movingRight  = false;
    final int WALK_SPEED = 5;
    int platformTopY = 0; // Y permukaan jembatan (di-set saat draw)

    // Proporsi batas jembatan pada gambar (0.0 – 1.0 dari SCREEN_WIDTH)
    // Sungai (bg_river_morning.png) : jembatan ~30% kiri s/d ~73% kanan
    // Laut   (bg_river_evening.png) : jembatan ~30% kiri s/d ~73% kanan (sama)
    final float BRIDGE_LEFT_PCT  = 0.30f;
    final float BRIDGE_RIGHT_PCT = 0.73f;

    // Proporsi Y permukaan jembatan dari tinggi layar.
    // Naikkan nilai ini (misal 0.70) jika karakter masih melayang,
    // turunkan (misal 0.63) jika karakter tertanam di jembatan.
    final float BRIDGE_SURFACE_PCT = 0.68f;

    // --- Casting ---
    int castTimer = 0;

    // --- Waiting ---
    int     fishWaitTimer  = 0;
    int     targetWaitTime = 200;
    boolean isBaitBitten   = false;
    double  bobberPhase    = 0;

    // --- Minigame (Stardew Valley style) ---
    float fishZoneY        = 150f;
    float fishZoneVelocity = 2f;
    float cursorY          = 150f;
    float cursorVelocity   = 0f;
    boolean spaceHeld      = false;
    float catchProgress    = 0.35f;
    int   fishZoneH        = 90;
    float fishZoneMaxSpeed = 2f;

    final int MINI_PANEL_H       = 380;
    final int MINI_PANEL_INNER_W = 80;
    final int CURSOR_H           = 28;

    // ================================================================
    //  VISUAL ANIMATION VARS
    // ================================================================
    double bgScroll   = 0;
    double cloudScroll= 0;
    double wavePhase  = 0;

    // ================================================================
    //  SAVE / LOAD NOTIFICATION
    // ================================================================
    // Pesan notifikasi di layar ("Game tersimpan!", "Data dimuat!", dsb.)
    String saveNotifText  = "";
    int    saveNotifTimer = 0;   // hitung mundur dalam tick (60 tick ≈ 1 detik)
    static final int NOTIF_DURATION = 180; // tampil selama ~3 detik

    // ================================================================
    //  ASSETS
    // ================================================================
    Image bgAlbum, imgSlot, imgPlayerFishing;
    Image bgWater, bgClouds, uiWaterRipple, uiPauseWindow, uiCatchSuccess;
    // Extra assets
    Image bgRiverMorning, bgRiverEvening, bgCloudsDark, uiRainEffect;
    Image bgLautSunrise, bgLautPagi, bgLautSore, bgLautMalam, imgBoatRight, imgBoatLeft;
    Image riverShopImage, seaShopBoatImage;
    Image basicHookImage, barbedHookImage, poisonHookImage;
    public Image[] pancinganImages = new Image[17];
    Map<String, Image> fishImages = new HashMap<>();

    // ================================================================
    //  CHARACTER WALK ANIMATION
    // ================================================================
    Image[] idleFramesRight = new Image[4];
    Image[] idleFramesLeft = new Image[4];
    Image[] walkFramesRight = new Image[6];
    Image[] walkFramesLeft  = new Image[6];
    Image[] interactFramesRight = new Image[4];
    Image[] interactFramesLeft = new Image[4];
    Image[] celebrateFramesRight = new Image[6];
    Image[] celebrateFramesLeft = new Image[6];
    boolean walkFramesLoaded = false; // compatibility alias
    boolean characterFramesLoaded = false;
    int interactionAnimTicks = 0;
    int celebrateAnimTicks = 0;
    int  animFrame   = 0;
    int  animTimer   = 0;
    final int ANIM_SPEED = 6;
    boolean facingRight = true;

    // ================================================================
    //  OPTIONAL JAVAFX VIDEO (Main Menu Background)
    // ================================================================
    private JavaFxVideoBridge menuVideoBridge;

    // ================================================================
    //  CONSTRUCTOR
    // ================================================================
    public GamePanel() {
        this(defaultScreenWidth(), defaultScreenHeight());
    }

    public GamePanel(int width, int height) {
        SCREEN_WIDTH = Math.max(960, width);
        SCREEN_HEIGHT = Math.max(540, height);

        setPreferredSize(new Dimension(SCREEN_WIDTH, SCREEN_HEIGHT));
        setBackground(Color.BLACK);
        setDoubleBuffered(true);
        inputController = new GameInputController(this);
        audioManager = new AudioManager();
        musicDirector = new MusicDirector(this, audioManager);
        ambientAudioManager = new AudioManager();
        ambientDirector = new AmbientDirector(this, ambientAudioManager);
        soundEffectManager = new SoundEffectManager();
        soundDirector = new SoundDirector(this, soundEffectManager);
        addKeyListener(this);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                requestGameFocus();
            }
        });
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        setLayout(null);

        initDatabase();
        loadAssets();
        initBaits();
        loadGameData();
        EquipmentService.normalizeLoadout(this);

        selectedUpgradeNode = upgradeTree.findNode("rod_2");
        uiStack.push(State.MAIN_MENU);
        setOpaque(false);
    }

    private static int defaultScreenWidth() {
        return Toolkit.getDefaultToolkit().getScreenSize().width;
    }

    private static int defaultScreenHeight() {
        return Toolkit.getDefaultToolkit().getScreenSize().height;
    }

    public int getCurrentRodLevel() {
        return EquipmentService.currentRodLevel(this);
    }

    public String getEquippedRodId() {
        return equippedRodId;
    }

    public String getEquippedHookId() {
        return equippedHookId;
    }

    boolean isHookEquipped(String hookId) {
        return EquipmentService.isHookEquipped(this, hookId);
    }

    public int getRodLevelFromId(String id) {
        if (id == null || !id.startsWith("rod_")) return -1;
        try {
            return Integer.parseInt(id.substring(4));
        } catch (Exception e) {
            return -1;
        }
    }

    /** Menghubungkan layer video opsional tanpa membuat game bergantung pada JavaFX. */
    public void setMenuVideoBridge(JavaFxVideoBridge bridge) {
        this.menuVideoBridge = bridge;
        if (bridge != null) {
            bridge.resize(SCREEN_WIDTH, SCREEN_HEIGHT);
            bridge.setLayerVisible(currentState == State.MAIN_MENU);
        }
        if (currentState == State.MAIN_MENU) startMenuVideo();
    }

    private void startMenuVideo() {
        setOpaque(false);
        if (menuVideoBridge != null) {
            menuVideoBridge.setLayerVisible(true);
            menuVideoBridge.playLoop("res/video_main_menu.mp4", 7.0);
        }
    }

    private void stopMenuVideo() {
        setOpaque(true);
        if (menuVideoBridge != null) {
            menuVideoBridge.setLayerVisible(false);
            menuVideoBridge.stop();
        }
    }

    void pushState(State newState) {
        uiStack.push(currentState);
        currentState = newState;
        if (newState == State.CREDITS) {
            stopMenuVideo();
        }
        if (newState == State.UPGRADE_TREE) {
            shopPage = 0;
            shopRow = 0;
            shopCol = 0;
            selectedUpgradeNode = upgradeTree.findNode("rod_2");
        }
    }

    /** Transisi ke Main Menu dari state lain — juga auto-save */
    void goToMainMenu() {
        // Reset semua input state agar tidak 'nyangkut' saat kembali
        movingLeft  = false;
        movingRight = false;
        spaceHeld   = false;
        castTimer   = 0;
        isBaitBitten = false;
        interactionAnimTicks = 0;
        celebrateAnimTicks = 0;
        saveGame(); // Auto-save sebelum kembali ke menu
        currentState = State.MAIN_MENU;
        uiStack.clear();
        uiStack.push(State.MAIN_MENU);
        startMenuVideo();
    }

    /** Transisi keluar dari Main Menu */
    void leaveMainMenu() {
        stopMenuVideo();
    }

    // ================================================================
    //  SAVE / LOAD
    // ================================================================

    /** Simpan semua data game yang relevan ke file. */
    public void saveGame() {
        SaveManager.GameSaveData data = new SaveManager.GameSaveData();

        // Inventory: simpan nama tiap ikan (boleh duplikat)
        for (MyHashTable.Entry<String, Integer> entry : playerInventoryTable.entrySet()) {
            for (int i = 0; i < entry.value; i++) {
                data.inventoryFishNames.add(entry.key);
            }
        }

        // Album
        data.unlockedFishNames.addAll(unlockedFishNamesTable.keys());

        // Posisi & map terakhir
        data.lastMap     = selectedMap;
        data.lastPlayerX = playerX;
        
        data.totalFishCaught = totalFishCaught;
        data.totalFishSold = totalFishSold;
        data.gold = gold;
        data.equippedRodId = equippedRodId;
        data.equippedHookId = equippedHookId;

        // Upgrades
        for (UpgradeTree.UpgradeNode node : upgradeTree.getAllNodes()) {
            if (node.purchased) {
                data.purchasedUpgrades.add(node.id);
            }
        }

        boolean ok = SaveManager.save(data);
        showNotif(ok ? "✓  Game tersimpan!" : "⚠  Gagal menyimpan!");
    }

    /**
     * Muat data dari file save dan terapkan ke state game.
     * Dipanggil saat konstruktor (startup).
     */
    private void loadGameData() {
        SaveManager.GameSaveData data = SaveManager.load();
        if (!data.hasSaveData()) return; // tidak ada save — mulai baru

        playerInventoryTable.clear();
        // Rebuild inventory dari nama ikan yang tersimpan
        for (String fishName : data.inventoryFishNames) {
            Fish found = findFishByName(fishName);
            if (found != null) {
                Integer count = playerInventoryTable.get(fishName);
                playerInventoryTable.put(fishName, count == null ? 1 : count + 1);
            }
        }

        // Album
        unlockedFishNamesTable.clear();
        for (String name : data.unlockedFishNames) {
            unlockedFishNamesTable.put(name, true);
        }

        // Map & posisi (hanya digunakan kalau nanti masuk WALKING kembali)
        if (!data.lastMap.isEmpty()) {
            selectedMap = data.lastMap;
            currentGraphNode = selectedMap;
            graphTargetNode = selectedMap;
        }
        if (data.lastPlayerX > 0) playerX = data.lastPlayerX;
        if (!"laut".equals(selectedMap)) {
            int left = WorldGeometry.riverWalkLeft(this);
            int right = WorldGeometry.riverWalkRight(this);
            int centered = WorldGeometry.riverDefaultSpawnX(this);
            int comfortRadius = UiTheme.uiScale(this, 110);
            playerX = Math.max(left, Math.min(right, playerX));
            if (Math.abs(playerX - centered) > comfortRadius) {
                playerX = centered;
            }
        }
        gold = Math.max(0, data.gold);
        int inventoryCount = InventoryService.totalCount(this);
        totalFishCaught = Math.max(data.totalFishCaught, inventoryCount);
        totalFishSold = Math.max(0, data.totalFishSold);

        // Upgrades
        for (String upId : data.purchasedUpgrades) {
            UpgradeTree.UpgradeNode node = upgradeTree.findNode(upId);
            if (node != null) node.purchased = true;
        }
        equippedRodId = data.equippedRodId;
        equippedHookId = data.equippedHookId;
        EquipmentService.normalizeLoadout(this);

        showNotif("Data dimuat — " + inventoryCount + " ikan di inventory, Rp "
                + String.format("%,d", gold) + ".");
        System.out.println("[GamePanel] Load selesai: inventory=" + inventoryCount
                + ", caught=" + totalFishCaught + ", sold=" + totalFishSold
                + ", gold=" + gold + ", map=" + selectedMap);
    }

    /** Cari objek Fish dari semua map database berdasarkan nama. */
    private Fish findFishByName(String name) {
        return GameDatabase.findFishByName(name);
    }

    /** Tampilkan teks notifikasi di layar selama NOTIF_DURATION tick. */
    void showNotif(String text) {
        saveNotifText  = text;
        saveNotifTimer = NOTIF_DURATION;
    }

    // ================================================================
    //  DATABASE
    // ================================================================
    private void initDatabase() {
        GameDatabase.initDatabase();

        // Rebuild Fishdex from shared DB
        fishDexTable.clear();
        for (List<Fish> list : GameDatabase.mapDatabase.values()) {
            for (Fish f : list) {
                fishDexTable.put(f.name, f);
            }
        }
    }

    private void initBaits() {
        baitHistory.push("Umpan Cacing");
        baitHistory.push("Umpan Udang");
        baitHistory.push("Umpan Pelet Master");
    }

    // ================================================================
    //  ASSET LOADING
    // ================================================================
    private void loadAssets() {
        bgAlbum         = loadImg("/images/bg_album.png");
        imgSlot         = loadImg("/images/item_slot.png");
        imgPlayerFishing= loadImg("/images/player_fishing.png");
        bgWater         = loadImg("/images/bg_river_day.png");   // main menu scrolling bg
        bgClouds        = loadImg("/images/bg_clouds.png");       // light clouds (sungai)
        bgCloudsDark    = loadImg("/images/bg_clouds_dark.png"); // dark clouds (laut)
        bgRiverMorning  = loadImg("/images/bg_river_morning.png"); // sungai background
        bgRiverEvening  = loadImg("/images/bg_river_evening.png"); // laut background
        uiWaterRipple   = loadImg("/images/ui_water_ripple.png");
        uiPauseWindow   = loadImg("/images/ui_pause_window.png");
        uiCatchSuccess  = loadImg("/images/ui_catch_success.png");
        uiRainEffect    = loadImg("/images/ui_rain_effect.png");   // rain overlay (laut)
        bgLautSunrise   = loadImg("/images/bg_laut_sunrise.png");
        bgLautPagi      = loadImg("/images/bg_laut_pagi.png");
        bgLautSore      = loadImg("/images/bg_laut_sore.png");
        bgLautMalam     = loadImg("/images/bg_laut_malam.png");
        imgBoatRight    = loadImg("/images/boat/kapalkanan.png");
        imgBoatLeft     = loadImg("/images/boat/kapalkiri.png");
        riverShopImage  = loadImg("/images/world/river_shop.png");
        seaShopBoatImage= loadImg("/images/world/sea_shop_boat.png");
        basicHookImage   = loadImg("/kail/kail_super1.png");
        barbedHookImage  = loadImg("/kail/kail_super2.png");
        poisonHookImage  = loadImg("/kail/kail_beracun.png");

        for (int i = 1; i <= 16; i++) {
            if (i == 6) continue;
            pancinganImages[i] = loadImg("/images/pancingan/pancingan " + i + ".png");
        }

        // Load modular character animation set supplied by the user.
        CharacterAnimationController.load(this);

        Set<String> loaded = new HashSet<>();
        for (List<Fish> list : GameDatabase.mapDatabase.values()) {
            for (Fish f : list) {
                if (!loaded.contains(f.name)) {
                    Image img = loadImg("/images/" + f.imagePath);
                    if (img != null) fishImages.put(f.name, img);
                    loaded.add(f.name);
                }
            }
        }
    }

    private Image loadImg(String path) {
        Image image = AssetLoader.loadImage(path);
        if (image == null) {
            System.err.println("[Asset] Tidak ditemukan: " + path);
        }
        return image;
    }

    public Image getHookImage(String hookId) {
        return switch (hookId == null ? "basic_hook" : hookId) {
            case "barbed_hook" -> barbedHookImage != null ? barbedHookImage : basicHookImage;
            case "poison_hook" -> poisonHookImage != null ? poisonHookImage : basicHookImage;
            default -> basicHookImage;
        };
    }


    // ================================================================
    //  FISH QUEUE MANAGEMENT
    // ================================================================
    void preloadFishQueue(String map) {
        nextFishQueue.clear();
        List<Fish> available = GameDatabase.mapDatabase.get(map);
        if (available == null || available.isEmpty()) return;

        int level = getCurrentRodLevel();
        int legWt = (level - 1) * 3;
        int rareWt = 10 + (level - 1) * 2;
        int commonWt = 100 - legWt - rareWt;

        List<Fish> commons = new ArrayList<>();
        List<Fish> rares = new ArrayList<>();
        List<Fish> legendaries = new ArrayList<>();
        for (Fish f : available) {
            if ("Rare".equalsIgnoreCase(f.rarity)) rares.add(f);
            else if ("Legendary".equalsIgnoreCase(f.rarity)) legendaries.add(f);
            else commons.add(f);
        }

        Random rand = new Random();
        for (int i = 0; i < 8; i++) {
            int roll = rand.nextInt(100);
            List<Fish> selectedList = commons;
            if (roll < legWt) {
                selectedList = legendaries.isEmpty() ? (rares.isEmpty() ? commons : rares) : legendaries;
            } else if (roll < legWt + rareWt) {
                selectedList = rares.isEmpty() ? commons : rares;
            }
            if (selectedList == null || selectedList.isEmpty()) selectedList = commons;
            Fish chosen = selectedList.get(rand.nextInt(selectedList.size()));
            nextFishQueue.enqueue(chosen);
        }
    }

    private void startNewCast() {
        if (nextFishQueue.isEmpty()) preloadFishQueue(selectedMap);
        targetFish = nextFishQueue.dequeue();

        // Refill queue if running low
        if (nextFishQueue.size() < 3) {
            List<Fish> av = GameDatabase.mapDatabase.get(selectedMap);
            if (av != null && !av.isEmpty()) {
                int level_cast = getCurrentRodLevel();
                int legWt = (level_cast - 1) * 3;
                int rareWt = 10 + (level_cast - 1) * 2;
                int commonWt = 100 - legWt - rareWt;

                List<Fish> commons = new ArrayList<>();
                List<Fish> rares = new ArrayList<>();
                List<Fish> legendaries = new ArrayList<>();
                for (Fish f : av) {
                    if ("Rare".equalsIgnoreCase(f.rarity)) rares.add(f);
                    else if ("Legendary".equalsIgnoreCase(f.rarity)) legendaries.add(f);
                    else commons.add(f);
                }

                Random rand = new Random();
                int roll = rand.nextInt(100);
                List<Fish> selectedList = commons;
                if (roll < legWt) {
                    selectedList = legendaries.isEmpty() ? (rares.isEmpty() ? commons : rares) : legendaries;
                } else if (roll < legWt + rareWt) {
                    selectedList = rares.isEmpty() ? commons : rares;
                }
                if (selectedList == null || selectedList.isEmpty()) selectedList = commons;
                Fish chosen = selectedList.get(rand.nextInt(selectedList.size()));
                nextFishQueue.enqueue(chosen);
            }
        }

        // Log bait usage to stack
        if (!baitHistory.isEmpty()) baitHistory.push(baitHistory.peek());

        fishWaitTimer  = 0;
        targetWaitTime = new Random().nextInt(250) + 150;
        isBaitBitten   = false;
        bobberPhase    = 0;
    }

    // ================================================================
    //  MINIGAME SETUP
    // ================================================================
    void setupMinigame(Fish fish) {
        switch (fish.rarity) {
            case "Rare":
                fishZoneH        = 65;
                fishZoneMaxSpeed = 2.9f;
                break;
            case "Legendary":
                fishZoneH        = 42;
                fishZoneMaxSpeed = 4.3f;
                break;
            default: // Common
                fishZoneH        = 98;
                fishZoneMaxSpeed = 1.6f;
                break;
        }

        // Apply rod upgrade dampening
        int level = getCurrentRodLevel();
        float rodDampening = 1.0f - (level * 0.02f);
        fishZoneMaxSpeed *= rodDampening;

        // Apply under-matched gear penalty
        int tier = 0;
        if (level >= 16) tier = 3;
        else if (level >= 12) tier = 2;
        else if (level >= 7) tier = 1;

        int reqTier = 0;
        if ("laut".equals(selectedMap)) reqTier = 1; // Laut Lepas requires level 7 (Tier 1)

        if (tier < reqTier) {
            fishZoneH *= 0.70f;
            fishZoneMaxSpeed *= 1.25f;
        }

        fishZoneY        = (MINI_PANEL_H - fishZoneH) / 2f;
        fishZoneVelocity = fishZoneMaxSpeed;
        cursorY          = (MINI_PANEL_H - CURSOR_H) / 2f;
        cursorVelocity   = 0;
        catchProgress    = 0.30f;
    }

    // ================================================================
    //  GAME LOOP
    // ================================================================
    public synchronized void startGameThread() {
        if (gameThread != null) return;
        gameThread = new Thread(this, "ArcaneAngler-GameLoop");
        gameThread.start();
    }

    public synchronized void stopGameThread() {
        Thread runningThread = gameThread;
        gameThread = null;
        if (runningThread != null) runningThread.interrupt();
    }

    void toggleMusic() {
        boolean muted = musicDirector.toggleMuted();
        ambientDirector.setMuted(muted);
        soundEffectManager.setMuted(muted);
        showNotif(muted
                ? "Musik, ambience, dan efek suara dimatikan."
                : "Musik, ambience, dan efek suara dinyalakan.");
    }

    boolean isMusicMuted() {
        return musicDirector.isMuted();
    }

    void playSfx(SoundEffect effect) {
        soundEffectManager.play(effect);
    }

    boolean hasSfxResource(SoundEffect effect) {
        return soundEffectManager.resourceExists(effect);
    }

    void shutdownAudio() {
        musicDirector.close();
        ambientDirector.close();
        soundEffectManager.close();
    }

    public void requestGameFocus() {
        SwingUtilities.invokeLater(() -> {
            requestFocusInWindow();
            requestFocus();
        });
    }

    @Override
    public void run() {
        final long frameNanos = 1_000_000_000L / 60L;
        long nextFrame = System.nanoTime();
        while (Thread.currentThread() == gameThread) {
            musicDirector.update();
            ambientDirector.update();
            if (!isPaused) update();
            soundDirector.update();
            repaint();

            nextFrame += frameNanos;
            long remaining = nextFrame - System.nanoTime();
            if (remaining > 0L) {
                try {
                    long millis = remaining / 1_000_000L;
                    int nanos = (int) (remaining % 1_000_000L);
                    Thread.sleep(millis, nanos);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    break;
                }
            } else if (remaining < -frameNanos * 4L) {
                nextFrame = System.nanoTime();
            }
        }
    }

    // ================================================================
    //  UPDATE
    // ================================================================
    private void update() {
        // Global animations
        bgScroll    -= 0.5;  if (bgScroll    <= -SCREEN_WIDTH) bgScroll    = 0;
        cloudScroll -= 0.30; if (cloudScroll <= -SCREEN_WIDTH) cloudScroll = 0;
        wavePhase   += 0.04;

        // Hitung mundur notifikasi
        if (saveNotifTimer > 0) saveNotifTimer--;

        boolean characterMoving = false;
        switch (currentState) {
            case WALKING:
                characterMoving = PlayerMovementController.update(this);
                break;
            case CASTING:
                castTimer++;
                if (castTimer >= 45) { startNewCast(); currentState = State.WAITING; }
                break;
            case WAITING:
                updateWaiting();
                break;
            case MINIGAME:
                updateMinigame();
                break;
            case POISON_QTE:
                qteTimer++;
                if (qteTimer >= qteMaxTime) {
                    showNotif("Waktu QTE habis. Ikan kembali bergerak normal.");
                    isFishPoisoned = false;
                    setupMinigame(targetFish);
                    currentState = State.MINIGAME;
                }
                break;
            default:
                break;
        }
        CharacterAnimationController.update(this, characterMoving);
    }

    private void updateWaiting() {
        bobberPhase += 0.055;
        if (!isBaitBitten) {
            fishWaitTimer++;
            if (fishWaitTimer >= targetWaitTime) isBaitBitten = true;
        }
    }

    private void updateMinigame() {
        // --- Fish zone movement ---
        fishZoneY += fishZoneVelocity;

        if (fishZoneY <= 0) {
            fishZoneY = 0;
            fishZoneVelocity = Math.abs(fishZoneVelocity) + (float)(Math.random() * 0.4);
        }
        if (fishZoneY + fishZoneH >= MINI_PANEL_H) {
            fishZoneY = MINI_PANEL_H - fishZoneH;
            fishZoneVelocity = -(Math.abs(fishZoneVelocity) + (float)(Math.random() * 0.4));
        }

        float maxSpd = fishZoneMaxSpeed + 1f;
        fishZoneVelocity = Math.max(-maxSpd, Math.min(maxSpd, fishZoneVelocity));

        // Random erratic nudge
        if (Math.random() < 0.025)
            fishZoneVelocity += (float)(Math.random() * fishZoneMaxSpeed * 0.4 - fishZoneMaxSpeed * 0.2);

        // --- Cursor physics ---
        cursorVelocity += spaceHeld ? -0.55f : 0.50f; // float up or gravity down
        cursorVelocity *= 0.90f;                       // damping
        cursorY        += cursorVelocity;
        cursorY = Math.max(0, Math.min(MINI_PANEL_H - CURSOR_H, cursorY));
        if (cursorY <= 0 || cursorY >= MINI_PANEL_H - CURSOR_H) cursorVelocity = 0;

        // --- Progress ---
        boolean inZone = (cursorY + CURSOR_H > fishZoneY) && (cursorY < fishZoneY + fishZoneH);
        float progressDelta = inZone ? 0.0075f : -0.0050f;
        
        // Barbed Hook checks
        if (inZone && (isHookEquipped("barbed_hook") || isHookEquipped("poison_hook"))) {
            progressDelta *= 1.20f; // advanced hooks retain the 20% catch bonus
        }
        
        catchProgress += progressDelta;
        catchProgress  = Math.max(0f, Math.min(1f, catchProgress));

        if (catchProgress >= 1f) {
            // SUCCESS
            Integer count = playerInventoryTable.get(targetFish.name);
            playerInventoryTable.put(targetFish.name, count == null ? 1 : count + 1);
            unlockedFishNamesTable.put(targetFish.name, true);
            totalFishCaught++;
            celebrateAnimTicks = 48;
            showNotif(targetFish.name + " masuk ke inventory.");
            currentState = State.SHOW_FISH;
        } else if (catchProgress <= 0f) {
            // FAIL — ikan kabur, cast lagi
            startNewCast();
            currentState = State.WAITING;
        }
    }

    // ================================================================
    //  PAINT
    // ================================================================
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            int cx = SCREEN_WIDTH / 2;
            int cy = SCREEN_HEIGHT / 2;
            GameRenderer.renderCurrentState(g2, cx, cy, this);
            if (isPaused) GameRenderer.drawPauseMenu(g2, cx, cy, this);
        } finally {
            g2.dispose();
        }
    }

    // Main Menu and Graph Map drawings are delegated to GameRenderer

    // ================================================================
    //  DRAW: WORLD (WALKING / CASTING / WAITING)
    // ================================================================


    // --- Sungai world ---


    // --- Laut world ---


    // --- Boat (hanya selebar layar, bukan WORLD_WIDTH) ---



    // --- Player + fishing line ---


    /** Fallback renderer saat walk frame tidak tersedia */


    // ================================================================
    //  DRAW: HUD
    // ================================================================
    // HUD drawing is delegated to GameRenderer

    // ================================================================
    //  DRAW: MINIGAME
    // ================================================================


    // ================================================================
    //  DRAW: SHOW FISH
    // ================================================================



    // ================================================================
    //  DRAW: ALBUM
    // ================================================================


    // Upgrade Tree and QTE drawings are delegated to GameRenderer

    void startQteMinigame() {
        qteQueue.clear();
        targetQteList.clear();
        qteInputLog = "";
        qteTimer = 0;

        char[] possible = {'W', 'A', 'S', 'D'};
        Random rand = new Random();
        for (int i = 0; i < 5; i++) {
            char c = possible[rand.nextInt(possible.length)];
            qteQueue.enqueue(c);
            targetQteList.add(c);
        }

        currentState = State.POISON_QTE;
    }

    // ================================================================
    //  DRAW: PAUSE MENU
    // ================================================================


    // ================================================================
    //  HELPERS
    // ================================================================



    // Posisi navigasi upgrade





    void openInventory() {
        movingLeft = false;
        movingRight = false;
        inventorySelection = InventoryRenderer.clampSelection(inventorySelection,
                InventoryService.entries(this).size());
        equipmentSelection = InventoryRenderer.clampSelection(equipmentSelection,
                EquipmentService.ownedEntries(this).size());
        pushState(State.INVENTORY);
    }

    void closeOverlayState() {
        movingLeft = false;
        movingRight = false;
        if (!uiStack.isEmpty()) {
            State previous = uiStack.pop();
            if (previous == State.MAIN_MENU) goToMainMenu();
            else currentState = previous;
        } else {
            goToMainMenu();
        }
    }

    void applySaleResult(InventoryService.SaleResult result) {
        if (result == null) return;
        if (result.success) {
            interactionAnimTicks = 28;
            playSfx(SoundEffect.SELL_FISH);
            saveGame();
        } else {
            playSfx(SoundEffect.UI_BACK);
        }
        showNotif(result.message);
        shopInventorySelection = InventoryRenderer.clampSelection(shopInventorySelection,
                InventoryService.entries(this).size());
    }

    public void updateSelectedNodeFromShop() {
        shopPage = Math.max(0, Math.min(shopPage, UpgradeShopCatalog.PAGE_COUNT - 1));
        shopRow = Math.max(0, Math.min(shopRow, UpgradeShopCatalog.maxRowIndex(shopPage)));
        shopCol = UpgradeShopCatalog.clampColumn(shopPage, shopRow, shopCol);

        String nodeId = UpgradeShopCatalog.idAt(shopPage, shopRow, shopCol);
        selectedUpgradeNode = nodeId == null ? null : upgradeTree.findNode(nodeId);
    }



    @Override
    public void keyPressed(KeyEvent event) {
        inputController.keyPressed(event);
    }

    @Override
    public void keyReleased(KeyEvent event) {
        inputController.keyReleased(event);
    }

    @Override public void keyTyped(KeyEvent e) {}
}