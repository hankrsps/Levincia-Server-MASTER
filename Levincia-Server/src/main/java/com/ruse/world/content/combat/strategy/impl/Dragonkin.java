package com.ruse.world.content.combat.strategy.impl;

import com.ruse.engine.task.Task;
import com.ruse.engine.task.TaskManager;
import com.ruse.model.Animation;
import com.ruse.model.Graphic;
import com.ruse.model.GraphicHeight;
import com.ruse.model.Position;
import com.ruse.model.projectile.Projectile;
import com.ruse.world.clip.region.RegionClipping;
import com.ruse.world.content.combat.CombatContainer;
import com.ruse.world.content.combat.CombatType;
import com.ruse.world.content.combat.HitQueue;
import com.ruse.world.content.combat.strategy.CombatStrategy;
import com.ruse.world.content.raids.elders.TelosRaid;
import com.ruse.world.content.raids.elders.TelosRaidParty;
import com.ruse.world.entity.impl.Character;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.entity.impl.player.Player;

/** Dragonkin's summon is scoped to its own Elder Gods raid party. */
public class Dragonkin implements CombatStrategy {
    public static final int MINION_NPCID = 9897;

    private static boolean eligible(NPC npc, Player target, TelosRaidParty party) {
        return party != null && party.hasEnteredRaids() && party.getPlayers().contains(target)
                && target.getTelosRaidsParty() == party && party.getHeight() == npc.getPosition().getZ()
                && TelegraphedBoss.validTarget(npc, target, 25);
    }

    @Override
    public boolean canAttack(Character entity, Character victim) {
        if (!(entity instanceof NPC) || !(victim instanceof Player)) return false;
        Player player = (Player) victim;
        return eligible((NPC) entity, player, player.getTelosRaidsParty());
    }

    @Override
    public CombatContainer attack(Character entity, Character victim) {
        return null;
    }

    @Override
    public boolean customContainerAttack(Character attacker, Character target) {
        if (!canAttack(attacker, target)) return true;
        NPC npc = (NPC) attacker;
        Player player = (Player) target;
        TelosRaidParty party = player.getTelosRaidsParty();
        if (npc.isChargingAttack()) return true;

        npc.setChargingAttack(true);
        npc.getMovementQueue().reset().setLockMovement(true);
        TaskManager.submit(new Task(1, npc, false) {
            private int ticks;

            private void finish() {
                npc.setChargingAttack(false);
                npc.getMovementQueue().setLockMovement(false);
                stop();
            }

            @Override
            public void execute() {
                if (!eligible(npc, player, party) || npc.getCombatBuilder().getVictim() != player) {
                    finish();
                    return;
                }
                try {
                    if (ticks == 0) {
                        player.getMovementQueue().freeze(5);
                        player.performGraphic(new Graphic(369, GraphicHeight.LOW));
                        npc.forceChat("Freeze!");
                        npc.performAnimation(new Animation(711));
                        new HitQueue.CombatHit(npc.getCombatBuilder(),
                                new CombatContainer(npc, player, 1, 0, CombatType.MAGIC, true)).handleAttack();
                    } else if (ticks == 1 || ticks == 4 || ticks == 5) {
                        npc.performGraphic(new Graphic(2281, GraphicHeight.LOW));
                        npc.performAnimation(new Animation(451));
                    }
                    if (ticks == 18 && party.claimDragonkinMinions()) {
                        npc.forceChat("I call upon you, minions!");
                        spawnMinions(npc, party);
                    }
                    if (ticks == 20) npc.performAnimation(new Animation(451));
                    if (ticks == 23) new Projectile(npc, player, 2001, 44, 3, 43, 31, 0).sendProjectile();
                    if (ticks == 24) {
                        player.performGraphic(new Graphic(2004));
                        finish();
                    }
                    ticks++;
                } catch (RuntimeException error) {
                    finish();
                    throw error;
                }
            }
        });
        return true;
    }

    private static void spawnMinions(NPC boss, TelosRaidParty party) {
        Position centre = boss.getPosition().copy();
        int spawned = 0;
        for (int radius = 2; radius <= 4 && spawned < 3; radius++) {
            for (int dx = -radius; dx <= radius && spawned < 3; dx++) {
                for (int dy = -radius; dy <= radius && spawned < 3; dy++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != radius) continue;
                    int x = centre.getX() + dx;
                    int y = centre.getY() + dy;
                    if (RegionClipping.getClipping(x, y, centre.getZ()) != 0) continue;
                    TelosRaid.spawnNpc(party, new NPC(MINION_NPCID, new Position(x, y, centre.getZ())));
                    spawned++;
                }
            }
        }
    }

    @Override
    public int attackDelay(Character entity) {
        return entity.getAttackSpeed();
    }

    @Override
    public int attackDistance(Character entity) {
        return 5;
    }

    @Override
    public CombatType getCombatType() {
        return CombatType.MIXED;
    }
}
