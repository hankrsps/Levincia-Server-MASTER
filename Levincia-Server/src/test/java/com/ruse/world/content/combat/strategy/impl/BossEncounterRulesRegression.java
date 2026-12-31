package com.ruse.world.content.combat.strategy.impl;

public final class BossEncounterRulesRegression {
    private static void require(boolean condition) {
        if (!condition) throw new AssertionError("Boss phase regression");
    }

    public static void main(String[] args) {
        require(BossEncounterRules.phase(100, 100) == 1);
        require(BossEncounterRules.phase(71, 100) == 1);
        require(BossEncounterRules.phase(70, 100) == 2);
        require(BossEncounterRules.phase(31, 100) == 2);
        require(BossEncounterRules.phase(30, 100) == 3);
        require(BossEncounterRules.phase(0, 100) == 3);
        require(BossEncounterRules.phase(Integer.MAX_VALUE, Integer.MAX_VALUE) == 1);
        require(BossEncounterRules.phase(1, 0) == 1);
        require(BossEncounterRules.warningTicks(1) > BossEncounterRules.warningTicks(3));
        require(BossEncounterRules.radius(1) < BossEncounterRules.radius(3));
        require(BossEncounterRules.specialChance(1) < BossEncounterRules.specialChance(2));
        require(BossEncounterRules.specialChance(2) < BossEncounterRules.specialChance(3));
        System.out.println("BossEncounterRulesRegression PASS");
    }
}
