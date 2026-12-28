package com.ruse.world.content.ascendant;
/** Optional starter loot tier gate. Non-progress gear and all existing roll denominators unchanged. */
public final class ProgressionLootPolicy {
    private ProgressionLootPolicy() {}
    public static boolean allowed(int npc,int item) {
        if (npc<9001 || npc>9006) return true;
        int minPhase;
        switch(item) {
            case 22577: case 22578: case 22579: minPhase=1; break;
            case 22585: case 22586: case 22587: minPhase=3; break;
            case 22593: case 22594: case 22595: minPhase=4; break;
            case 22601: case 22602: case 22603: minPhase=5; break;
            default:return true;
        }
        return npc-9000>=minPhase;
    }
}
