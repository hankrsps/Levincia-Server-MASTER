package com.ruse.world.content.combat.strategy.impl;

import com.ruse.engine.task.Task;
import com.ruse.engine.task.TaskManager;
import com.ruse.model.Animation;
import com.ruse.model.CombatIcon;
import com.ruse.model.Graphic;
import com.ruse.model.GraphicHeight;
import com.ruse.model.Hit;
import com.ruse.model.Hitmask;
import com.ruse.model.Position;
import com.ruse.util.Misc;
import com.ruse.world.clip.region.RegionClipping;
import com.ruse.world.content.combat.CombatContainer;
import com.ruse.world.content.combat.CombatType;
import com.ruse.world.content.combat.strategy.CombatStrategy;
import com.ruse.world.content.raids.shadows.NecromancerRaidParty;
import com.ruse.world.entity.impl.Character;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.entity.impl.player.Player;

import java.util.LinkedHashSet;
import java.util.Set;

/** Raid-only mechanics: dodge marked fire zones and keep moving away from a chasing flame. */
public class NecromancerBoss implements CombatStrategy {
    @Override
    public boolean canAttack(Character entity, Character victim) {
        if (!(entity instanceof NPC) || !(victim instanceof Player)) return false;
        NPC npc = (NPC) entity;
        Player player = (Player) victim;
        return eligible(npc, player, player.getShadowRaidsParty());
    }

    private static boolean eligible(NPC npc, Player player, NecromancerRaidParty party) {
        return party != null && party.hasEnteredRaids() && party.getPlayers().contains(player)
                && party.getHeight() == npc.getPosition().getZ()
                && player.getShadowRaidsParty() == party && TelegraphedBoss.validTarget(npc, player, 25);
    }

    @Override
    public CombatContainer attack(Character entity, Character victim) {
        return null;
    }

    @Override
    public boolean customContainerAttack(Character entity, Character victim) {
        if (!canAttack(entity, victim)) return true;
        NPC npc = (NPC) entity;
        Player player = (Player) victim;
        if (npc.isChargingAttack()) return true;
        int phase = BossEncounterRules.phase(npc.getConstitution(), npc.getDefaultConstitution());
        int roll = Misc.SECURE_RANDOM.nextInt(100);
        if (roll < (phase == 1 ? 20 : phase == 2 ? 35 : 45)) {
            randomFire(npc, player);
        } else if (roll < (phase == 1 ? 40 : phase == 2 ? 60 : 75)) {
            chasingFlame(npc, player, phase);
        } else {
            BaseAttacks.magicAttack(npc, player);
        }
        return true;
    }

    @Override
    public int attackDelay(Character entity) {
        return 2;
    }

    @Override
    public int attackDistance(Character entity) {
        return 25;
    }

    @Override
    public CombatType getCombatType() {
        return CombatType.MAGIC;
    }

    private static Position randomTile(int height) {
        // Bounded attempts; an obstructed or unavailable map cannot recurse forever.
        for (int tries = 0; tries < 40; tries++) {
            int x = 1816 + Misc.getRandom(14);
            int y = 4250 + Misc.getRandom(10);
            if (RegionClipping.getClipping(x, y, height) == 0) return new Position(x, y, height);
        }
        return null;
    }

    public static void randomFire(NPC npc, Player player) {
        NecromancerRaidParty party = player.getShadowRaidsParty();
        if (!eligible(npc, player, party) || npc.isChargingAttack()) return;
        int phase = BossEncounterRules.phase(npc.getConstitution(), npc.getDefaultConstitution());
        Set<Position> marked = new LinkedHashSet<>();
        int count = phase == 1 ? 12 : phase == 2 ? 16 : 20;
        for (int i = 0; i < count; i++) {
            Position tile = randomTile(party.getHeight());
            if (tile != null) marked.add(tile);
        }
        if (marked.isEmpty()) {
            BaseAttacks.magicAttack(npc, player);
            return;
        }
        npc.setChargingAttack(true);
        npc.performAnimation(new Animation(npc.getDefinition().getAttackAnimation()));
        int delay = phase == 3 ? 2 : 3;
        for (Player member : party.getPlayers()) {
            if (!eligible(npc, member, party)) continue;
            member.sendMessage("@red@Necromancer marks the floor. Move away from the flames!");
            for (Position tile : marked) {
                member.getPacketSender().sendGlobalGraphic(new Graphic(281), tile);
            }
        }
        TaskManager.submit(new Task(delay, npc, false) {
            @Override
            protected void execute() {
                try {
                    for (Player member : party.getPlayers()) {
                        if (!eligible(npc, member, party)) continue;
                        if (marked.contains(member.getPosition())) {
                            member.dealDamage(new Hit(Misc.random(250, 600), Hitmask.DARK_PURPLE, CombatIcon.NONE));
                        }
                    }
                } finally {
                    npc.setChargingAttack(false);
                    stop();
                }
            }
        });
    }

    private static void chasingFlame(NPC npc, Player player, int phase) {
        NecromancerRaidParty party = player.getShadowRaidsParty();
        npc.setChargingAttack(true);
        npc.forceChat("The dead are watching!");
        player.sendMessage("@red@A flame follows you. Keep moving away from the marked tiles!");
        final int duration = phase == 3 ? 12 : 8;
        TaskManager.submit(new Task(1, npc, false) {
            private Position marked = player.getPosition().copy();
            private int tick;

            @Override
            protected void execute() {
                if (!eligible(npc, player, party) || tick >= duration) {
                    npc.setChargingAttack(false);
                    stop();
                    return;
                }
                // The previous tick's warning is the only damaging tile. No stackable invisible trails.
                if (tick > 0) {
                    for (Player member : party.getPlayers()) {
                        if (eligible(npc, member, party) && marked.sameAs(member.getPosition())) {
                            member.dealDamage(new Hit(30 + Misc.getRandom(30), Hitmask.RED, CombatIcon.BLOCK));
                        }
                    }
                }
                marked = player.getPosition().copy();
                for (Player member : party.getPlayers()) {
                    if (eligible(npc, member, party)) {
                        member.getPacketSender().sendGlobalGraphic(new Graphic(197, GraphicHeight.LOW), marked);
                    }
                }
                tick++;
            }
        });
    }
}
