package com.ruse.world.content.aoe;

import com.ruse.model.CombatIcon;
import com.ruse.model.Hit;
import com.ruse.model.Hitmask;
import com.ruse.model.Locations;
import com.ruse.util.RandomUtility;
import com.ruse.world.clip.region.RegionClipping;
import com.ruse.world.content.Kraken;
import com.ruse.world.content.combat.strategy.impl.Nex;
import com.ruse.world.content.combat.NpcMaxHitLimit;
import com.ruse.world.content.combat.CombatType;
import com.ruse.world.entity.impl.Character;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.entity.impl.player.Player;

/** PvE splash damage; bounded and derived from the resolved primary hit. */
public class AOEHandler {
    private static final int MAX_SECONDARY_TARGETS = 12;

    // Primary-only targets with kill quotas, quest gates, or encounter scripts.
    private static boolean requiresDirectAttack(NPC npc) {
        switch (npc.getId()) {
            case 3: case 4677: case 2001: case 2891: case 3779:
            case 8013: case 9128: case 13479: case 9897: case 9899:
                return true;
            default:
                return Nex.nexMob(npc.getId()) || Kraken.isWhirpool(npc);
        }
    }

    public static void handleAttack(Character attacker, Character victim, int primaryDamage,
                                    int radius, CombatIcon combatIcon, CombatType type) {
        if (!(attacker instanceof Player) || !(victim instanceof NPC) || primaryDamage <= 0
                || radius <= 0 || !Locations.Location.inMulti(attacker)
                || !Locations.Location.inMulti(victim)) return;
        Player player = (Player) attacker;
        NPC primary = (NPC) victim;
        if (player.getEquipment().contains(22006) || requiresDirectAttack(primary)
                || primary.getPosition().getZ() != player.getPosition().getZ()) return;

        int affected = 0;
        for (NPC next : player.getLocalNpcs()) {
            if (affected >= MAX_SECONDARY_TARGETS) break;
            // Same monster type prevents splash from bypassing another monster's progression gates.
            if (next == null || next == primary || next.getId() != primary.getId()
                    || !next.isRegistered() || next.isDying() || next.getConstitution() <= 0
                    || next.isSummoningNpc() || !next.isAttackable() || !next.getDefinition().isAttackable()
                    || (next.getSpawnedFor() != null && next.getSpawnedFor() != player)
                    || next.getLocation() != primary.getLocation()
                    || !Locations.Location.inMulti(next)
                    || !next.getPosition().isWithinDistance(primary.getPosition(), radius)
                    || !RegionClipping.canProjectileAttack(player, next)) continue;

            // Do not recalculate Maxhits: it can trigger charge, perk and combat effects.
            int proposed = primaryDamage / RandomUtility.inclusiveRandom(1, 5);
            int damage = Math.min(next.getConstitution(), (int) NpcMaxHitLimit.limit(next, proposed, type));
            if (damage <= 0) continue;
            next.getCombatBuilder().addDamage(player, damage);
            next.dealDamage(new Hit(damage, Hitmask.RED, combatIcon));
            if (next.getConstitution() > 0 && !next.isDying()) next.getCombatBuilder().attack(player);
            affected++;
        }
    }
}
