package com.ruse.world.content.economy;

import com.ruse.model.Item;
import com.ruse.model.container.impl.Inventory;
import com.ruse.model.definitions.ItemDefinition;

/** Shared adapter for economy actions executed on the normal game packet thread. */
public final class EconomyInventory {
    private EconomyInventory() {}

    public static Item[] plan(Inventory inventory, Item[] inputs, Item reward) {
        return EconomyTransaction.plan(inventory.getItems(), inputs, reward,
                id -> ItemDefinition.forId(id).isStackable());
    }

    public static void commit(Inventory inventory, Item[] next) {
        inventory.setItems(next);
        inventory.refreshItems();
    }
}
