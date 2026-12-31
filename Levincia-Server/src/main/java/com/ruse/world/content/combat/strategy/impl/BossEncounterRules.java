package com.ruse.world.content.combat.strategy.impl;

/** Stateless health phase calculations, safe when strategies are shared by multiple NPCs. */
final class BossEncounterRules {
    private BossEncounterRules() {}

    static int phase(int health, int maximum) {
        if (maximum <= 0) return 1;
        long percent = 100L * Math.max(0, health);
        if (percent <= 30L * maximum) return 3;
        if (percent <= 70L * maximum) return 2;
        return 1;
    }

    static int warningTicks(int phase) {
        return phase == 1 ? 4 : 3;
    }

    static int radius(int phase) {
        return phase == 1 ? 0 : 1;
    }

    static int specialChance(int phase) {
        return phase == 1 ? 35 : phase == 2 ? 50 : 70;
    }
}
