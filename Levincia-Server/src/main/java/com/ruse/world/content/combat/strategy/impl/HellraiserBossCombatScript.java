package com.ruse.world.content.combat.strategy.impl;

import com.ruse.model.Position;

/** Hellraiser alternates close physical attacks with its marked earthquake. */
public class HellraiserBossCombatScript extends TelegraphedBoss {
    public static final int EARTHQUAKE = 187;
    public static Position foodloc = new Position(2864, 2864, 0);

    public HellraiserBossCombatScript() {
        super(1741, 1201, 1176, "Hellfire quake", true);
    }
}
