import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Owns the equipment catalogue and the active rod/hook loadout. */
final class EquipmentService {
    enum Type { ROD, HOOK }

    static final class Entry {
        final String id;
        final String name;
        final String description;
        final Type type;
        final int rodLevel;

        Entry(String id, String name, String description, Type type, int rodLevel) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.type = type;
            this.rodLevel = rodLevel;
        }

        boolean isEquipped(GamePanel panel) {
            return type == Type.ROD
                    ? id.equals(panel.equippedRodId)
                    : id.equals(panel.equippedHookId);
        }
    }

    private static final int[] ROD_LEVELS = {1, 2, 3, 4, 5, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16};

    private EquipmentService() {}

    static List<Entry> ownedEntries(GamePanel panel) {
        if (panel == null) return Collections.emptyList();
        List<Entry> entries = new ArrayList<>();

        for (int level : ROD_LEVELS) {
            String id = "rod_" + level;
            UpgradeTree.UpgradeNode node = panel.upgradeTree.findNode(id);
            if (level == 1 || (node != null && node.purchased)) {
                String name = node != null ? node.name : "Pancingan Awal";
                String description = node != null ? node.description
                        : "Joran dasar yang tersedia sejak awal permainan.";
                entries.add(new Entry(id, name, description, Type.ROD, level));
            }
        }

        entries.add(new Entry("basic_hook", "Kail Super I",
                "Kail awal yang stabil dan siap digunakan sejak awal permainan.", Type.HOOK, -1));
        addOwnedHook(entries, panel, "barbed_hook");
        addOwnedHook(entries, panel, "poison_hook");
        return entries;
    }

    static List<Entry> ownedRods(GamePanel panel) {
        List<Entry> result = new ArrayList<>();
        for (Entry entry : ownedEntries(panel)) if (entry.type == Type.ROD) result.add(entry);
        return result;
    }

    static List<Entry> ownedHooks(GamePanel panel) {
        List<Entry> result = new ArrayList<>();
        for (Entry entry : ownedEntries(panel)) if (entry.type == Type.HOOK) result.add(entry);
        return result;
    }

    static boolean equip(GamePanel panel, String equipmentId) {
        Entry entry = findOwned(panel, equipmentId);
        if (entry == null) return false;
        if (entry.type == Type.ROD) panel.equippedRodId = entry.id;
        else panel.equippedHookId = entry.id;
        return true;
    }

    static void autoEquipPurchased(GamePanel panel, String equipmentId) {
        if (equipmentId == null) return;
        if (equipmentId.startsWith("rod_") || "barbed_hook".equals(equipmentId)
                || "poison_hook".equals(equipmentId)) {
            equip(panel, equipmentId);
        }
    }

    static void normalizeLoadout(GamePanel panel) {
        if (findOwned(panel, panel.equippedRodId) == null) {
            List<Entry> rods = ownedRods(panel);
            panel.equippedRodId = rods.isEmpty() ? "rod_1" : rods.get(rods.size() - 1).id;
        }
        if (findOwned(panel, panel.equippedHookId) == null) {
            List<Entry> hooks = ownedHooks(panel);
            panel.equippedHookId = hooks.isEmpty() ? "basic_hook" : hooks.get(hooks.size() - 1).id;
        }
    }

    static Entry findOwned(GamePanel panel, String equipmentId) {
        if (equipmentId == null || equipmentId.isBlank()) return null;
        for (Entry entry : ownedEntries(panel)) {
            if (entry.id.equals(equipmentId)) return entry;
        }
        return null;
    }

    static int currentRodLevel(GamePanel panel) {
        Entry entry = findOwned(panel, panel.equippedRodId);
        if (entry != null && entry.type == Type.ROD && entry.rodLevel > 0) return entry.rodLevel;
        return 1;
    }

    static boolean isHookEquipped(GamePanel panel, String hookId) {
        return hookId != null && hookId.equals(panel.equippedHookId);
    }

    static String equippedRodName(GamePanel panel) {
        Entry entry = findOwned(panel, panel.equippedRodId);
        return entry == null ? "Pancingan Awal" : entry.name;
    }

    static String equippedHookName(GamePanel panel) {
        Entry entry = findOwned(panel, panel.equippedHookId);
        return entry == null ? "Kail Super I" : entry.name;
    }

    private static void addOwnedHook(List<Entry> entries, GamePanel panel, String id) {
        UpgradeTree.UpgradeNode node = panel.upgradeTree.findNode(id);
        if (node != null && node.purchased) {
            entries.add(new Entry(node.id, node.name, node.description, Type.HOOK, -1));
        }
    }
}
