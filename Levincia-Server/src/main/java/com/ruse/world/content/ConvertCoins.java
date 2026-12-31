package com.ruse.world.content;

import com.ruse.model.Item;
import com.ruse.world.content.economy.EconomyInventory;
import com.ruse.world.entity.impl.player.Player;

public class ConvertCoins {
    public static void convertMillCoins(Player player) {
        Item[] next = EconomyInventory.plan(player.getInventory(),
                new Item[]{new Item(5021, 1)}, new Item(995, 1_000_000));
        if (next == null) {
            player.sendMessage("You need a 1m ticket, inventory space, and room in your coin stack.");
            return;
        }
        EconomyInventory.commit(player.getInventory(), next);
        player.sendMessage("You have successfully converted your 1m ticket into 1,000,000 coins!");
    }
}
