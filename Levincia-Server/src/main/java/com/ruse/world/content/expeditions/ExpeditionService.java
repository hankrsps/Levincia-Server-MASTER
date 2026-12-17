package com.ruse.world.content.expeditions;

import com.ruse.model.definitions.NpcDefinition;
import com.ruse.world.content.KillsTracker;
import com.ruse.world.content.progressionzone.ZoneData;
import com.ruse.world.entity.impl.mini.MiniPlayer;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.entity.impl.npc.NPCSpawn;
import com.ruse.world.entity.impl.player.Player;

import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

import static com.ruse.world.content.expeditions.ExpeditionRules.*;

/** Server-side text commands; no new client, cache, item or interface IDs are needed. */
public final class ExpeditionService {
    private static final Logger LOG = Logger.getLogger(ExpeditionService.class.getName());
    private static final boolean ENABLED =
            Boolean.parseBoolean(System.getProperty("levincia.expeditions.enabled", "true"));

    private ExpeditionService() {}

    /** Returns true only for the three new commands; all other commands flow normally. */
    public static boolean handleCommand(Player player, String raw) {
        if (raw == null) return false;
        String[] tokens = raw.trim().split("\\s+", 3);
        String command = tokens[0].toLowerCase(Locale.ROOT);
        if (!command.equals("expedition") && !command.equals("fieldguide") && !command.equals("journey"))
            return false;
        if (player.aonBoxItem > 0) {
            player.sendMessage("Please keep or gamble your reward before doing this!");
            return true;
        }
        if (player instanceof MiniPlayer || player.isBot()) {
            player.sendMessage("These features are for your main player character.");
            return true;
        }
        if (command.equals("fieldguide")) {
            fieldGuide(player, raw.trim().length() > command.length()
                    ? raw.trim().substring(command.length()).trim() : "");
            return true;
        }
        if (command.equals("journey")) {
            journey(player, System.currentTimeMillis());
            return true;
        }
        if (!ENABLED) {
            player.sendMessage("Weekly expeditions are disabled by the server administrator.");
            return true;
        }

        long now = System.currentTimeMillis();
        String action = tokens.length > 1 ? tokens[1].toLowerCase(Locale.ROOT) : "status";
        ExpeditionState state = player.getExpedition();
        ExpeditionState.View view = state.view(now);
        if (!view.ready) {
            player.sendMessage(view.blocked ? "Your expedition ledger needs staff review; no rewards were reset."
                    : "Expeditions are temporarily unavailable due to the server clock.");
            return true;
        }
        switch (action) {
            case "start":
                Tier chosen = tokens.length == 3 ? Tier.parse(tokens[2]) : null;
                if (chosen == null) {
                    player.sendMessage("Use ::expedition start scout, vanguard, or legend.");
                    return true;
                }
                if (view.tier != null) {
                    player.sendMessage("You already chose a route this week. A new route opens Monday UTC.");
                    return true;
                }
                for (int stage = 0; stage < STAGES; stage++) {
                    Target t = target(chosen, view.week, stage);
                    if (!isAvailable(t)) {
                        player.sendMessage("This route is temporarily unavailable: " + t.label + " has no configured world spawn.");
                        return true;
                    }
                }
                if (state.start(now, chosen)) {
                    player.sendMessage("@blu@Expedition accepted: " + chosen.displayName() + ". Complete the targets in order.");
                    save(player);
                }
                status(player, state.view(now), now);
                return true;
            case "routes":
                routes(player, view.week);
                return true;
            case "records":
                records(player, view);
                return true;
            case "claim":
                int reward;
                synchronized (state) {
                    reward = state.claim(now, player.getPointsHandler().getBossPoints());
                    if (reward > 0) player.getPointsHandler().incrementBossPoints(reward);
                }
                if (reward > 0) {
                    save(player);
                    player.sendMessage("@blu@Expedition reward: +" + reward + " boss points. See you next week!");
                } else if (view.completed() && !view.claimed) {
                    player.sendMessage("Reward cannot be claimed with the current boss-point balance. Contact staff.");
                } else {
                    player.sendMessage(view.claimed ? "You already claimed this week's expedition reward."
                            : "Complete your expedition before claiming its reward.");
                }
                return true;
            default:
                status(player, view, now);
                return true;
        }
    }

    /** Called once for the actual eligible top player on an ordinary NPC death. */
    public static void onKill(Player player, NPC npc) {
        if (!ENABLED || player == null || npc == null || player instanceof MiniPlayer || player.isBot()
                || !player.isRegistered() || !npc.isExpeditionWorldSpawn() || npc.isSummoningNpc()
                || npc.isEventBoss() || npc.getSpawnedFor() != null || npc.getDefaultPosition() == null
                || npc.getDefaultPosition().getZ() != 0) return;
        // Do not let optional content interrupt the existing death / drop / respawn pipeline.
        try {
            long now = System.currentTimeMillis();
            ExpeditionState state = player.getExpedition();
            ExpeditionState.KillResult result = state.recordKill(now, npc.getId());
            if (result == ExpeditionState.KillResult.IGNORED) return;
            ExpeditionState.View view = state.view(now);
            if (result == ExpeditionState.KillResult.FINISHED) {
                player.sendMessage("@blu@Expedition complete! Time: " + duration(view.elapsed(now)) + ".");
                player.sendMessage("Use ::expedition claim before Monday UTC. Rank: " + rank(view.completions) + ".");
                save(player);
            } else if (result == ExpeditionState.KillResult.STAGE_COMPLETE) {
                Target next = target(view.tier, view.week, view.stage);
                player.sendMessage("@blu@Expedition stage complete! Next: " + next.label + " x" + view.tier.killsPerStage + ".");
                player.sendMessage("Use ::fieldguide " + next.npcId + " to find its normal teleport entry.");
            } else if (view.progress == 1 || view.progress % 5 == 0) {
                player.sendMessage("Expedition: " + target(view.tier, view.week, view.stage).label + " "
                        + view.progress + "/" + view.tier.killsPerStage + ".");
            }
        } catch (RuntimeException ex) {
            LOG.log(Level.WARNING, "Optional expedition kill handler failed", ex);
        }
    }

    private static void save(Player player) {
        try { player.save(); }
        catch (RuntimeException ex) { LOG.log(Level.WARNING, "Expedition character save failed", ex); }
    }

    private static boolean isAvailable(Target target) {
        NpcDefinition d = NpcDefinition.forId(target.npcId);
        if (d == null || !d.isAttackable() || d.getHitpoints() <= 0 || d.getRespawnTime() <= 0) return false;
        for (NPCSpawn spawn : NPC.spawns) {
            if (spawn.npcId == target.npcId && spawn.position != null && spawn.position.getZ() == 0) return true;
        }
        return false;
    }

    private static void routes(Player player, long week) {
        player.sendMessage("@blu@Weekly Expeditions - pick ONE route per character each week.");
        for (Tier tier : Tier.values()) {
            player.sendMessage(tier.displayName() + ": "
                    + target(tier, week, 0).label + " > " + target(tier, week, 1).label + " > "
                    + target(tier, week, 2).label + " (" + tier.killsPerStage + " each)");
            player.sendMessage("Bonus: " + tier.bonusBossPoints + " boss points on completion.");
        }
        player.sendMessage("Use ::expedition start scout / vanguard / legend. Routes reset Monday UTC.");
        player.sendMessage("Normal world spawns only; kills count in order; your route cannot be rerolled.");
    }

    private static void status(Player player, ExpeditionState.View view, long now) {
        if (view.tier == null) {
            routes(player, view.week);
            return;
        }
        player.sendMessage("@blu@Expedition - " + view.tier.displayName() + " | " + rank(view.completions));
        for (int i = 0; i < STAGES; i++) {
            int progress = i < view.stage ? view.tier.killsPerStage : i == view.stage ? view.progress : 0;
            player.sendMessage((i == view.stage ? "@blu@" : "") + (i + 1) + ". "
                    + target(view.tier, view.week, i).label + " " + progress + "/" + view.tier.killsPerStage);
        }
        player.sendMessage("Elapsed: " + duration(view.elapsed(now)) + " | completed lifetime: " + view.completions);
        if (view.completed()) {
            player.sendMessage(view.claimed ? "Reward claimed. Resets Monday UTC."
                    : "Complete! ::expedition claim for " + view.tier.bonusBossPoints + " boss points before Monday UTC.");
        } else {
            player.sendMessage("Use ::fieldguide " + target(view.tier, view.week, view.stage).npcId + " for target information.");
        }
        player.sendMessage("Other commands: ::expedition routes, ::expedition records, ::journey.");
    }

    private static void records(Player player, ExpeditionState.View view) {
        player.sendMessage("@blu@Expedition journal | " + rank(view.completions) + " | routes completed: " + view.completions);
        for (Tier tier : Tier.values()) {
            for (int rotation = 0; rotation < STAGES; rotation++) {
                long time = view.bestTime(tier, rotation);
                if (time > 0) {
                    player.sendMessage(tier.displayName() + " / " + target(tier, rotation, 0).label
                            + " first: " + duration(time));
                }
            }
        }
        player.sendMessage("Records compare the same route order. Offline time counts.");
    }

    private static void fieldGuide(Player player, String query) {
        if (query.isEmpty()) {
            player.sendMessage("@blu@Field guide - ::fieldguide <name or NPC ID>");
            for (Tier tier : Tier.values()) {
                player.sendMessage(tier.displayName() + ": " + target(tier, 0, 0).label + ", "
                        + target(tier, 0, 1).label + ", " + target(tier, 0, 2).label);
            }
            return;
        }
        Target target = findTarget(query);
        if (target == null) {
            player.sendMessage("No unique expedition target matched. Use ::fieldguide to see the list.");
            return;
        }
        NpcDefinition d = NpcDefinition.forId(target.npcId);
        if (d == null) {
            player.sendMessage("This target is unavailable in the current server data.");
            return;
        }
        player.sendMessage("@blu@" + d.getName() + " (" + target.npcId + ")");
        player.sendMessage("Base HP: " + d.getHitpoints() + " | Combat: " + d.getCombatLevel()
                + " | Base max hit: " + d.getMaxHit());
        player.sendMessage("Tracked kills (including existing bonuses): " + KillsTracker.getTotalKillsForNpc(target.npcId, player));
        player.sendMessage("Normal teleport menu: " + target.teleportLabel + ".");
        player.sendMessage(isAvailable(target) ? "Natural world spawn configured. Normal access requirements still apply."
                : "No eligible natural world spawn found. Ask staff.");
    }

    private static void journey(Player player, long now) {
        ZoneData.Monsters[] phases = ZoneData.Monsters.values();
        boolean[] done = player.getZonesComplete();
        int[] progress = player.getProgressionZones();
        player.sendMessage("@blu@Levincia Wayfinder - your next adventure");
        if (done == null || progress == null || done.length < phases.length || progress.length < phases.length) {
            player.sendMessage("Starter progress is unavailable; ask staff to check your save.");
        } else {
            int i = 0;
            while (i < phases.length && done[i]) i++;
            if (i < phases.length) {
                ZoneData.Monsters phase = phases[i];
                player.sendMessage("Starter phase " + (i + 1) + "/" + phases.length + ": " + phase.getName());
                player.sendMessage("Kills " + Math.min(phase.getAmountToKill(), Math.max(0, progress[i]))
                        + "/" + phase.getAmountToKill() + ". Use ::starter to continue via the normal teleport.");
            } else {
                player.sendMessage("Starter progression complete. Explore normal boss teleports or try a Scout expedition.");
            }
        }
        ExpeditionState.View v = player.getExpedition().view(now);
        player.sendMessage("Expedition guild rank: " + rank(v.completions) + " (" + v.completions + " routes).");
        if (ENABLED && v.ready) {
            if (v.tier == null) player.sendMessage("A fresh weekly expedition is available. Use ::expedition routes.");
            else if (!v.completed()) player.sendMessage("Current target: " + target(v.tier, v.week, v.stage).label
                    + " " + v.progress + "/" + v.tier.killsPerStage + ". Use ::expedition.");
            else if (!v.claimed) player.sendMessage("Your expedition reward is waiting: ::expedition claim.");
            else player.sendMessage("This week's expedition is complete. A new route opens Monday UTC.");
        }
        player.sendMessage("Use ::fieldguide to look up the expedition monsters and bosses.");
    }

    private static String duration(long millis) {
        long seconds = Math.max(0, millis / 1000);
        return (seconds / 3600) + "h " + ((seconds / 60) % 60) + "m " + (seconds % 60) + "s";
    }
}
