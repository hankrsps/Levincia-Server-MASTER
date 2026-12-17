package com.ruse.world.content.arenas;

/** Pure encounter rules, independent of world/client state. */
public final class ArenaRules {
    private ArenaRules() {}
    public static final long MINUTE = 60_000L, DAY = 24 * 60 * MINUTE;
    public static final long RUN_LIMIT = 60 * MINUTE, INVASION_INTERVAL = 90 * MINUTE;
    public static final long LOBBY_TIME = MINUTE, INVASION_LIMIT = 20 * MINUTE;
    public static final long INTERMISSION = 8_000L;
    public static final int DUNGEON_CAP = 5, INVASION_CAP = 4;
    public static final int MAX_SOLO = 12, MAX_GROUP = 16, MAX_WAVE = 1000;
    public static final int[] VALID_IDS = {1614, 9838, 1718, 603, 8018, 13635, 9839, 205, 4540};
    private static final int[] TRASH = {1614, 9838, 1718, 603, 8018};
    private static final int[] CHAMPIONS = {13635, 9839, 205, 4540};

    public static boolean milestone(int wave) { return wave > 0 && wave % 5 == 0; }
    public static int count(int wave) {
        checkWave(wave); return milestone(wave) ? 1 : 2 + Math.min(4, (wave - 1) / 5);
    }
    public static int dungeonNpc(int wave, int slot) {
        checkWave(wave);
        if (slot < 0 || slot >= count(wave)) throw new IllegalArgumentException("Invalid slot");
        return milestone(wave) ? CHAMPIONS[(wave / 5 - 1) % CHAMPIONS.length]
                : TRASH[(wave - 1 + slot) % TRASH.length];
    }
    /** Health scales independently of the shared definition, and stays safely in int range. */
    public static int dungeonHp(int wave, int baseHp) {
        checkWave(wave);
        long base = milestone(wave) ? Math.max(20_000, Math.min(100_000, baseHp))
                                    : Math.max(1_000, Math.min(15_000, baseHp));
        return (int)Math.min(2_000_000L, base * (100L + 15L * (wave - 1)) / 100);
    }
    public static int invasionCount(int phase) {
        if (phase == 1) return 4; if (phase == 2) return 6; if (phase == 3) return 1;
        throw new IllegalArgumentException("Invalid phase");
    }
    public static int invasionNpc(int phase, int slot) {
        if (slot < 0 || slot >= invasionCount(phase)) throw new IllegalArgumentException("Invalid slot");
        return phase == 3 ? 4540 : phase == 2 ? (slot % 2 == 0 ? 8018 : 13635)
                : (slot % 2 == 0 ? 1718 : 9838);
    }
    public static int invasionHp(int phase, int participants) {
        if (phase < 1 || phase > 3) throw new IllegalArgumentException("Invalid phase");
        int n = Math.max(1, Math.min(MAX_GROUP, participants));
        return (phase == 3 ? 180_000 : phase == 2 ? 15_000 : 8_000) * (n + 1) / 2;
    }
    public static int qualifyingDamage(int maxHp) { return Math.max(1, (maxHp + 49) / 50); }
    private static void checkWave(int wave) {
        if (wave < 1 || wave > MAX_WAVE) throw new IllegalArgumentException("Invalid wave");
    }
}
