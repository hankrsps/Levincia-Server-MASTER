package com.ruse.world.content.raids.meridian;

import com.ruse.GameSettings;
import com.ruse.engine.task.Task;
import com.ruse.engine.task.TaskManager;
import com.ruse.model.Animation;
import com.ruse.model.Hit;
import com.ruse.model.Graphic;
import com.ruse.model.definitions.NpcDefinition;
import com.ruse.model.Position;
import com.ruse.model.Skill;
import com.ruse.world.World;
import com.ruse.world.content.PlayerPunishment;
import com.ruse.world.content.combat.CombatBuilder;
import com.ruse.world.content.combat.strategy.CombatStrategies;
import com.ruse.world.content.combat.strategy.CombatStrategy;
import com.ruse.world.entity.impl.Character;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.entity.impl.npc.NPCMovementCoordinator;
import com.ruse.world.entity.impl.player.Player;
import com.ruse.world.instance.DestroyMode;
import com.ruse.world.instance.MapInstance;
import com.ruse.world.region.dynamic.DynamicMap;
import com.ruse.world.region.RegionManager;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import static com.ruse.world.content.raids.meridian.MeridianRules.*;
import static com.ruse.world.content.raids.meridian.MeridianMapLayout.*;

/**
 * The Shattered Meridian, an opt-in raid prototype.
 * All commands and tasks must run on the game thread.
 * Uses the original Meridian source map; native original models are an opt-in staging path.
 */
public final class MeridianRaid extends MapInstance {
    private static final boolean ENABLED = Boolean.getBoolean("levincia.meridian.enabled");
    private static final int MAX_ACTIVE = 12;
    private static final long INVITE_MS = 120_000L;
    private static final int[] PROXY_IDS = {9817, 9006, 10052};
    private static final boolean CUSTOM_BOSSES = Boolean.getBoolean("levincia.meridian.customBosses");
    private static final int[] CUSTOM_IDS = {14497, 14498, 14499};
    private static final int[] ATTACK_SEQUENCES = {65002, 65006, 65010};
    private static final int[] DEATH_SEQUENCES = {65003, 65007, 65011};

    private static boolean customDefinitionsReady() {
        for (int i = 0; i < CUSTOM_IDS.length; i++) {
            NpcDefinition d = NpcDefinition.forId(CUSTOM_IDS[i]);
            if (d == null || !BOSS_NAMES[i].equals(d.getName()) || d.getSize() != 2
                    || d.getAttackAnimation() != ATTACK_SEQUENCES[i]
                    || d.getDeathAnimation() != DEATH_SEQUENCES[i]) return false;
        }
        return true;
    }
    private static final String[] BOSS_NAMES = {"Varrik, the Faultkeeper", "Ilyra, the Polarity Oracle", "Oryx, the Meridian Heart"};
    private static final Map<Player, MeridianRaid> ACTIVE = new IdentityHashMap<>();
    private static final Map<Player, Lobby> LOBBIES = new IdentityHashMap<>();
    private static final Map<Player, Invite> INVITES = new IdentityHashMap<>();

    private final Difficulty difficulty;
    private final int initialSize;
    private final Map<Player, Integer> participation = new IdentityHashMap<>();
    private final Map<Player, Position> marks = new IdentityHashMap<>();
    private DynamicMap map;
    private MeridianBoss boss;
    private int stage, totalTicks, stageTicks, nextStage = 4, resolveTick = -1, attackNumber;
    private int vaultTicks;
    private boolean eastSafe, finished;
    private int hazard; // 1 = marked fracture, 2 = polarity, 3 = collapse
    private Position collapseCenter;

    private MeridianRaid(Difficulty difficulty, int size) {
        super(DestroyMode.MANUAL);
        this.difficulty = difficulty;
        this.initialSize = size;
    }

    private static class Lobby {
        final Player leader;
        final List<Player> members = new ArrayList<>();
        long expires;
        Lobby(Player leader) {
            this.leader = leader;
            members.add(leader);
            touch();
        }
        void touch() { expires = System.currentTimeMillis() + INVITE_MS; }
    }

    private static class Invite {
        final Lobby lobby;
        final long expires = System.currentTimeMillis() + INVITE_MS;
        Invite(Lobby lobby) { this.lobby = lobby; }
    }

    /** Invoked once in the command packet listener, before rights dispatch. */
    public static void command(Player player, String raw) {
        if (!ENABLED) {
            player.sendMessage("The Shattered Meridian is not open yet.");
            return;
        }
        purgeLobbies();
        String[] parts = raw.trim().split("\\s+", 3);
        String action = parts.length > 1 ? parts[1].toLowerCase(java.util.Locale.ROOT) : "help";
        String arg = parts.length > 2 ? parts[2].trim() : "";
        MeridianRaid raid = ACTIVE.get(player);
        if (raid != null) {
            if (action.equals("leave")) {
                if (player.isDying()) { player.sendMessage("Wait for your death to resolve."); return; }
                raid.remove(player, true);
            } else {
                if (raid.vaultTicks > 0) { player.sendMessage("Meridian: victory vault. Use ::meridian leave to return home."); return; }
                player.sendMessage("Meridian: " + raid.difficulty + ", encounter " + raid.stage + "/3, " + raid.getPlayers().size() + " remaining. Use ::meridian leave to forfeit.");
            }
            return;
        }
        switch (action) {
            case "invite": invite(player, arg); break;
            case "accept": accept(player, arg); break;
            case "leave": leaveLobby(player); break;
            case "start":
                Difficulty difficulty;
                try { difficulty = Difficulty.parse(arg.isEmpty() ? "normal" : arg); }
                catch (IllegalArgumentException ex) { player.sendMessage("Choose normal, elite or nightmare."); return; }
                start(player, difficulty);
                break;
            case "status":
                Lobby lobby = LOBBIES.get(player);
                player.sendMessage(lobby == null ? "No Meridian party. You can start solo." :
                    "Meridian party: " + lobby.leader.getUsername() + " leads " + lobby.members.size() + "/5 players.");
                break;
            default:
                player.sendMessage("@mag@The Shattered Meridian - gather at home.");
                player.sendMessage("::meridian invite <name> | ::meridian accept <leader>");
                player.sendMessage("::meridian start normal/elite/nightmare | ::meridian status | ::meridian leave");
        }
    }

    static boolean atHome(Player p) {
        return safeEntry(p) && p.getPosition().isWithinDistance(GameSettings.DEFAULT_POSITION, 12);
    }

    static boolean vaultEntry(Player p) {
        return atHome(p) || (safeEntry(p) && p.getPosition().isWithinDistance(new com.ruse.model.Position(2661,2639,0),24));
    }

    private static boolean safeEntry(Player p) {
        return p.isRegistered()
            && p.getPosition().getZ() == GameSettings.DEFAULT_POSITION.getZ()
            && p.getMapInstance() == null && p.getRegionInstance() == null
            && !p.isDying() && p.getConstitution() > 0 && !p.isTeleporting() && !p.busy()
            && !p.getMovementQueue().isLockMovement() && !p.getCombatBuilder().isAttacking()
            && !p.getCombatBuilder().isBeingAttacked() && !PlayerPunishment.Jail.isJailed(p.getUsername())
            && p.getSummoning().getFamiliar() == null && p.getMiniPManager().getMiniPlayer() == null
            && p.getDueling().duelingStatus == 0 && p.getControllerManager().getController() == null
            && p.getCannon() == null && p.getCurrentInstanceAmount() <= 0
            && p.getRaidsParty() == null && p.getTelosRaidsParty() == null
            && p.getZombieRaidsParty() == null && p.getShadowRaidsParty() == null
            && !ACTIVE.containsKey(p);
    }

    private static void purgeLobbies() {
        long now = System.currentTimeMillis();
        for (Lobby lobby : new ArrayList<>(LOBBIES.values())) {
            if (lobby.expires <= now || !lobby.leader.isRegistered()) {
                clearLobby(lobby);
            } else {
                for (Player member : new ArrayList<>(lobby.members)) {
                    if (!member.isRegistered()) {
                        lobby.members.remove(member);
                        LOBBIES.remove(member, lobby);
                    }
                }
            }
        }
        INVITES.entrySet().removeIf(e -> !e.getKey().isRegistered()
            || e.getValue().expires <= now || LOBBIES.get(e.getValue().lobby.leader) != e.getValue().lobby);
    }

    private static void clearLobby(Lobby lobby) {
        for (Player member : lobby.members) LOBBIES.remove(member, lobby);
        INVITES.entrySet().removeIf(e -> e.getValue().lobby == lobby);
        lobby.members.clear();
    }

    private static void leaveLobby(Player p) {
        Lobby lobby = LOBBIES.remove(p);
        INVITES.remove(p);
        if (lobby == null) { p.sendMessage("You are not in a Meridian party."); return; }
        if (lobby.leader == p) {
            for (Player member : lobby.members) member.sendMessage("The Meridian party was disbanded.");
            clearLobby(lobby);
        } else {
            lobby.members.remove(p);
            p.sendMessage("You left the Meridian party.");
        }
    }

    private static void invite(Player p, String name) {
        if (!atHome(p)) { p.sendMessage("Gather at home, dismiss companions and finish other activities."); return; }
        Player target = World.getPlayerByName(name);
        if (target == null || target == p || !atHome(target) || LOBBIES.containsKey(target)) {
            p.sendMessage("That player is unavailable or already in a Meridian party."); return;
        }
        Lobby lobby = LOBBIES.get(p);
        if (lobby == null) { lobby = new Lobby(p); LOBBIES.put(p, lobby); }
        if (lobby.leader != p || lobby.members.size() >= MAX_PARTY) {
            p.sendMessage("Only the leader of a party with free slots may invite."); return;
        }
        Invite previous = INVITES.get(target);
        if (previous != null) { p.sendMessage("That player already has a pending invitation."); return; }
        lobby.touch();
        INVITES.put(target, new Invite(lobby));
        target.sendMessage(p.getUsername() + " invited you to The Shattered Meridian. ::meridian accept " + p.getUsername());
        p.sendMessage("Meridian invitation sent.");
    }

    private static void accept(Player p, String leader) {
        Invite invite = INVITES.get(p);
        if (invite == null || !invite.lobby.leader.getUsername().equalsIgnoreCase(leader)
            || LOBBIES.get(invite.lobby.leader) != invite.lobby || invite.lobby.members.size() >= MAX_PARTY
            || LOBBIES.containsKey(p) || !atHome(p) || !atHome(invite.lobby.leader)) {
            p.sendMessage("No valid Meridian invitation. Both players must be at home."); return;
        }
        INVITES.remove(p);
        invite.lobby.members.add(p);
        LOBBIES.put(p, invite.lobby);
        invite.lobby.touch();
        for (Player member : invite.lobby.members) member.sendMessage(p.getUsername() + " joined the Meridian party.");
    }

    private static void start(Player p, Difficulty difficulty) {
        if (CUSTOM_BOSSES && !customDefinitionsReady()) {
            p.sendMessage("Custom Meridian definitions are missing or incompatible. Ask an administrator to check the staging install.");
            return;
        }
        Lobby lobby = LOBBIES.get(p);
        if (lobby != null && lobby.leader != p) { p.sendMessage("Only the leader can start the raid."); return; }
        List<Player> members = lobby == null ? List.of(p) : new ArrayList<>(lobby.members);
        if (members.isEmpty() || members.size() > MAX_PARTY) return;
        for (Player member : members) {
            if (!atHome(member)) { p.sendMessage(member.getUsername() + " is not ready at home."); return; }
        }
        if (ACTIVE.values().stream().distinct().count() >= MAX_ACTIVE) {
            p.sendMessage("All Meridian instances are occupied. Try again shortly."); return;
        }
        MeridianRaid raid = new MeridianRaid(difficulty, members.size());
        try {
            raid.initialise();
            if (lobby != null) clearLobby(lobby);
            for (Player member : members) {
                INVITES.remove(member);
                ACTIVE.put(member, raid);
                raid.participation.put(member, 0);
                member.getCombatBuilder().reset(true);
                member.getSkillManager().stopSkilling();
                member.getPacketSender().sendInterfaceRemoval();
                raid.add(member);
            }
            raid.broadcast("@mag@The Shattered Meridian opens. Your party must survive three encounters.");
            TaskManager.submit(new Task(1, false) {
                @Override public void execute() {
                    if (raid.finished) { stop(); return; }
                    try { raid.tick(); }
                    catch (RuntimeException ex) {
                        ex.printStackTrace();
                        raid.finish("The Meridian instance encountered an error and was closed.");
                    }
                    if (raid.finished) stop();
                }
            });
        } catch (RuntimeException ex) {
            ex.printStackTrace();
            raid.finish("Unable to open the Meridian instance.");
            p.sendMessage("Could not start The Shattered Meridian. Ask an administrator to check the map installation.");
        }
    }

    @Override public void createMap() {
        // The original map must be packed into both the server and the test client first.
        if (RegionManager.getRegion(REGION_ID) == null
            || !RegionManager.isBlocked(0, SOURCE_X + 1, SOURCE_Y + 1)
            || !RegionManager.isTileEmpty(0, SOURCE_X + ENTRY_X, SOURCE_Y + ENTRY_Y)) {
            throw new IllegalStateException("Meridian map is missing or invalid; install the matching map pack first");
        }
        map = DynamicMap.find(1, 1);
        if (map == null || map.getRegion(0) == null) { map = null; throw new IllegalStateException("No free dynamic region"); }
        for (int x = 0; x < 8; x++) {
            for (int y = 0; y < 8; y++) {
                map.copy(0, (SOURCE_X >> 3) + x, (SOURCE_Y >> 3) + y, 0, x, y, 0);
            }
        }
        map.apply();
        // Refuse to run if any generated entry or boss location is unexpectedly clipped.
        verifyClear(toPosition(ENTRY_X, ENTRY_Y), 1);
        verifyClear(toPosition(VAULT_X, VAULT_Y), 1);
        for (int i = 1; i <= STAGES; i++) {
            verifyClear(toPosition(entryX(i), entryY(i)), 1);
            verifyClear(toPosition(bossX(i), bossY(i)), 2);
        }
    }

    private static void verifyClear(Position position, int size) {
        for (int dx = 0; dx < size; dx++) {
            for (int dy = 0; dy < size; dy++) {
                if (!RegionManager.isTileEmpty(position.getZ(), position.getX() + dx, position.getY() + dy))
                    throw new IllegalStateException("Meridian map anchor is clipped: " + position);
            }
        }
    }

    @Override public DynamicMap getMap() { return map; }
    @Override public void createNpcs() { /* Spawn only when the raid task starts. */ }
    @Override public Position getTeleportPosition(Player player) { return toPosition(ENTRY_X, ENTRY_Y); }
    @Override public boolean isMultiArea(Character character) { return true; }
    @Override public boolean canTeleport(Player player, Position position) { return false; }

    /** Explicit membership check independent of region-based movement callbacks. */
    private boolean present(Player p) {
        return p.isRegistered() && ACTIVE.get(p) == this && isWithin(p.getPosition())
            && p.getPosition().getZ() == 0;
    }

    private boolean living(Player p) { return present(p) && !p.isDying() && p.getConstitution() > 0; }

    private void broadcast(String msg) {
        for (Player p : new ArrayList<>(getPlayers())) if (p.isRegistered()) p.sendMessage(msg);
    }

    @Override public void remove(Player p, boolean teleport) {
        if (ACTIVE.get(p) != this) return;
        ACTIVE.remove(p);
        getPlayers().remove(p);
        participation.remove(p);
        marks.remove(p);
        p.getCombatBuilder().reset(true);
        p.getCombatBuilder().getHitQueue().combat_hits.clear();
        if (boss != null) {
            boss.getCombatBuilder().getHitQueue().combat_hits.clear();
            if (boss.getCombatBuilder().getVictim() == p) boss.getCombatBuilder().reset(true);
        }
        if (teleport) p.moveTo(GameSettings.DEFAULT_POSITION.copy());
        if (!finished && p.isRegistered()) p.sendMessage("You have forfeited your Meridian run.");
        if (!finished && getPlayers().isEmpty()) finish("The party was defeated.");
    }

    /** Snapshot membership when the death is scheduled, even if the party closes mid-death. */
    public static boolean isParticipant(Player p) { return ACTIVE.containsKey(p); }

    /** Called only for a death captured as a Meridian death. */
    public static void handleDeath(Player p) {
        MeridianRaid raid = ACTIVE.get(p);
        if (!p.isRegistered()) { if (raid != null) raid.remove(p, true); return; }
        p.getPacketSender().sendInterfaceRemoval();
        p.getCombatBuilder().reset(true);
        p.setEntityInteraction(null);
        p.getMovementQueue().setFollowCharacter(null);
        p.setWalkToTask(null);
        p.restart();
        if (raid != null) raid.remove(p, true);
        else p.moveTo(GameSettings.DEFAULT_POSITION.copy());
        p.sendMessage("@red@You fell in the Meridian. Your items are safe.");
    }

    private void tick() {
        if (vaultTicks == 0 && ++totalTicks >= MAX_TICKS) { finish("The Meridian collapsed: time expired."); return; }
        for (Player p : new ArrayList<>(getPlayers())) {
            if (!present(p)) remove(p, isWithin(p.getPosition()));
        }
        if (finished) return;
        if (vaultTicks > 0) {
            if (--vaultTicks == 0) finish("The vault closes. Returning home.");
            return;
        }
        List<Player> alive = new ArrayList<>();
        for (Player p : getPlayers()) if (living(p)) alive.add(p);
        // Let the dedicated death hook finish before ending the instance.
        if (alive.isEmpty()) return;
        if (boss == null) {
            if (--nextStage <= 0) spawn();
            return;
        }
        if (boss.getConstitution() <= 0) {
            // Wait briefly for death-task/damage bookkeeping; no regular boss loot is issued.
            if (++boss.deathTicks >= 3) clearEncounter();
            return;
        }
        if (!boss.isRegistered() || !isWithin(boss.getPosition())) {
            finish("The Meridian guardian was lost. The run has been cancelled."); return;
        }
        if (!alive.contains(boss.getCombatBuilder().getVictim())) {
            boss.getCombatBuilder().reset(true);
            boss.getCombatBuilder().attack(alive.get(0));
        }
        stageTicks++;
        boolean enraged = boss.getConstitution() * 100L <= boss.getDefaultConstitution() * (stage==3 ? 60L : 30L);
        int interval = Math.max(10, difficulty.interval() - (enraged ? 4 : 0));
        if (resolveTick == stageTicks) {
            resolve(alive, enraged);
            resolveTick = -1;
            marks.clear();
        }
        if (resolveTick < 0 && stageTicks % interval == 0) warn(alive);
    }

    private void spawn() {
        stage++;
        stageTicks = 0;
        attackNumber = 0;
        resolveTick = -1;
        marks.clear();
        // Sealed bridges are visual only. Scripted transitions move living players to each arena.
        for (Player player : new ArrayList<>(getPlayers())) {
            if (!living(player)) continue;
            player.getCombatBuilder().reset(true);
            player.getCombatBuilder().getHitQueue().combat_hits.clear();
            player.moveTo(toPosition(entryX(stage), entryY(stage)));
        }
        boss = new MeridianBoss((CUSTOM_BOSSES ? CUSTOM_IDS : PROXY_IDS)[stage - 1], toPosition(bossX(stage), bossY(stage)), bossHp(stage, initialSize, difficulty));
        boss.getMovementCoordinator().setCoordinator(new NPCMovementCoordinator.Coordinator(false, 1));
        addNpc(boss);
        broadcast("@mag@Encounter " + stage + ": " + BOSS_NAMES[stage - 1]);
        if (stage == 1) broadcast("Fault lines lock onto your current tile. Move at least two squares when warned.");
        if (stage == 2) broadcast("Polarity reverses the safe half of the arena. Follow the east/west warning.");
        if (stage == 3) broadcast("The heart alternates fractures and collapse waves; attacks accelerate below half health.");
    }

    private void warn(List<Player> alive) {
        attackNumber++;
        if (stage == 1 || (stage == 3 && attackNumber % 2 == 1)) {
            hazard = 1;
            for (Player p : alive) marks.put(p, p.getPosition().copy());
            broadcast("@red@FRACTURE! Move at least 2 tiles from where you are standing!");
        } else if (stage == 2) {
            hazard = 2;
            eastSafe = attackNumber % 2 == 1;
            broadcast("@red@POLARITY! Move " + (eastSafe ? "EAST" : "WEST") + " of the Oracle arena centre line!");
        } else {
            hazard = 3;
            collapseCenter = boss.getPosition().copy();
            broadcast("@red@COLLAPSE! Get more than 3 tiles away from the heart's current square!");
        }
        boss.forceChat("The Meridian fractures!");
        if (CUSTOM_BOSSES) {
            boss.performAnimation(new Animation(ATTACK_SEQUENCES[stage - 1]));
            // Send only to members of this instance, never to players in another raid.
            if (hazard == 1) {
                for (Position mark : marks.values()) sendWarningGraphic(65000, mark);
            } else if (hazard == 2) {
                sendWarningGraphic(65001, boss.getPosition());
            } else {
                sendWarningGraphic(65002, collapseCenter);
            }
        }
        resolveTick = stageTicks + WARNING_TICKS;
    }

    private void sendWarningGraphic(int id, Position tile) {
        for (Player player : getPlayers()) {
            if (living(player) && player.getPosition().getZ() == tile.getZ())
                player.getPacketSender().sendGraphic(new Graphic(id), tile);
        }
    }

    private void resolve(List<Player> alive, boolean enraged) {
        for (Player p : alive) {
            Position pos = p.getPosition();
            Position mark = marks.get(p);
            boolean hit;
            if (hazard == 1) hit = mark != null && fractureHits(mark.getX(), mark.getY(), pos.getX(), pos.getY());
            else if (hazard == 2) hit = polarityHits(toPosition(POLARITY_CENTER_X, entryY(2)).getX(), pos.getX(), eastSafe);
            else hit = collapseHits(collapseCenter.getX(), collapseCenter.getY(), pos.getX(), pos.getY());
            if (hit) p.dealDamage(new Hit(hazardDamage(p.getSkillManager().getMaxLevel(Skill.CONSTITUTION), difficulty, enraged)));
        }
    }

    private void clearEncounter() {
        for (Player p : getPlayers()) {
            CombatBuilder.CombatDamageCache cache = boss.getCombatBuilder().getDamageMap().get(p);
            if (living(p) && cache != null && cache.getDamage() >= contributionThreshold(boss.getDefaultConstitution()))
                participation.merge(p, 1 << (stage - 1), (a, b) -> a | b);
        }
        if (boss.isRegistered()) World.deregister(boss);
        boss = null;
        marks.clear();
        if (stage == STAGES) { enterVault(); return; }
        nextStage = 8;
        broadcast("@mag@Guardian defeated. The next encounter begins shortly.");
    }

    private void enterVault() {
        if (finished || vaultTicks > 0) return;
        vaultTicks = VAULT_TICKS; // One payout, then a timed vault visit.
        for (Player p : new ArrayList<>(getPlayers())) {
            if (!living(p)) continue;
            p.getCombatBuilder().reset(true);
            p.getCombatBuilder().getHitQueue().combat_hits.clear();
            p.moveTo(toPosition(VAULT_X, VAULT_Y));
            p.sendMessage("@mag@The Shattered Meridian has been restored! The vault closes in 15 seconds.");
            if (rewardEligible(participation.getOrDefault(p, 0))) {
                p.getPointsHandler().incrementBossPoints(difficulty.points());
                RiftTrials.armory(p,java.util.concurrent.ThreadLocalRandom.current().nextInt(3),1);
                p.sendMessage("Meridian completion reward: " + difficulty.points() + " boss points.");
            } else {
                p.sendMessage("No reward: you must survive and contribute at least 1% damage to every guardian.");
            }
        }
    }

    private void finish(String reason) {
        if (finished) return;
        finished = true;
        for (Player p : new ArrayList<>(getPlayers())) {
            if (p.isRegistered()) p.sendMessage(reason);
            // A pending death task retains the safe-death snapshot and owns the restart.
            remove(p, true);
        }
        if (boss != null && boss.isRegistered()) World.deregister(boss);
        boss = null;
        if (map != null) destroy();
    }

    /** Isolated NPC death path: avoids global boss drops, collection log and respawn. */
    private static final class MeridianBoss extends NPC {
        int deathTicks;
        MeridianBoss(int id, Position pos, int hp) {
            super(id, pos, false);
            setAggressive(false);
            setDefaultConstitution(hp);
            setConstitution(hp);
        }
        @Override public CombatStrategy determineStrategy() {
            return CombatStrategies.getDefaultMeleeStrategy();
        }
        @Override public void appendDeath() {
            if (isDying()) return;
            setDying(true);
            getCombatBuilder().reset(true);
            getMovementQueue().setLockMovement(true).reset();
            performAnimation(new Animation(getDefinition().getDeathAnimation()));
        }
    }
}
