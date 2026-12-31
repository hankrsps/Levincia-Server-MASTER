package com.ruse.world.content.combat.strategy.impl;

import com.ruse.engine.task.Task;
import com.ruse.engine.task.TaskManager;
import com.ruse.model.Animation;
import com.ruse.model.Graphic;
import com.ruse.model.Position;
import com.ruse.model.projectile.Projectile;
import com.ruse.util.Misc;
import com.ruse.world.content.combat.CombatContainer;
import com.ruse.world.content.combat.CombatType;
import com.ruse.world.content.combat.HitQueue;
import com.ruse.world.content.combat.strategy.CombatStrategy;
import com.ruse.world.entity.impl.Character;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.entity.impl.player.Player;

/** Reusable, single-target, dodgeable special with phase-dependent warning and area. */
abstract class TelegraphedBoss implements CombatStrategy {
    private final int projectile, warningGraphic, impactGraphic;
    private final String attackName;
    private final boolean meleeNormal;

    TelegraphedBoss(int projectile, int warningGraphic, int impactGraphic, String attackName, boolean meleeNormal) {
        this.projectile = projectile;
        this.warningGraphic = warningGraphic;
        this.impactGraphic = impactGraphic;
        this.attackName = attackName;
        this.meleeNormal = meleeNormal;
    }

    static boolean validTarget(NPC npc, Character victim, int distance) {
        return npc != null && npc.isRegistered() && !npc.isDying() && npc.getConstitution() > 0
                && victim instanceof Player && victim.isRegistered() && victim.getConstitution() > 0
                && !victim.isTeleporting()
                && npc.getPosition().isWithinDistance(victim.getPosition(), distance + Math.max(0, npc.getSize() - 1));
    }

    @Override
    public boolean canAttack(Character entity, Character victim) {
        return entity instanceof NPC && validTarget((NPC) entity, victim, attackDistance(entity));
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
        if (Misc.SECURE_RANDOM.nextInt(100) >= BossEncounterRules.specialChance(phase)) {
            boolean melee = meleeNormal && npc.getPosition().isWithinDistance(player.getPosition(), npc.getSize());
            npc.performAnimation(new Animation(melee ? 407 : npc.getDefinition().getAttackAnimation()));
            if (!melee) new Projectile(npc, player, projectile, 44, 3, 43, 43, 0).sendProjectile();
            // One ordinary hit: avoid stacking immediate melee attacks with a delayed special.
            npc.getCombatBuilder().setContainer(new CombatContainer(npc, player, 1, melee ? 0 : 2,
                    melee ? CombatType.MELEE : CombatType.MAGIC, true));
            return true;
        }

        final Position marked = player.getPosition().copy();
        final int radius = BossEncounterRules.radius(phase);
        final int delay = BossEncounterRules.warningTicks(phase);
        npc.setChargingAttack(true).getCombatBuilder().setAttackTimer(delay + 2);
        npc.performAnimation(new Animation(npc.getDefinition().getAttackAnimation()));
        npc.forceChat(attackName + "!");
        player.sendMessage("@red@" + attackName + " (phase " + phase + ")! "
                + (radius == 0 ? "Move off the marked tile." : "Move at least two tiles from the marked centre."));
        mark(player, marked, radius, warningGraphic);

        TaskManager.submit(new Task(delay, npc, false) {
            @Override
            protected void execute() {
                try {
                    if (!validTarget(npc, player, attackDistance(npc) + 3)
                            || npc.getCombatBuilder().getVictim() != player) return;
                    mark(player, marked, radius, impactGraphic);
                    npc.performAnimation(new Animation(406));
                    if (marked.isWithinDistance(player.getPosition(), radius)) {
                        new HitQueue.CombatHit(npc.getCombatBuilder(),
                                new CombatContainer(npc, player, phase == 3 ? 2 : 1, 0, CombatType.MAGIC, true))
                                .handleAttack();
                    } else {
                        player.sendMessage("@gre@You evaded " + attackName + ".");
                    }
                } finally {
                    npc.setChargingAttack(false);
                    stop();
                }
            }
        });
        return true;
    }

    private static void mark(Player player, Position marked, int radius, int graphic) {
        // Only the warned target can be hit by this special.
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                player.getPacketSender().sendGlobalGraphic(new Graphic(graphic),
                        new Position(marked.getX() + x, marked.getY() + y, marked.getZ()));
            }
        }
    }

    @Override
    public int attackDelay(Character entity) {
        return entity.getAttackSpeed();
    }

    @Override
    public int attackDistance(Character entity) {
        return 4;
    }

    @Override
    public CombatType getCombatType() {
        return CombatType.MIXED;
    }
}
