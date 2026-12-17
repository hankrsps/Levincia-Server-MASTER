package com.ruse.world.content.raids.meridian;

/** Coordinates of the original generated 64x64 source region, not a stock raid arena. */
public final class MeridianMapLayout {
    public static final int REGION_ID = 28000;
    public static final int SOURCE_X = (REGION_ID >>> 8) * 64;
    public static final int SOURCE_Y = (REGION_ID & 255) * 64;
    public static final int ENTRY_X = 31, ENTRY_Y = 6;
    public static final int VAULT_X = 31, VAULT_Y = 58;
    public static final int POLARITY_CENTER_X = 49;
    public static final int VAULT_TICKS = 25;
    private static final int[][] ENTRY = {{14,16},{49,16},{31,38}};
    private static final int[][] BOSS = {{14,23},{49,23},{31,46}};
    private MeridianMapLayout() {}

    public static int entryX(int stage) { check(stage); return ENTRY[stage - 1][0]; }
    public static int entryY(int stage) { check(stage); return ENTRY[stage - 1][1]; }
    public static int bossX(int stage) { check(stage); return BOSS[stage - 1][0]; }
    public static int bossY(int stage) { check(stage); return BOSS[stage - 1][1]; }

    private static void check(int stage) {
        if (stage < 1 || stage > 3) throw new IllegalArgumentException("Invalid Meridian encounter");
    }
}
