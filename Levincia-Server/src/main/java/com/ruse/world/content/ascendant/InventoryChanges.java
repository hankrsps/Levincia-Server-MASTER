package com.ruse.world.content.ascendant;

import com.ruse.model.Item;
import com.ruse.model.definitions.ItemDefinition;
import com.ruse.world.entity.impl.player.Player;

/** Adapter used on the game thread while synchronized on the player. */
public final class InventoryChanges {
    private InventoryChanges() {}
    public static InventoryPlan snapshot(Player p) {
        Item[] items = p.getInventory().getItems();
        int[] ids = new int[items.length], amounts = new int[items.length];
        for (int i = 0; i < items.length; i++) {
            if (items[i] == null) { ids[i] = -1; continue; }
            ids[i] = items[i].getId(); amounts[i] = items[i].getAmount();
        }
        return new InventoryPlan(ids, amounts);
    }
    public static boolean add(InventoryPlan plan, int id, int amount) {
        if (id <= 0 || id >= ItemDefinition.getMaxAmountOfItems()) return false;
        ItemDefinition def = ItemDefinition.forId(id);
        if (def == null || def.getId() != id) return false;
        return plan.add(id, amount, ignored -> def.isStackable());
    }
    public static void commit(Player player, InventoryPlan plan) {
        int[] ids = plan.ids(), amounts = plan.amounts();
        Item[] original = player.getInventory().getItems();
        Item[] result = original.clone();
        for (int i = 0; i < result.length; i++) {
            Item current = original[i];
            if (current == null || current.getId() != ids[i] || current.getAmount() != amounts[i])
                result[i] = new Item(ids[i], amounts[i]);
        }
        player.getInventory().setItems(result);
    }
}
