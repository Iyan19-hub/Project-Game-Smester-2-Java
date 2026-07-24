/**
 * Centralized upgrade-shop layout.
 * Keeping the IDs here makes the grid easy to reorder without duplicating logic.
 */
final class UpgradeShopCatalog {
    static final int COLUMNS = 5;
    static final int ROWS = 2;
    static final int ITEMS_PER_PAGE = COLUMNS * ROWS;
    static final int PAGE_COUNT = 2;

    private static final String[] IDS = {
            // Page 1
            "rod_2", "rod_3", "rod_4", "rod_5", "rod_7",
            "rod_8", "rod_9", "rod_10", "rod_11", "rod_12",

            // Page 2: remaining rods and all three custom hooks
            "rod_13", "rod_14", "rod_15", "rod_16", "basic_hook",
            "barbed_hook", "poison_hook", null, null, null
    };

    private UpgradeShopCatalog() {
    }

    static String idAt(int page, int row, int column) {
        if (page < 0 || page >= PAGE_COUNT || row < 0 || row >= ROWS
                || column < 0 || column >= COLUMNS) {
            return null;
        }
        int index = page * ITEMS_PER_PAGE + row * COLUMNS + column;
        return index < IDS.length ? IDS[index] : null;
    }

    static int itemCountOnPage(int page) {
        if (page < 0 || page >= PAGE_COUNT) {
            return 0;
        }
        int start = page * ITEMS_PER_PAGE;
        int end = Math.min(IDS.length, start + ITEMS_PER_PAGE);
        int count = 0;
        for (int i = start; i < end; i++) {
            if (IDS[i] != null) {
                count++;
            }
        }
        return count;
    }

    static int rowItemCount(int page, int row) {
        int total = itemCountOnPage(page);
        if (row < 0 || row >= ROWS || total <= 0) {
            return 0;
        }
        if (total <= COLUMNS) {
            return row == 0 ? total : 0;
        }
        return row == 0 ? COLUMNS : total - COLUMNS;
    }

    static int maxRowIndex(int page) {
        return rowItemCount(page, 1) > 0 ? 1 : 0;
    }

    static boolean isValidPosition(int page, int row, int col) {
        return idAt(page, row, col) != null;
    }

    static int clampColumn(int page, int row, int preferredCol) {
        int count = rowItemCount(page, row);
        if (count <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(preferredCol, count - 1));
    }
}
