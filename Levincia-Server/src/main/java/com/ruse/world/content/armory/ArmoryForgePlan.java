package com.ruse.world.content.armory;

import com.ruse.model.Item;

/** Calculates a complete inventory replacement, without mutating the original. */
public final class ArmoryForgePlan {
    private ArmoryForgePlan() {}

    public static Item[] plan(Item[] original, int currency, int cost, int input, int output) {
        if (original == null || currency <= 0 || cost <= 0 || output <= 0
                || input < 0 || currency == input || currency == output || input == output) {
            return null;
        }
        // Shallow clone: untouched Item instances keep their metadata; changed slots
        // receive fresh instances. A failed plan never changes any live slot.
        Item[] next = original.clone();
        if (!remove(next, currency, cost) || (input != 0 && !remove(next, input, 1))) {
            return null;
        }
        for (int slot = 0; slot < next.length; slot++) {
            Item item = next[slot];
            if (item == null || item.getId() <= 0 || item.getAmount() <= 0) {
                next[slot] = new Item(output, 1);
                return next;
            }
        }
        return null;
    }

    private static boolean remove(Item[] items, int id, int amount) {
        for (int slot = 0; slot < items.length && amount > 0; slot++) {
            Item item = items[slot];
            if (item == null || item.getId() != id || item.getAmount() <= 0) {
                continue;
            }
            int removed = Math.min(amount, item.getAmount());
            int left = item.getAmount() - removed;
            items[slot] = left == 0 ? new Item(-1, 0) : new Item(id, left);
            amount -= removed;
        }
        return amount == 0;
    }
}
