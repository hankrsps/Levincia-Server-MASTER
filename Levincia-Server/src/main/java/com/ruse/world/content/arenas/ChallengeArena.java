package com.ruse.world.content.arenas;

import com.ruse.GameSettings;
import com.ruse.model.Position;
import com.ruse.model.definitions.NpcDefinition;
import com.ruse.world.World;
import com.ruse.world.entity.impl.Character;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.entity.impl.npc.NPCMovementCoordinator;
import com.ruse.world.entity.impl.player.Player;
import com.ruse.world.content.transportation.TeleportHandler;
import com.ruse.world.instance.DestroyMode;
import com.ruse.world.instance.MinigameInstance;
import com.ruse.world.content.combat.CombatBuilder.CombatDamageCache;
import com.ruse.world.content.combat.CombatFactory;
import java.util.*;
import static com.ruse.world.content.arenas.ArenaRules.*;

/** Shared arena lifecycle for private endless waves and the public cooperative invasion. */
public final class ChallengeArena extends MinigameInstance {
    private static final int[][] TILES = {{39,17},{49,17},{39,23},{49,23},{34,17},{52,23}};
    final boolean invasion;
    final long started;
    final Player owner;
    private long nextRound;
    private int wave;
    private boolean closing, destroyed;
    private final Set<RoundNpc> alive = Collections.newSetFromMap(new IdentityHashMap<>());

    ChallengeArena(Player owner, long now) {
        // Existing Dungeoneering source map, independent dynamic copy.
        super(DestroyMode.MANUAL, VaultContent.chunkX(owner == null), VaultContent.chunkY(owner == null), 8, 8);
        this.owner = owner; this.invasion = owner == null; this.started = now;
        this.nextRound = now + (invasion ? LOBBY_TIME : INTERMISSION);
    }
    @Override public void createNpcs() { /* Spawn only after the ready period. */ }
    @Override public Position getTeleportPosition(Player player) { return toPosition(VaultContent.entryX(), VaultContent.entryY()); }
    @Override public Position getLobbyPosition(Player player) { return GameSettings.DEFAULT_POSITION.copy(); }
    @Override public boolean isMultiArea(Character c) { return true; }

    @Override public boolean add(Player p) {
        if (closing || wave != 0 || (!invasion && p != owner) || getPlayers().size() >= (invasion ? MAX_GROUP : 1)) return false;
        return super.add(p);
    }
    private boolean present(Player p) {
        return p != null && p.isRegistered() && p.getMapInstance() == this && getPlayers().contains(p);
    }
    private boolean fighting(Player p) {
        return present(p) && p.getPosition().getZ() == 0 && p.getConstitution() > 0 && !p.isDying() && !p.isBot();
    }

    String status(long now) {
        if (closing) return "Arena is closing.";
        if (wave == 0) return "Starts in " + Math.max(0, (nextRound - now + 999) / 1000)
                + "s (" + getPlayers().size() + (invasion ? "/" + MAX_GROUP + " players)." : " player).");
        return (invasion ? "Invasion phase " + wave + "/3" : "Dungeon wave " + wave)
                + " | enemies left " + alive.size() + (alive.isEmpty() ? " | next round shortly." : ".");
    }
    boolean isFinished() { return destroyed; }
    boolean canJoin(long now) { return invasion && !closing && wave == 0 && now < nextRound; }

    void leave(Player p) {
        if (!present(p) || p.isDying() || p.getConstitution() <= 0) return;
        TeleportHandler.cancelCurrentActions(p);
        remove(p, true);
        p.sendMessage("You left the " + (invasion ? "invasion" : "dungeon") + ". Earned milestones are retained.");
    }
    void tick(long now) {
        if (destroyed) return;
        for (Player p : new ArrayList<>(getPlayers())) {
            if (!present(p)) remove(p, false);
        }
        if (!closing && ((!invasion && (owner == null || !fighting(owner)))
                || now - started >= (invasion ? INVASION_LIMIT + LOBBY_TIME : RUN_LIMIT))) {
            finish(invasion ? "The invasion timed out." : "Your dungeon run has ended.");
        }
        if (!closing && now >= nextRound && alive.isEmpty()) {
            if (getPlayers().stream().noneMatch(this::fighting)) {
                finish(invasion ? "The invasion was cancelled: no active defenders." : "The dungeon has ended.");
            } else if (wave >= (invasion ? 3 : MAX_WAVE)) {
                finish(invasion ? "The invasion is over." : "The dungeon safety limit has been reached!");
            } else {
                spawnRound();
                nextRound = Long.MAX_VALUE;
            }
        }
        if (!closing && wave > 0 && !alive.isEmpty()) {
            // Unexpected disappearance must not be treated as a kill or grant a reward.
            for (RoundNpc n : alive) {
                if (!registered(n)) { finish("Arena interrupted; no remaining-wave bonus granted."); break; }
            }
            if (invasion && getPlayers().stream().noneMatch(this::fighting)) finish("No defenders remain.");
        }
        if (closing) {
            // A dying player must finish the native death task before their map is released.
            for (Player p : new ArrayList<>(getPlayers())) if (present(p) && !p.isDying() && p.getConstitution() > 0) {
                TeleportHandler.cancelCurrentActions(p);
                remove(p, true);
            }
            if (getPlayers().isEmpty()) {
                destroy();
                destroyed = true;
            }
        }
    }

    void finish(String reason) {
        if (closing) return;
        closing = true;
        sendGroupMessage(reason);
        for (RoundNpc n : new ArrayList<>(alive)) {
            if (registered(n)) World.deregister(n);
        }
        alive.clear();
    }

    private void spawnRound() {
        wave++;
        int count = invasion ? invasionCount(wave) : count(wave);
        int participants = (int)getPlayers().stream().filter(this::fighting).count();
        for (int i = 0; i < count; i++) {
            int id = VaultContent.npc(invasion, wave, i, invasion ? invasionNpc(wave, i) : dungeonNpc(wave, i));
            NpcDefinition def = NpcDefinition.forId(id);
            if (def == null || !def.isAttackable()) throw new IllegalStateException("Missing arena NPC " + id);
            int hp = invasion ? invasionHp(wave, participants) : dungeonHp(wave, def.getHitpoints());
            int x = VaultContent.x(count == 1, i, count == 1 ? 45 : TILES[i][0]);
            int y = VaultContent.y(count == 1, i, count == 1 ? 16 : TILES[i][1]);
            RoundNpc n = new RoundNpc(this, id, toPosition(x,y), hp);
            alive.add(n);
            if (!World.getNpcs().add(n)) throw new IllegalStateException("NPC capacity exhausted");
            n.loadMap();
        }
        sendGroupMessage("@blu@" + (invasion ? "World invasion phase " + wave + "/3" : "Endless Dungeon wave " + wave)
                + (invasion && wave == 3 ? (VaultContent.MOBS ? " - the Ochre Wyrm arrives!" : " - the Rift Colossus arrives!") : milestone(wave) ? " - champion round!" : "") 
                + " Defeat " + count + " enemies.");
    }
    void defeated(RoundNpc npc, long now) {
        // Never award ordinary drops, points, achievements or respawns for cloned encounter NPCs.
        if (!alive.remove(npc)) return;
        if (closing || now - started >= (invasion ? INVASION_LIMIT + LOBBY_TIME : RUN_LIMIT)) {
            if (registered(npc)) World.deregister(npc);
            finish("The arena has expired."); return;
        }
        Set<Player> contributing = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Map.Entry<Player, CombatDamageCache> e : npc.getCombatBuilder().getDamageMap().entrySet()) {
            Player p = e.getKey();
            CombatDamageCache damage = e.getValue();
            int threshold = invasion && wave == 3 ? qualifyingDamage(npc.getDefaultConstitution()) : 1;
            if (fighting(p) && damage != null && damage.getDamage() >= threshold
                    && damage.getStopwatch().elapsed() <= CombatFactory.DAMAGE_CACHE_TIMEOUT) contributing.add(p);
        }
        npc.getCombatBuilder().getDamageMap().clear();
        if (registered(npc)) World.deregister(npc);
        if (!invasion && !contributing.contains(owner)) { finish("Wave failed: your main character must participate in every kill."); return; }
        if (!alive.isEmpty()) return;
        if (!invasion && fighting(owner)) {
            ArenaService.waveReward(owner, wave, now);
        }
        if (invasion && wave == 3) {
            int qualified = 0;
            for (Player p : contributing) {
                ArenaService.invasionReward(p, started, now); qualified++;
            }
            World.sendMessage("@blu@[World Invasion] " + (VaultContent.MOBS?"The Ochre Wyrm":"The Rift Colossus") + " was defeated! " + qualified + " defenders qualified for rewards.");
            finish("Invasion complete! Returning to Levincia.");
        } else {
            nextRound = now + INTERMISSION;
            sendGroupMessage("Round cleared. Next round in 8 seconds.");
        }
    }

    static boolean registered(NPC npc) {
        return npc.isRegistered() && World.getNpcs().get(npc.getIndex()) == npc;
    }

    /** Type marker persists even if the native death task runs after our cleanup. */
    public static final class RoundNpc extends NPC {
        final ChallengeArena arena;
        RoundNpc(ChallengeArena arena, int id, Position p, int hp) {
            super(id, p, false);
            this.arena = arena;
            setDefaultConstitution(hp);
            setConstitution(hp);
            setAggressive(true);
            setForceAggressive(true);
            setAggressiveDistance(10);
            getMovementCoordinator().setCoordinator(new NPCMovementCoordinator.Coordinator(true, 2));
        }
    }
}
