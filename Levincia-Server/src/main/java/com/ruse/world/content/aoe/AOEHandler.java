package com.ruse.world.content.aoe;

import com.ruse.model.CombatIcon;
import com.ruse.model.Hit;
import com.ruse.model.Hitmask;
import com.ruse.model.Locations.Location;
import com.ruse.model.Position;
import com.ruse.model.Skill;
import com.ruse.world.clip.region.RegionClipping;
import com.ruse.world.content.AutoCastSpell;
import com.ruse.world.content.Kraken;
import com.ruse.world.content.combat.CombatBuilder;
import com.ruse.world.content.combat.CombatFactory;
import com.ruse.world.content.combat.CombatType;
import com.ruse.world.content.combat.magic.CombatAncientSpell;
import com.ruse.world.content.combat.strategy.CombatStrategy;
import com.ruse.world.content.combat.strategy.impl.DefaultMagicCombatStrategy;
import com.ruse.world.content.combat.strategy.impl.DefaultMeleeCombatStrategy;
import com.ruse.world.content.combat.strategy.impl.DefaultRangedCombatStrategy;
import com.ruse.world.entity.impl.Character;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.entity.impl.player.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Applies one bounded, PvE-only splash per successful player combat container. */
public final class AOEHandler {

    private AOEHandler() {
    }

    /**
     * Copy the primary attack's rolled damage onto eligible NPCs. Credit actual
     * secondary HP lost before death processing and return it for combat XP.
     * Never queue another CombatHit: that would repeat ammo, specials and AoE.
     */
    public static int handleAttack(Player attacker, NPC primary, int weaponId, int damage,
                                   CombatType type, CombatAncientSpell ancientSpell) {
        if (!AOESystem.isEnabled() || damage <= 0 || weaponId == AOESystem.DEATH_TOUCH_DART
                || !attacker.isRegistered() || attacker.isDying() || attacker.isTeleporting()
                || !primary.isRegistered() || isProtected(primary)
                || protectedLocation(attacker.getLocation())
                || attacker.getRegionInstance() != null || attacker.getMapInstance() != null
                || attacker.getLocation() != primary.getLocation()
                || attacker.getPosition().getZ() != primary.getPosition().getZ()) {
            return 0;
        }

        CombatIcon icon;
        switch (type) {
            case MELEE:
                icon = CombatIcon.MELEE;
                break;
            case RANGED:
                icon = CombatIcon.RANGED;
                break;
            case MAGIC:
                icon = CombatIcon.MAGIC;
                break;
            default:
                return 0;
        }

        // Existing barrage/burst spells keep their native radius/effects in multi.
        // They are handled here too, so a staff doesn't trigger two splash passes.
        int nativeRadius = type == CombatType.MAGIC && ancientSpell != null && Location.inMulti(primary)
                ? AOESystem.clampRadius(ancientSpell.spellRadius()) : 0;
        int radius = Math.max(AOESystem.getSingleton().radiusForWeapon(weaponId), nativeRadius);
        if (radius == 0) {
            return 0;
        }

        Position center = primary.getPosition().copy();
        List<NPC> candidates = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        seen.add(primary.getIndex());
        for (NPC npc : attacker.getLocalNpcs()) {
            if (npc != null && npc != primary && seen.add(npc.getIndex())
                    && canSplash(attacker, primary, npc, center, radius)) {
                candidates.add(npc);
            }
        }
        // Nearest NPCs first; a stable tie-breaker makes the cap predictable.
        candidates.sort(Comparator.comparingInt((NPC npc) -> distance(center, npc.getPosition()))
                .thenComparingInt(NPC::getIndex));

        int remaining = AOESystem.maxSecondaryTargets(radius);
        long totalDamage = 0;
        for (NPC npc : candidates) {
            if (remaining == 0) {
                break;
            }
            // Recheck, in case a previous hit changed an encounter's state.
            if (!canSplash(attacker, primary, npc, center, radius)) {
                continue;
            }
            int dealt = Math.min(damage, npc.getConstitution());
            CombatBuilder combat = npc.getCombatBuilder();
            // Credit before dealDamage can schedule the death task.
            combat.addDamage(attacker, dealt);
            combat.setLastAttacker(attacker);
            npc.getLastCombat().reset();
            npc.dealDamage(new Hit(dealt, Hitmask.RED, icon));
            totalDamage += dealt;
            remaining--;

            if (nativeRadius > 0 && center.isWithinDistance(npc.getPosition(), nativeRadius)
                    && Location.inMulti(npc) && AutoCastSpell.getAutoCastSpell(attacker) == null) {
                ancientSpell.endGraphic().ifPresent(npc::performGraphic);
                ancientSpell.spellEffect(attacker, npc, dealt);
            }

            if (npc.getConstitution() > 0 && !npc.isDying() && !combat.isAttacking()) {
                combat.attack(attacker);
            }
        }
        return (int) Math.min(Integer.MAX_VALUE, totalDamage);
    }

    private static boolean canSplash(Player attacker, NPC primary, NPC npc, Position center, int radius) {
        if (npc == primary || npc.getConstitution() <= 0 || npc.isDying() || !npc.isRegistered()
                || isProtected(npc) || npc.getLocation() != primary.getLocation()
                || !center.isWithinDistance(npc.getPosition(), radius)
                || !attacker.getPosition().isWithinDistance(npc.getPosition())
                || npc.getDefinition().getSlayerLevel() > attacker.getSkillManager().getMaxLevel(Skill.SLAYER)) {
            return false;
        }

        // CombatFactory.checkHook has target-specific unlock gates and mutates
        // the active combat session on failure. Never call it on a splash target.
        // Progression-locked enemies can only be splashed by a legal primary
        // attack on the same NPC ID. Scripted enemies also require the same ID.
        if (npc.getId() != primary.getId()) {
            CombatStrategy strategy = npc.determineStrategy();
            if (requiresSameType(npc.getId()) || !(strategy instanceof DefaultMeleeCombatStrategy
                    || strategy instanceof DefaultMagicCombatStrategy
                    || strategy instanceof DefaultRangedCombatStrategy)) {
                return false;
            }
        }

        CombatBuilder combat = npc.getCombatBuilder();
        Character last = combat.getLastAttacker();
        if (!(Location.inMulti(attacker) && Location.inMulti(npc)) && !npc.getDefinition().isMulti()
                && ((last != null && last != attacker && combat.isBeingAttacked())
                    || (combat.isAttacking() && combat.getVictim() != attacker))) {
            return false;
        }
        return attacker.getControllerManager().canAttack(npc)
                && attacker.getControllerManager().canHit(npc)
                && RegionClipping.canProjectileAttack(attacker, npc)
                && RegionClipping.canProjectileAttack(primary, npc);
    }

    private static int distance(Position a, Position b) {
        return Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getY() - b.getY()));
    }

    private static boolean isProtected(NPC npc) {
        if (npc.getDefinition() == null || !npc.getDefinition().isAttackable() || !npc.isAttackable()
                || npc.isSummoningNpc() || npc.getSpawnedFor() != null
                || npc.getRegionInstance() != null || npc.getMapInstance() != null
                || npc.getClass() != NPC.class || npc.getDefinition().boss
                || Kraken.isWhirpool(npc) || CombatFactory.npcsDeathDartDontWork(npc)) {
            return true;
        }
        // NPCs with mechanics, event limitations or invulnerability checks.
        switch (npc.getId()) {
            case 3: case 9019: case 9020: case 12810: case 4677: case 2001:
            case 2891: case 2896: case 9128: case 130: case 4291:
            case 6715: case 6716: case 6701: case 6725: case 6691:
            case 9897: case 9899: case 8028: case 8022:
            case 13447: case 13451: case 13452: case 13453: case 13454:
            case 0: // Vault of War's special avatar ID
                return true;
            default:
                return false;
        }
    }

    private static boolean requiresSameType(int id) {
        switch (id) {
            // Progression and access checks in CombatFactory.checkHook.
            case 9767: case 277: case 1914: case 2359: case 9116: case 9117:
            case 9118: case 1614: case 603: case 12843: case 53: case 220:
            case 13635: case 8008: case 3308: case 3117: case 201: case 202:
            case 203: case 8010: case 9807: case 7134: case 9885: case 823:
                return true;
            default:
                return false;
        }
    }

    private static boolean protectedLocation(Location location) {
        if (location == null) {
            return true;
        }
        switch (location) {
            case INSTANCE1: case INSTANCE2: case CUSTOM_RAIDS: case CUSTOM_RAIDS_LOBBY:
            case DUNGEONEERING: case DUNGEONEERING_ROOM: case HALLS_OF_VALOR:
            case VAULT_OF_WAR: case UNKNOWN_MINIGAME: case PEST_CONTROL_GAME:
            case KEEPERS_OF_LIGHT_GAME: case FIGHT_PITS: case DUEL_ARENA:
            case SOULWARS: case INVADING_GAME: case FREE_FOR_ALL_ARENA:
            case GODWARS_DUNGEON: case BARROWS:
                return true;
            default:
                return false;
        }
    }
}
