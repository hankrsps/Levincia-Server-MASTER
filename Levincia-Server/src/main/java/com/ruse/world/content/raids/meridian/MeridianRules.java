package com.ruse.world.content.raids.meridian;

import java.util.Locale;

/** Pure, testable balancing and encounter rules for the Shattered Meridian. */
public final class MeridianRules {
    private MeridianRules() {}

    public static final int MAX_PARTY = 5;
    public static final int STAGES = 3;
    public static final int MAX_TICKS = 3500; // 35 minutes at 600ms/tick
    public static final int WARNING_TICKS = 5;

    public enum Difficulty {
        NORMAL(100, 25, 22, 3),
        ELITE(155, 35, 18, 6),
        NIGHTMARE(220, 45, 14, 10);

        private final int healthPercent, damagePercent, interval, rewardPoints;

        Difficulty(int healthPercent, int damagePercent, int interval, int rewardPoints) {
            this.healthPercent = healthPercent;
            this.damagePercent = damagePercent;
            this.interval = interval;
            this.rewardPoints = rewardPoints;
        }

        public int interval() { return interval; }
        public int points() { return rewardPoints; }

        public static Difficulty parse(String input) {
            return valueOf(input.toUpperCase(Locale.ROOT));
        }
    }

    public static int bossHp(int stage, int size, Difficulty difficulty) {
        if (stage < 1 || stage > STAGES || size < 1 || size > MAX_PARTY)
            throw new IllegalArgumentException("Invalid stage or party size");
        int base = new int[] {75_000, 125_000, 200_000}[stage - 1];
        return (int)((long) base * (100 + (size - 1) * 70) * difficulty.healthPercent / 10_000);
    }

    public static int hazardDamage(int maxHp, Difficulty difficulty, boolean enraged) {
        if (maxHp <= 0) return 0;
        int percent = difficulty.damagePercent + (enraged ? 10 : 0);
        return (int)Math.max(1, (long)maxHp * percent / 100);
    }

    /** A marked fracture is dodged by leaving the original square by 2 tiles. */
    public static boolean fractureHits(int markX, int markY, int x, int y) {
        return Math.max(Math.abs(markX - x), Math.abs(markY - y)) < 2;
    }

    /** The boundary itself is unsafe; cross fully into the named safe half. */
    public static boolean polarityHits(int centerX, int x, boolean eastSafe) {
        return eastSafe ? x <= centerX : x >= centerX;
    }

    public static boolean collapseHits(int bossX, int bossY, int x, int y) {
        return Math.max(Math.abs(bossX - x), Math.abs(bossY - y)) <= 3;
    }

    public static boolean rewardEligible(int stageMask) {
        return (stageMask & ((1 << STAGES) - 1)) == ((1 << STAGES) - 1);
    }

    public static int contributionThreshold(int bossHp) {
        return Math.max(1, bossHp / 100);
    }
}
