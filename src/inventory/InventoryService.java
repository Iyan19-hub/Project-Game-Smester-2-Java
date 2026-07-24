import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Domain service for inventory queries and fish-sale transactions. */
final class InventoryService {
    private InventoryService() {}

    static final class InventoryEntry {
        final Fish fish;
        final int count;

        InventoryEntry(Fish fish, int count) {
            this.fish = fish;
            this.count = count;
        }

        int totalValue() {
            return Math.max(0, count) * Math.max(0, fish.price);
        }
    }

    static final class SaleResult {
        final boolean success;
        final String fishName;
        final int quantity;
        final int revenue;
        final String message;

        private SaleResult(boolean success, String fishName, int quantity, int revenue, String message) {
            this.success = success;
            this.fishName = fishName;
            this.quantity = quantity;
            this.revenue = revenue;
            this.message = message;
        }

        static SaleResult failure(String message) {
            return new SaleResult(false, "", 0, 0, message);
        }

        static SaleResult success(String fishName, int quantity, int revenue) {
            return new SaleResult(true, fishName, quantity, revenue,
                    "Terjual " + quantity + "x " + fishName + " — Rp " + String.format("%,d", revenue));
        }
    }

    static List<InventoryEntry> entries(GamePanel panel) {
        Map<String, Fish> orderedFish = new LinkedHashMap<>();
        for (List<Fish> fishList : GameDatabase.mapDatabase.values()) {
            for (Fish fish : fishList) orderedFish.putIfAbsent(fish.name, fish);
        }

        List<InventoryEntry> result = new ArrayList<>();
        for (Map.Entry<String, Fish> entry : orderedFish.entrySet()) {
            Integer count = panel.playerInventoryTable.get(entry.getKey());
            if (count != null && count > 0) {
                result.add(new InventoryEntry(entry.getValue(), count));
            }
        }
        return result;
    }

    static int totalCount(GamePanel panel) {
        int total = 0;
        for (MyHashTable.Entry<String, Integer> entry : panel.playerInventoryTable.entrySet()) {
            if (entry.value != null && entry.value > 0) total += entry.value;
        }
        return total;
    }

    static int totalValue(GamePanel panel) {
        int total = 0;
        for (InventoryEntry entry : entries(panel)) total += entry.totalValue();
        return total;
    }

    static SaleResult sellOne(GamePanel panel, String fishName) {
        return sell(panel, fishName, 1);
    }

    static SaleResult sellAllOfType(GamePanel panel, String fishName) {
        Integer count = panel.playerInventoryTable.get(fishName);
        if (count == null || count <= 0) return SaleResult.failure("Ikan tersebut tidak ada di inventory.");
        return sell(panel, fishName, count);
    }

    static SaleResult sellAll(GamePanel panel) {
        List<InventoryEntry> entries = entries(panel);
        if (entries.isEmpty()) return SaleResult.failure("Inventory ikan masih kosong.");

        int totalQuantity = 0;
        int totalRevenue = 0;
        for (InventoryEntry entry : entries) {
            totalQuantity += entry.count;
            totalRevenue += entry.totalValue();
        }
        panel.playerInventoryTable.clear();
        panel.gold += totalRevenue;
        panel.totalFishSold += totalQuantity;
        return SaleResult.success("seluruh inventory", totalQuantity, totalRevenue);
    }

    private static SaleResult sell(GamePanel panel, String fishName, int requestedQuantity) {
        if (fishName == null || fishName.isBlank() || requestedQuantity <= 0) {
            return SaleResult.failure("Transaksi tidak valid.");
        }

        Fish fish = GameDatabase.findFishByName(fishName);
        Integer currentCount = panel.playerInventoryTable.get(fishName);
        if (fish == null || currentCount == null || currentCount <= 0) {
            return SaleResult.failure("Ikan tersebut tidak ada di inventory.");
        }

        int quantity = Math.min(requestedQuantity, currentCount);
        int remaining = currentCount - quantity;
        if (remaining <= 0) panel.playerInventoryTable.remove(fishName);
        else panel.playerInventoryTable.put(fishName, remaining);

        int revenue = quantity * Math.max(0, fish.price);
        panel.gold += revenue;
        panel.totalFishSold += quantity;
        return SaleResult.success(fish.name, quantity, revenue);
    }
}
