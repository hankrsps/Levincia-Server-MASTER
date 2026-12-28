package com.ruse.world.content.progressionzone;

import com.ruse.model.Item;
import com.ruse.model.Locations;
import com.ruse.world.content.ascendant.InventoryChanges;
import com.ruse.world.content.ascendant.InventoryPlan;
import com.ruse.world.content.startertasks.StarterTasks;
import com.ruse.world.content.transportation.TeleportHandler;
import com.ruse.world.content.transportation.TeleportType;
import com.ruse.world.entity.impl.player.Player;

public class ProgressionZone {
    private static final ZoneData.Monsters[] PHASES = ZoneData.Monsters.values();
    private static final int[] GOALS = java.util.Arrays.stream(PHASES)
            .mapToInt(ZoneData.Monsters::getAmountToKill).toArray();
    private static final int REWARD_SLOTS = java.util.Arrays.stream(PHASES)
            .mapToInt(phase -> phase.getRewards().length).max().orElse(0);

    private static void normalize(Player player) {
        boolean[] complete = ProgressionState.normalizeCompleted(player.getZonesComplete(), PHASES.length);
        int[] counts = ProgressionState.normalizeKills(player.getProgressionZones(), complete, GOALS);
        if (complete != player.getZonesComplete()) player.setZonesComplete(complete);
        if (counts != player.getProgressionZones()) player.setProgressionZones(counts);
    }

    public static ZoneData.Monsters getCurrentZone(Player player) {
        normalize(player);
        int index = ProgressionState.firstIncomplete(player.getZonesComplete());
        // Maintain the existing destination for players who have finished all phases.
        return PHASES[index < 0 ? PHASES.length - 1 : index];
    }

    public static void teleport(Player player) {
        ZoneData.Monsters phase = getCurrentZone(player);
        TeleportHandler.teleportPlayer(player, phase.getCoords().copy(), TeleportType.NORMAL);
        if (ProgressionState.firstIncomplete(player.getZonesComplete()) < 0) {
            player.sendMessage("You have completed all progression zones. You can revisit the final zone.");
        } else {
            player.sendMessage("You have been teleported to the " + phase.getName() + " Zone.");
            player.sendMessage("@blu@Once you complete the zone, you will advance to the next phase!");
        }
    }

    public static void teleport(Player player, boolean alternate) {
        // No alternate destination is currently defined.
    }

    public static void handleKill(Player player, int npcId) {
        synchronized (player) {
            ZoneData.Monsters monster = ZoneData.Monsters.forID(npcId);
            if (monster == null) return;
            normalize(player);
            int index = monster.ordinal();
            if (index != ProgressionState.firstIncomplete(player.getZonesComplete())) return;
            int before = player.getProgressionZones()[index];
            int credit = 1;
            if (player.getSummoning() != null && player.getSummoning().getFamiliar() != null
                    && player.getSummoning().getFamiliar().getSummonNpc() != null
                    && player.getSummoning().getFamiliar().getSummonNpc().getId() == 302) credit = 2;
            if (ProgressionState.recordKill(player.getProgressionZones(), player.getZonesComplete(),
                    GOALS, index, credit)) {
                if (!completePending(player, index) && before < GOALS[index]) {
                    player.sendMessage("Phase complete! Free inventory space and use ::claimprogress to collect your rewards.");
                }
            }
            updateInterface(player);
        }
    }

    public static void claimPending(Player player) {
        synchronized (player) {
            if (!player.isRegistered() || player.isDying() || player.newPlayer() || player.isPlayerLocked()
                    || player.busy() || player.getConstitution() <= 0
                    || (player.getLocation() != Locations.Location.HOME_BANK
                        && player.getLocation() != Locations.Location.PROGRESSION_ZONES)) {
                player.sendMessage("Claim earned zone rewards at home bank or the progression zone, outside other interfaces.");
                return;
            }
            normalize(player);
            int index = ProgressionState.firstIncomplete(player.getZonesComplete());
            if (index < 0 || player.getProgressionZones()[index] < GOALS[index]) {
                player.sendMessage("You have no pending progression rewards.");
                return;
            }
            if (!completePending(player, index))
                player.sendMessage("Make enough inventory space for the entire phase reward, then try again.");
            updateInterface(player);
        }
    }

    private static boolean completePending(Player player, int index) {
        if (player.busy() || player.isDying() || player.getConstitution() <= 0 || !player.isRegistered()) return false;
        InventoryPlan plan = InventoryChanges.snapshot(player);
        ZoneData.Monsters monster = PHASES[index];
        for (Item reward : monster.getRewards())
            if (!InventoryChanges.add(plan, reward.getId(), reward.getAmount())) return false;
        InventoryChanges.commit(player, plan);
        player.getZonesComplete()[index] = true;
        player.getInventory().refreshItems();
        player.sendMessage("You have completed " + monster.getName() + " and received all phase rewards.");
        int next = ProgressionState.firstIncomplete(player.getZonesComplete());
        if (next < 0) {
            StarterTasks.doProgress(player, StarterTasks.StarterTask.COMPLETE_STARTER_ZONE);
            player.sendMessage("@blu@You completed all progression zones!");
        } else if (player.getLocation() == Locations.Location.PROGRESSION_ZONES) {
            ZoneData.Monsters nextPhase = PHASES[next];
            TeleportHandler.teleportPlayer(player, nextPhase.getCoords().copy(), TeleportType.NORMAL);
            player.sendMessage("@red@You unlocked " + nextPhase.getName() + ".");
        } else player.sendMessage("Next phase unlocked. Use ::train when ready.");
        return true;
    }

    public static void updateInterface(Player player) {
        if (player.getLocation() != Locations.Location.PROGRESSION_ZONES) return;
        ZoneData.Monsters monster = getCurrentZone(player);
        boolean finished = ProgressionState.firstIncomplete(player.getZonesComplete()) < 0;
        Item[] rewards = monster.getRewards();
        for (int i = 0; i < REWARD_SLOTS; i++) {
            player.getPacketSender().sendItemOnInterface(112006 + i,
                    !finished && i < rewards.length ? rewards[i].copy() : new Item(-1, 0));
        }
        int target = monster.getAmountToKill();
        int amount = player.getProgressionZones()[monster.ordinal()];
        int percentage = ProgressionState.percent(amount, target);
        player.getPacketSender().sendString(112002, finished ? "Progression complete" : monster.getName());
        player.getPacketSender().sendProgressBar(112004, 0, percentage, 0);
        player.getPacketSender().sendString(112005, percentage + "% (" + amount + "/" + target + ")");
        player.getPacketSender().sendWalkableInterface(112000, true);
    }

}
