package com.ruse.world.content.expeditions;

import java.util.Locale;

/** Pure, deterministic weekly route definitions. No spawn, teleport or reward side effects. */
public final class ExpeditionRules {
    public static final long DAY_MS = 86_400_000L;
    public static final long WEEK_MS = 7 * DAY_MS;
    public static final int STAGES = 3;

    private ExpeditionRules() {}

    // Every listed target has a natural world spawn, an attackable definition,
    // and an existing normal teleport entry near a spawn in Levincia's server data.
    public enum Target {
        EMBER(9838, "Ember Giant", "Ember Giant"),
        GORGON(1718, "Tree Gorgon", "Tree Gorgon"),
        SHADOW(12843, "Shadow Hunter", "Fractite demon / Shadow"),
        RADITZ(449, "Raditz", "Raditz"),
        TOLROKOTH(6430, "Tolrokoth", "Tolrokoth / Crystal queen"),
        ENRAGED(2949, "Enraged Guardian", "Enraged Guardian"),
        HOUND(9839, "Mutated Hound", "Mutated Hound"),
        VALDIS(205, "Elite Valdis", "Elite Valdis"),
        AVATAR(4540, "Collosal Avatar", "Collosal Avatar / Mega avatar");

        public final int npcId;
        public final String label;
        public final String teleportLabel;
        Target(int npcId, String label, String teleportLabel) {
            this.npcId = npcId;
            this.label = label;
            this.teleportLabel = teleportLabel;
        }
    }

    public enum Tier {
        SCOUT(10, 2, Target.EMBER, Target.GORGON, Target.SHADOW),
        VANGUARD(5, 4, Target.RADITZ, Target.TOLROKOTH, Target.ENRAGED),
        LEGEND(3, 6, Target.HOUND, Target.VALDIS, Target.AVATAR);

        public final int killsPerStage;
        public final int bonusBossPoints;
        private final Target[] targets;
        Tier(int killsPerStage, int bonusBossPoints, Target... targets) {
            this.killsPerStage = killsPerStage;
            this.bonusBossPoints = bonusBossPoints;
            this.targets = targets;
        }
        public String displayName() {
            String lower = name().toLowerCase(Locale.ROOT);
            return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
        }
        public static Tier parse(String text) {
            try { return valueOf(text.trim().toUpperCase(Locale.ROOT)); }
            catch (RuntimeException e) { return null; }
        }
    }

    /** Monday 00:00 UTC to the following Monday, independent of server local time. */
    public static long weekOf(long millis) {
        return Math.floorDiv(Math.floorDiv(millis, DAY_MS) + 3, 7);
    }

    public static int rotation(long week) {
        return Math.floorMod(week, 3);
    }

    public static Target target(Tier tier, long week, int stage) {
        if (tier == null || stage < 0 || stage >= STAGES) throw new IllegalArgumentException("Invalid route stage");
        return tier.targets[(stage + rotation(week)) % STAGES];
    }

    public static int recordIndex(Tier tier, long week) {
        return tier.ordinal() * STAGES + rotation(week);
    }

    public static Target findTarget(String query) {
        if (query == null || query.trim().isEmpty()) return null;
        String q = query.trim().toLowerCase(Locale.ROOT);
        Target partial = null;
        for (Target t : Target.values()) {
            if (q.equals(Integer.toString(t.npcId)) || q.equals(t.label.toLowerCase(Locale.ROOT))) return t;
            if (t.label.toLowerCase(Locale.ROOT).contains(q)) {
                if (partial != null) return null; // require unambiguous lookup
                partial = t;
            }
        }
        return partial;
    }

    public static String rank(int completions) {
        if (completions >= 20) return "Meridian Legend";
        if (completions >= 10) return "Guild Warden";
        if (completions >= 5) return "Pathfinder";
        if (completions >= 1) return "Explorer";
        return "Recruit";
    }
}
