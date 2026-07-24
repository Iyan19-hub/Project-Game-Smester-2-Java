import java.io.*;
import java.util.*;

/**
 * SaveManager — mengelola penyimpanan dan pemuatan data game ke/dari file.
 *
 * Format file: plain-text key=value (Java Properties)
 * Lokasi file: save_data.dat di direktori kerja program (project root)
 *
 * Data yang disimpan:
 *  - Inventory ikan (nama + jumlah tiap jenis)
 *  - Album ikan yang sudah pernah ditangkap
 *  - Peta terakhir yang dipilih
 *  - Posisi X player di peta terakhir
 *  - Total ikan yang pernah ditangkap (statistik)
 */
public class SaveManager {

    // Coba beberapa lokasi save file agar work baik dari IntelliJ maupun run langsung
    private static final String[] SAVE_PATHS = {
        "save_data.dat",
        "../save_data.dat",
        System.getProperty("user.dir") + File.separator + "save_data.dat"
    };

    // ================================================================
    //  INNER CLASS: GameSaveData — wadah semua data yang disimpan
    // ================================================================
    public static class GameSaveData {
        /** Nama-nama ikan di inventory (boleh duplikat, urutan sesuai tangkapan) */
        public List<String>  inventoryFishNames = new ArrayList<>();
        /** Set nama ikan yang pernah ditangkap untuk album */
        public Set<String>   unlockedFishNames  = new HashSet<>();
        /** Map terakhir: "danau" atau "laut" — kosong jika belum pernah main */
        public String        lastMap            = "";
        /** Posisi X player di map terakhir (-1 = pakai default tengah jembatan) */
        public int           lastPlayerX        = -1;
        /** Total semua ikan yang pernah ditangkap (statistik lifetime) */
        public int           totalFishCaught    = 0;
        /** Total ikan yang sudah dijual melalui toko */
        public int           totalFishSold      = 0;
        /** Gold balance untuk upgrade */
        public int           gold               = 0;
        /** Daftar ID upgrade yang dibeli */
        public List<String>  purchasedUpgrades  = new ArrayList<>();
        /** Joran yang sedang dipasang. Kosong berarti migrasi dari save lama. */
        public String        equippedRodId      = "";
        /** Mata kail yang sedang dipasang. Kosong berarti migrasi dari save lama. */
        public String        equippedHookId     = "";

        public boolean hasSaveData() {
            return !inventoryFishNames.isEmpty() || !unlockedFishNames.isEmpty()
                    || totalFishCaught > 0 || totalFishSold > 0 || gold > 0 || !purchasedUpgrades.isEmpty();
        }
    }

    // ================================================================
    //  SAVE
    // ================================================================
    /**
     * Simpan data game ke file save.
     * @param data  objek GameSaveData berisi semua state yang ingin disimpan
     * @return true jika berhasil, false jika gagal
     */
    public static boolean save(GameSaveData data) {
        Properties props = new Properties();

        // --- Inventory: simpan sebagai CSV nama ikan ---
        props.setProperty("inventory", String.join(",", data.inventoryFishNames));

        // --- Album: simpan sebagai CSV nama ikan yang unlocked ---
        props.setProperty("album", String.join(",", data.unlockedFishNames));

        // --- Map & posisi ---
        props.setProperty("lastMap",      data.lastMap);
        props.setProperty("lastPlayerX",  String.valueOf(data.lastPlayerX));
        props.setProperty("totalCaught",  String.valueOf(data.totalFishCaught));
        props.setProperty("totalSold",    String.valueOf(data.totalFishSold));
        props.setProperty("gold",         String.valueOf(data.gold));
        props.setProperty("upgrades",     String.join(",", data.purchasedUpgrades));
        props.setProperty("equippedRod",  data.equippedRodId == null ? "" : data.equippedRodId);
        props.setProperty("equippedHook", data.equippedHookId == null ? "" : data.equippedHookId);

        // Coba simpan ke tiap kandidat path
        for (String path : SAVE_PATHS) {
            try (FileOutputStream fos = new FileOutputStream(path);
                 OutputStreamWriter writer = new OutputStreamWriter(fos, "UTF-8")) {
                props.store(writer, "Project Mancing - Save Data");
                System.out.println("[SaveManager] Tersimpan di: " + new File(path).getAbsolutePath());
                return true;
            } catch (Exception e) {
                System.out.println("[SaveManager] Gagal simpan ke " + path + ": " + e.getMessage());
            }
        }
        return false;
    }

    // ================================================================
    //  LOAD
    // ================================================================
    /**
     * Muat data game dari file save.
     * @return GameSaveData dengan data dari file, atau objek kosong jika file tidak ada
     */
    public static GameSaveData load() {
        GameSaveData data = new GameSaveData();

        Properties props = null;

        // Coba baca dari tiap kandidat path
        for (String path : SAVE_PATHS) {
            File f = new File(path);
            if (f.exists()) {
                try (FileInputStream fis = new FileInputStream(f);
                     InputStreamReader reader = new InputStreamReader(fis, "UTF-8")) {
                    props = new Properties();
                    props.load(reader);
                    System.out.println("[SaveManager] Dimuat dari: " + f.getAbsolutePath());
                    break;
                } catch (Exception e) {
                    System.out.println("[SaveManager] Gagal baca " + path + ": " + e.getMessage());
                    props = null;
                }
            }
        }

        if (props == null) {
            System.out.println("[SaveManager] Tidak ada file save — mulai baru.");
            return data; // kembalikan data kosong
        }

        // --- Parse inventory ---
        String invRaw = props.getProperty("inventory", "").trim();
        if (!invRaw.isEmpty()) {
            for (String name : invRaw.split(",")) {
                String trimmed = name.trim();
                if (!trimmed.isEmpty()) data.inventoryFishNames.add(trimmed);
            }
        }

        // --- Parse album ---
        String albumRaw = props.getProperty("album", "").trim();
        if (!albumRaw.isEmpty()) {
            for (String name : albumRaw.split(",")) {
                String trimmed = name.trim();
                if (!trimmed.isEmpty()) data.unlockedFishNames.add(trimmed);
            }
        }

        // --- Parse map & posisi ---
        data.lastMap     = props.getProperty("lastMap",     "").trim();
        data.lastPlayerX = parseInt(props.getProperty("lastPlayerX", "-1"), -1);
        data.totalFishCaught = parseInt(props.getProperty("totalCaught", "0"), 0);
        data.totalFishSold = parseInt(props.getProperty("totalSold", "0"), 0);
        data.gold        = parseInt(props.getProperty("gold", "0"), 0);

        // --- Parse upgrades ---
        String upgradesRaw = props.getProperty("upgrades", "").trim();
        if (!upgradesRaw.isEmpty()) {
            for (String up : upgradesRaw.split(",")) {
                String trimmed = up.trim();
                if (!trimmed.isEmpty()) data.purchasedUpgrades.add(trimmed);
            }
        }
        data.equippedRodId = props.getProperty("equippedRod", "").trim();
        data.equippedHookId = props.getProperty("equippedHook", "").trim();

        System.out.println("[SaveManager] Load sukses: "
            + data.inventoryFishNames.size() + " ikan di inventory, "
            + data.unlockedFishNames.size()  + " ikan di album, "
            + data.gold + " gold, "
            + data.purchasedUpgrades.size() + " upgrades.");
        return data;
    }

    // ================================================================
    //  HAPUS SAVE (untuk fitur New Game jika dibutuhkan)
    // ================================================================
    public static boolean deleteSave() {
        for (String path : SAVE_PATHS) {
            File f = new File(path);
            if (f.exists()) {
                boolean ok = f.delete();
                System.out.println("[SaveManager] Hapus save " + path + ": " + (ok ? "OK" : "GAGAL"));
                if (ok) return true;
            }
        }
        return false;
    }

    // ================================================================
    //  UTILITY
    // ================================================================
    private static int parseInt(String s, int defaultVal) {
        try { return Integer.parseInt(s.trim()); }
        catch (Exception e) { return defaultVal; }
    }
}
