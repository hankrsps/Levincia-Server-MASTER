package com.ruse.world.content.arenas;

import com.ruse.GameSettings;
import com.ruse.model.Position;
import com.ruse.model.definitions.NpcDefinition;
import com.ruse.world.World;
import com.ruse.world.content.PlayerPunishment;
import com.ruse.world.content.transportation.TeleportHandler;
import com.ruse.world.content.transportation.TeleportType;
import com.ruse.world.entity.impl.mini.MiniPlayer;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.entity.impl.player.Player;
import java.util.*;
import java.util.logging.*;
import static com.ruse.world.content.arenas.ArenaRules.*;

/** Main-world tick and command bridge. All arena lifecycle operations serialized. */
public final class ArenaService {
    private static final Logger LOG = Logger.getLogger(ArenaService.class.getName());
    // Trial content deliberately opt-in on the test branch until real map and balance tests pass.
    private static final boolean ENABLED = Boolean.getBoolean("levincia.arenas.enabled");
    private static final boolean AUTO = Boolean.parseBoolean(System.getProperty("levincia.invasions.auto", "true"));
    private static final List<ChallengeArena> solo = new ArrayList<>();
    private static ChallengeArena invasion;
    private static long nextInvasion, nextTick;
    private ArenaService() {}

    public static synchronized boolean command(Player p, String raw) {
        String[] tokens = raw.trim().toLowerCase(Locale.ROOT).split("\\s+");
        boolean dungeon = tokens[0].equals("endless");
        if (!dungeon && !tokens[0].equals("invasion")) return false;
        if (p.aonBoxItem > 0) { p.sendMessage("Please resolve your gamble before using this command."); return true; }
        if (p instanceof MiniPlayer || p.isBot()) return true;
        if (!ENABLED) { p.sendMessage("Endless Dungeon and World Invasion are in testing. Staff must enable them."); return true; }
        long now = System.currentTimeMillis();
        String action = tokens.length > 1 ? tokens[1] : "status";
        ChallengeArena current = p.getMapInstance() instanceof ChallengeArena ? (ChallengeArena)p.getMapInstance() : null;
        if ("leave".equals(action)) {
            if (current != null && current.invasion != dungeon) current.leave(p);
            else p.sendMessage("You are not in that arena.");
        } else if ("records".equals(action)) {
            ArenaLedger ledger = p.getArenaLedger();
            p.sendMessage("Arena records: highest wave " + ledger.bestWave() + " | invasion victories " + ledger.invasions());
            p.sendMessage("Today's bonus points left: dungeon " + ledger.dungeonRemaining(now) + ", invasion " + ledger.invasionRemaining(now) + ".");
            if (ledger.blocked()) p.sendMessage("Arena ledger needs staff review.");
        } else if (dungeon && action.equals("start")) {
            if (!entryAllowed(p)) return true;
            if (solo.size() >= MAX_SOLO) { p.sendMessage("All dungeon copies are occupied. Try again later."); return true; }
            ChallengeArena arena = open(p, now);
            if (arena != null) {
                solo.add(arena);
                try {
                    TeleportHandler.cancelCurrentActions(p);
                    if (!arena.add(p)) arena.finish("Dungeon entry failed.");
                    else p.sendMessage("@blu@The Endless Dungeon begins in 8 seconds. Every fifth wave is a champion.");
                } catch (RuntimeException e) { arena.finish("Dungeon entry failed."); LOG.log(Level.WARNING,"Dungeon entry",e); }
            }
        } else if (!dungeon && action.equals("start")) {
            if (!p.getRights().OwnerDeveloperOnly()) { p.sendMessage("Only administrators may start an invasion early."); return true; }
            if (invasion != null) { p.sendMessage("An invasion is already open."); return true; }
            startInvasion(now);
        } else if (!dungeon && action.equals("join")) {
            if (invasion == null || !invasion.canJoin(now)) { p.sendMessage("No invasion recruitment is open right now."); return true; }
            if (!entryAllowed(p)) return true;
            try {
                TeleportHandler.cancelCurrentActions(p);
                if (invasion.add(p)) p.sendMessage("@blu@You joined the defenders. " + invasion.status(now));
                else p.sendMessage("The invasion is full or already started.");
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Invasion entry error", e);
                p.sendMessage("Invasion entry failed. Contact staff.");
            }
        } else if (dungeon) {
            p.sendMessage(current != null && !current.invasion ? current.status(now) :
                    "Endless Dungeon: ::endless start from home. Every fifth wave awards a bonus (5 points/day).");
            p.sendMessage("::endless records | ::endless leave. Death or leaving ends a solo run.");
        } else {
            p.sendMessage(invasion != null ? invasion.status(now) :
                    AUTO ? "Next automatic invasion in about " + Math.max(0, (nextInvasion - now + MINUTE - 1) / MINUTE) + " min."
                    : "Automatic invasions disabled. An administrator can start one.");
            p.sendMessage("::invasion join during recruitment | ::invasion leave | ::invasion records.");
            p.sendMessage("Contribute at least 2% of the final boss's HP to qualify for a bonus; daily cap 4 points.");
        }
        return true;
    }

    private static boolean entryAllowed(Player p) {
        Position home = GameSettings.DEFAULT_POSITION;
        if (!p.isRegistered() || p.isDying() || p.isTeleporting() || p.getConstitution() <= 0
                || p.getMovementQueue().isLockMovement() || p.getCombatBuilder().isBeingAttacked()
                || p.getCombatBuilder().isAttacking() || p.getMapInstance() != null || p.getRegionInstance() != null
                || p.getMiniPManager().getMiniPlayer() != null || p.getCannon() != null
                || p.getSummoning().getFamiliar() != null || p.isSupremeTbed(true)
                || PlayerPunishment.Jail.isJailed(p.getUsername()) || p.getPosition().getZ() != home.getZ()
                || !p.getPosition().isWithinDistance(home, 15)
                || !TeleportHandler.checkReqs(p, home) || !p.getControllerManager().processTeleport(TeleportType.NORMAL, home)) {
            p.sendMessage("Enter from home while alive, out of combat, with no active familiar, cannon or miniplayer.");
            return false;
        }
        return true;
    }
    private static ChallengeArena open(Player owner, long now) {
        if (!VaultContent.ready(owner == null)) {
            if (owner != null) owner.sendMessage("The new arena map or mob pack is not installed on this staging server.");
            LOG.warning("Vault staging check failed; arena not opened."); return null;
        }
        for (int id : VALID_IDS) {
            NpcDefinition d = NpcDefinition.forId(id);
            if (d == null || !d.isAttackable() || d.getHitpoints() <= 0) {
                if (owner != null) owner.sendMessage("Arena NPC data is incomplete. Contact staff.");
                LOG.warning("Missing arena NPC definition: " + id); return null;
            }
        }
        ChallengeArena arena = new ChallengeArena(owner, now);
        try {
            arena.initialise();
            return arena;
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Arena map initialization failed.", e);
            // Avoid invoking InstanceManager.remove on an unallocated map.
            if (arena.getMap() != null) {
                try { arena.destroy(); } catch (RuntimeException cleanup) { LOG.log(Level.WARNING,"Arena cleanup failed",cleanup); }
            }
            if (owner != null) owner.sendMessage("No arena map is available. Try again later.");
            return null;
        }
    }
    private static void startInvasion(long now) {
        nextInvasion = now + INVASION_INTERVAL;
        invasion = open(null, now);
        if (invasion != null) World.sendMessage("@blu@[World Invasion] " + (VaultContent.MOBS?"The Ochre Wyrm":"The Rift Colossus") + " approaches! ::invasion join from home in the next 60 seconds.");
    }

    public static synchronized void tick() {
        if (!ENABLED) return;
        long now = System.currentTimeMillis();
        if (now < nextTick) return;
        nextTick = now + 600;
        if (nextInvasion == 0) nextInvasion = now + 10 * MINUTE;
        try {
            for (Iterator<ChallengeArena> it = solo.iterator(); it.hasNext();) {
                ChallengeArena arena = it.next(); tickArena(arena, now);
                if (arena.isFinished()) it.remove();
            }
            if (invasion != null) { tickArena(invasion, now); if (invasion.isFinished()) invasion = null; }
            else if (AUTO && now >= nextInvasion) startInvasion(now);
        } catch (RuntimeException ex) { LOG.log(Level.WARNING,"Arena tick error",ex); }
    }
    private static void tickArena(ChallengeArena arena, long now) {
        try { arena.tick(now); }
        catch (RuntimeException ex) { LOG.log(Level.WARNING, "Arena interrupted", ex); arena.finish("The arena was interrupted. No further bonuses will be paid."); }
    }

    /** Called at the start of native NPC death processing; only our exact subclass is intercepted. */
    public static synchronized boolean tryDeath(NPC npc) {
        if (!(npc instanceof ChallengeArena.RoundNpc)) return false;
        ChallengeArena.RoundNpc round = (ChallengeArena.RoundNpc) npc;
        try { round.arena.defeated(round, System.currentTimeMillis()); }
        catch (RuntimeException ex) {
            LOG.log(Level.WARNING,"Arena death handling failed",ex);
            round.arena.finish("The arena was interrupted.");
            if (ChallengeArena.registered(round)) World.deregister(round);
        }
        return true;
    }

    static void waveReward(Player p, int wave, long now) {
        ArenaLedger ledger = p.getArenaLedger();
        int gain;
        synchronized (ledger) {
            gain = ledger.completedWave(now, wave, p.getPointsHandler().getBossPoints());
            if (gain > 0) p.getPointsHandler().incrementBossPoints(gain);
        }
        if (milestone(wave)) {
            p.sendMessage("@blu@Champion defeated! " + (gain > 0 ? "+1 boss point." : "No bonus available (cap or ledger restriction)."));
            save(p);
        }
    }
    static void invasionReward(Player p, long event, long now) {
        ArenaLedger ledger = p.getArenaLedger();
        int gain;
        synchronized (ledger) {
            gain = ledger.completedInvasion(now, event, p.getPointsHandler().getBossPoints());
            if (gain > 0) p.getPointsHandler().incrementBossPoints(gain);
        }
        save(p);
        p.sendMessage("@blu@Invasion victory! " + (gain > 0 ? "+" + gain + " boss points." : "No bonus available (cap or ledger restriction)."));
    }
    private static void save(Player p) {
        try { p.save(); } catch (RuntimeException ex) { LOG.log(Level.WARNING,"Arena save failed.",ex); }
    }
}
