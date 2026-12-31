package com.ruse.world.content.economy;

import java.util.concurrent.ThreadLocalRandom;

/** Optional initial tuning, kept separate from always-on integrity fixes. */
public final class EconomyRules {
    public static final int MAX_BATCH = 100;
    private static final boolean BALANCED = Boolean.getBoolean("levincia.economy.balanced");

    private EconomyRules() {}

    public static int upgradeCost(int tier, int base) {
        if (!BALANCED) return base;
        return balancedUpgradeCost(tier, base);
    }

    // Only the standard gear recipe prices, not aura or other special prices.
    static int balancedUpgradeCost(int tier, int base) {
        if (tier == 1 && base == 125) return 500;
        if (tier == 2 && base == 250) return 1000;
        if (tier == 3 && base == 500) return 2000;
        if (tier == 4 && base == 4200) return 6000;
        if (tier == 5 && base == 5000) return 10000;
        if (tier == 6 && base == 35000) return 50000;
        return base;
    }

    public static int[] dropCount(int[] npcIds, int itemId, int chance, int[] count) {
        return BALANCED ? balancedDropCount(npcIds, itemId, chance, count) : count;
    }

    // Exact matches only: never alter a different NPC, currency, rarity or modified table.
    static int[] balancedDropCount(int[] npcIds, int itemId, int chance, int[] count) {
        if (npcIds == null || npcIds.length != 1 || count == null || count.length != 1 || chance != 1)
            return count;
        if (npcIds[0] == 9318) {
            if (itemId == 12855 && count[0] == 50000) return new int[]{35000};
            if (itemId == 5022 && count[0] == 12000) return new int[]{10000};
        }
        if (npcIds[0] == 9319) {
            if (itemId == 12855 && count[0] == 100000) return new int[]{70000};
            if (itemId == 5022 && count[0] == 25000) return new int[]{20000};
        }
        return count;
    }

    /** Token-shop quantity, using division before multiplication to avoid overflow. */
    public static int affordableQuantity(int requested, int stock, int tokens, long unitPrice) {
        if (requested <= 0 || stock <= 0 || tokens <= 0 || unitPrice <= 0) return 0;
        return (int) Math.min(Math.min(requested, stock), tokens / unitPrice);
    }

    public static double chance(double percentage) {
        return Math.max(0.0, Math.min(100.0, percentage));
    }

    public static boolean succeeds(double percentage) {
        return ThreadLocalRandom.current().nextDouble(100.0) < chance(percentage);
    }

    public static int minimumLevel(int tier) {
        switch (tier) {
            case 1: return 1;
            case 2: return 15;
            case 3: return 35;
            case 4: return 55;
            case 5: return 80;
            case 6: return 90;
            default: return Integer.MAX_VALUE;
        }
    }
}
