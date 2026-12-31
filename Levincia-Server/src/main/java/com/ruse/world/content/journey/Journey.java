package com.ruse.world.content.journey;

import com.ruse.model.definitions.ItemDefinition;
import com.ruse.model.Locations.Location;
import com.ruse.world.content.osrscollectionlog.Collection;
import com.ruse.world.content.osrscollectionlog.LogType;
import com.ruse.world.content.osrscollectionlog.CollectionLog;
import com.ruse.world.entity.impl.player.Player;
import java.util.HashMap;
import java.util.Map;

/** Server-only Journey commands and game hooks. */
public final class Journey {
    private static final Map<Integer, String> BOSSES = bossKeys();

    private Journey() {}

    private static Map<Integer, String> bossKeys() {
        Map<Integer, String> keys = new HashMap<>();
        for (Collection c : Collection.values()) {
            if (eligible(c)) for (int key : c.getKey()) keys.put(key, c.name());
        }
        // Existing custom endgame boss IDs documented in CustomDropUtils.
        keys.put(9318, "ONYX_PANTHER");
        keys.put(9319, "ZENYTE_GOLEM");
        keys.put(9312, "NEPHILIM_WARRIOR");
        keys.put(9129, "SLAYER_CHAMPION");
        keys.put(4972, "DRAGON_KING");
        keys.put(3830, "VOZZATH");
        keys.put(9017, "NIGHTMARE");
        keys.put(187, "HELLRAISER");
        keys.put(8499, "HELLRAISER");
        return keys;
    }

    public static void login(Player player) {
        refresh(player);
        if (!player.getCollectionLog2().getJourney().suspended()) {
            player.sendMessage("@blu@Levincia Journey: @bla@Type ::journey for your challenges and rewards.");
        }
    }

    private static boolean refresh(Player player) {
        CollectionLog log = player.getCollectionLog2();
        JourneyProgress state = log.getJourney();
        if (!state.observe(JourneyProgress.today())) return false;
        state.updateMilestones(log.completedJourneyBossLogs(), player.getAchievementTracker().getCompletedCount());
        return true;
    }

    /** Only called from the existing credited NPC-death/collection-log path. */
    public static void bossKill(Player player, int npcId) {
        String boss = BOSSES.get(npcId);
        if (boss == null) return;
        JourneyProgress state = player.getCollectionLog2().getJourney();
        long before = state.pendingTickets();
        state.recordBossKill(boss, JourneyProgress.today());
        if (state.pendingTickets() > before) {
            player.sendMessage("@blu@Journey reward earned! @bla@Type ::journeyclaim to claim your tickets.");
        }
    }

    public static boolean eligible(Collection entry) {
        // NECROMANCER is a raid-key entry, not a killable collection boss.
        return entry != null && entry.getLogType() == LogType.BOSSES && entry != Collection.NECROMANCER;
    }

    public static void show(Player player) {
        if (!refresh(player)) {
            player.sendMessage("Journey is unavailable; contact staff if this persists.");
            return;
        }
        JourneyProgress s = player.getCollectionLog2().getJourney();
        player.sendMessage("@blu@LEVINCIA JOURNEY @bla@- " + s.rank() + " (" + s.renown() + " renown)");
        player.sendMessage("Daily boss kills: " + s.dailyKills() + "/" + JourneyProgress.DAILY_KILLS + " (100 PvM tickets)");
        player.sendMessage("Weekly boss kills: " + s.weeklyKills() + "/" + JourneyProgress.WEEKLY_KILLS
                + "; bosses: " + s.weeklyBosses() + "/" + JourneyProgress.WEEKLY_BOSSES + " (750 tickets)");
        player.sendMessage("Weekly attendance: " + s.loginDays() + "/7 days; bonus at 3 days + 10 kills (200 tickets).");
        player.sendMessage("Streak: " + s.streak() + " days; best: " + s.bestStreak() + " days.");
        player.sendMessage("Lifetime Journey boss kills: " + s.lifetimeKills() + " (100/500/2000 milestones).");
        player.sendMessage("Boss logs completed: " + s.highestBossLogs() + " (1/3/5 milestones).");
        player.sendMessage("Achievements completed: " + s.highestAchievements() + " (10/25/50 milestones).");
        player.sendMessage("Pending PvM tickets: " + s.pendingTickets() + ". Use ::journeyclaim.");
        player.sendMessage("Daily reset: midnight UTC. Weekly reset: Monday midnight UTC.");
    }

    public static void claim(Player player) {
        if (player.busy() || player.getLocation() == Location.DUNGEONEERING) {
            player.sendMessage("Close open interfaces and leave Dungeoneering before claiming Journey rewards.");
            return;
        }
        if (!refresh(player)) {
            player.sendMessage("Journey is unavailable; contact staff if this persists.");
            return;
        }
        JourneyProgress s = player.getCollectionLog2().getJourney();
        if (s.pendingTickets() == 0) {
            player.sendMessage("No Journey rewards are awaiting collection.");
            return;
        }
        if (!ItemDefinition.forId(JourneyRewards.ITEM_ID).isStackable()) {
            player.sendMessage("Journey ticket definition is invalid. Please contact staff.");
            return;
        }
        JourneyRewards.Claim claim = JourneyRewards.plan(player.getInventory().getItems(), s.pendingTickets());
        if (claim == null) {
            player.sendMessage("Make room for PvM tickets. Your Journey rewards remain available.");
            return;
        }
        if (!s.claim(claim.amount)) return;
        player.getInventory().setItems(claim.items);
        player.getInventory().refreshItems();
        player.sendMessage("You claimed " + claim.amount + " Journey PvM tickets; " + s.pendingTickets() + " remain.");
    }
}
