package com.ruse.world.content.globalBosses;

import com.ruse.GameSettings;
import com.ruse.model.Position;
import com.ruse.world.World;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.entity.impl.player.Player;

/**
 * Cinderlord Vharn - a custom Levincia world boss.
 *
 * <p>This is a scheduled open-world boss in the same style as
 * {@link DragonKingBoss}. The boss spawns on a fixed cycle in the Emberfall
 * Domain, announces its arrival to the whole world, and is looted through the
 * standard {@code drops.json} pipeline keyed on {@link #NPC_ID}.</p>
 *
 * <p>Combat/loot is entirely data-driven:
 * <ul>
 *   <li>Stats live in {@code data/def/json/npc_definitions.json}.</li>
 *   <li>Loot lives in {@code data/def/json/drops.json}.</li>
 *   <li>The client display name/model is set in the client
 *       {@code MobDefinition} for the same id.</li>
 * </ul>
 * so tuning does not require touching this class.</p>
 */
public final class CinderlordBoss {

    /** The NPC id used for the Cinderlord. Reuses an unused, cache-backed model. */
    public static final int NPC_ID = 1124;

    /** Where the Cinderlord spawns and where ::cinderlord drops players. */
    public static final Position SPAWN_POINT = new Position(2155, 5014, 0);

    /** Ticks between spawn attempts. 2000 ticks is roughly one hour on this cycle rate. */
    private static final int SPAWN_INTERVAL_TICKS = 2000;
    private static final int TOTAL_INTERVAL_TICKS = 2000;

    private static NPC currentBoss = null;

    /** Negative so the first spawn does not require a full cycle to elapse on boot. */
    private static int tick = 0;

    private CinderlordBoss() {
    }

    public static NPC getCurrentBoss() {
        return currentBoss;
    }

    /** Ticked once per world cycle from {@link World#sequence()}. */
    public static void sequence() {
        tick++;

        if (tick % SPAWN_INTERVAL_TICKS != 0) {
            return;
        }

        // Never stack a second instance if one is already alive.
        if (World.npcIsRegistered(NPC_ID)) {
            return;
        }

        spawn();
    }

    private static void spawn() {
        NPC npc = new NPC(NPC_ID, SPAWN_POINT);
        currentBoss = npc;
        World.register(npc);

        final String message = "The @red@Cinderlord Vharn@bla@ has risen in the Emberfall Domain! Teleport with @red@::cinderlord@bla@";

        for (Player player : World.getPlayers()) {
            if (player == null) {
                continue;
            }
            player.getPacketSender().sendBroadCastMessage(message, 100);
        }

        if (!GameSettings.LOCALHOST) {
            World.sendBroadcastMessage(message);
        }
    }

    /** Invoked from the NPC death task when the Cinderlord is killed. */
    public static void onDeath(NPC npc) {
        currentBoss = null;

        final String message = "The @red@Cinderlord Vharn@bla@ has been slain!";
        for (Player player : World.getPlayers()) {
            if (player == null) {
                continue;
            }
            player.getPacketSender().sendBroadCastMessage(message, 100);
        }
        if (!GameSettings.LOCALHOST) {
            World.sendBroadcastMessage(message);
        }
    }

    /** Human-readable countdown to the next spawn, used by hints/interfaces. */
    public static String timeLeft() {
        int ticks = TOTAL_INTERVAL_TICKS - (tick % TOTAL_INTERVAL_TICKS);
        long seconds = (long) ticks * 2L; // approximate: one cycle is ~1.8-2s
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;

        if (World.npcIsRegistered(NPC_ID)) {
            return "Alive";
        }
        if (tick < 0) {
            return "Soon";
        }
        return String.format("%dh %dm", hours, minutes);
    }

    /** Convenience used by commands to resolve a safe landing tile near the boss. */
    public static Position landingPosition() {
        return new Position(SPAWN_POINT.getX(), SPAWN_POINT.getY() - 3, SPAWN_POINT.getZ());
    }
}
