package com.ruse.world.content.progressionzone;

import java.util.Arrays;

/** Pure state rules, independent of NPC definitions and networking. */
public final class ProgressionState {
    private ProgressionState() {}

    public static int[] normalizeKills(int[] saved, boolean[] complete, int[] goals) {
        int[] counts = saved == null ? new int[goals.length]
                : saved.length == goals.length ? saved : Arrays.copyOf(saved, goals.length);
        for (int i = 0; i < goals.length; i++) {
            if (goals[i] <= 0) throw new IllegalArgumentException("Invalid progression goal");
            counts[i] = complete[i] ? goals[i] : Math.max(0, Math.min(counts[i], goals[i]));
        }
        return counts;
    }

    public static boolean[] normalizeCompleted(boolean[] saved, int length) {
        return saved == null ? new boolean[length]
                : saved.length == length ? saved : Arrays.copyOf(saved, length);
    }

    /** Completion flags are authoritative, including flags from legacy saves. */
    public static int firstIncomplete(boolean[] complete) {
        for (int i = 0; i < complete.length; i++) {
            if (!complete[i]) return i;
        }
        return -1;
    }

    /** Record only a currently unlocked phase, cap even on a double kill. */
    public static boolean recordKill(int[] counts, boolean[] complete, int[] goals,
                                     int phase, int credit) {
        if (phase < 0 || phase >= goals.length || credit <= 0
                || phase != firstIncomplete(complete)) return false;
        counts[phase] = (int) Math.min((long) goals[phase],
                Math.max(0L, (long) counts[phase]) + credit);
        return counts[phase] >= goals[phase];
    }

    public static int percent(int amount, int target) {
        if (target <= 0) return 0;
        return (int) (100L * Math.max(0, Math.min(amount, target)) / target);
    }
}
