package com.ruse.world.content.startertasks;

import com.ruse.model.Item;
import com.ruse.world.entity.impl.player.Player;
import lombok.Getter;
import java.util.HashMap;
import java.util.Map;

public class StarterTasks {

    public static void doProgress(Player player, StarterTask startertask) {
        doProgress(player, startertask, 1);
    }

    public static void doProgress(Player player, StarterTask startertask, int amount) {
        if (amount <= 0) return;
        int index = startertask.ordinal();
        int current = player.getStarterTasks().getAmountRemaining(index);
        if (current >= startertask.getAmount() || player.getStarterTasks().isComplete(index)) return;
        int updated = (int) Math.min(startertask.getAmount(), (long) current + amount);
        player.getStarterTasks().setAmountRemaining(index, updated);
        if (updated == startertask.getAmount()) {
            player.getPacketSender().sendMessage("[Starter Task] @blu@" + startertask.getDescription()
                    + " @bla@completed, claim your reward!");
        }
    }

    public static void claimReward(Player player, StarterTask startertask) {
        int index = startertask.ordinal();
        if (player.getStarterTasks().isComplete(index)) {
            player.getPacketSender().sendMessage("You have already claimed this reward.");
            return;
        }
        if (player.getStarterTasks().getAmountRemaining(index) < startertask.getAmount()) {
            player.getPacketSender().sendMessage("You have yet to complete this task!");
            return;
        }
        Map<Integer, Long> rewards = new HashMap<>();
        for (Item item : startertask.getRewards()) {
            if (item != null && item.getId() > 0 && item.getAmount() > 0) {
                rewards.merge(item.getId(), (long) item.getAmount(), Long::sum);
            }
        }
        long slots = 0;
        for (Map.Entry<Integer, Long> entry : rewards.entrySet()) {
            int id = entry.getKey();
            long amount = entry.getValue();
            int current = player.getInventory().getAmount(id);
            if (amount + current >= Integer.MAX_VALUE) {
                player.getPacketSender().sendMessage("Make space in your reward stack and try again.");
                return;
            }
            if (new Item(id).getDefinition().isStackable()) {
                if (current == 0) slots++;
            } else {
                slots += amount;
            }
        }
        if (slots > player.getInventory().getFreeSlots()) {
            player.getPacketSender().sendMessage("Free enough inventory space, then claim your reward again.");
            return;
        }
        for (Map.Entry<Integer, Long> reward : rewards.entrySet()) {
            player.getInventory().add(reward.getKey(), reward.getValue().intValue());
        }
        player.getStarterTasks().setComplete(index, true);
        player.getPacketSender().sendMessage("Your task rewards have been added to your inventory.");
        player.getStarterTasks().openInterface();
    }

    public static void reset(Player player, StarterTask startertask) {
            if (!player.getStarterTasks().isComplete(startertask.ordinal())) {
                player.getStarterTasks().setAmountRemaining(startertask.ordinal(), 0);
            }
    }


    public static int getMaxTasks() {
        return StarterTask.values().length;
    }

    @Getter
    public enum StarterTask {
        //
        CLAIM_VOTES("Claim vote scrolls", 5, new Item(9650, 1),  new Item(23020, 1), new Item(12855, 50000)),
        //
        COMPLETE_STARTER_ZONE("Complete Starter zone", 1,  new Item(9650, 1), new Item(20489, 3)),
        //
        EASY_TASKS("Complete Easy Slayer tasks", 5,new Item(9650, 1),   new Item(12855, 50000)),
        //
        USE_LAMPS("Rub Experience lamps", 20, new Item(9650, 1),  new Item(11137, 5),   new Item(22219, 2)),
        //
        OPEN_BOXES("Open boxes of any kind", 500, new Item(9650, 1),  new Item(19114, 50)),
        //
        UPGRADE_ITEMS("Upgrade any item", 100,new Item(9650, 1),   new Item(22219, 5)),
        //
        KILL_GLOBALS("Kill Global bosses", 5, new Item(9650, 1),  new Item(23229, 5), new Item(12855, 50000)),
        //
        ISLAND_RAIDS("Complete Legend Raids", 1,  new Item(9650, 1), new Item(18404, 1),   new Item(22219, 1)),
        //
        PEST_CONTROL("Complete run of Pest control", 3,  new Item(9650, 1), new Item(15288, 1)),
        //
        CONTRIBUTE_PERKS("Contribute towards Server perks", 100000, new Item(9650, 1),  new Item(12855, 50000)),

        ;

        private final String description;
        private final int amount;
        private final Item[] rewards;

        StarterTask( String description, int amount,
                    Item... rewards) {
            this.description = description;
            this.amount = amount;
            this.rewards = new Item[3];

            for (int i = 0 ; i < 3; i ++)
                this.rewards[i] = i < rewards.length ? rewards[i] : new Item(-1, 1);

        }


        public static StarterTask getTask(int ordinal) {
            for (StarterTask startertask : values())
                if (startertask.ordinal() == ordinal)
                    return startertask;
            return null;
        }

    }
}
