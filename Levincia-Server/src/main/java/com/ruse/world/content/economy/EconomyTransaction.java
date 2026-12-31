package com.ruse.world.content.economy;

import com.ruse.model.Item;
import java.util.function.IntPredicate;

/** Inventory-only transaction planner. Never changes the caller's slots or item objects. */
public final class EconomyTransaction {
    private EconomyTransaction() {}

    public static Item[] plan(Item[] original, Item[] inputs, Item output, IntPredicate stackable) {
        if (original == null || inputs == null || stackable == null) return null;
        Item[] next = original.clone();
        for (Item input : inputs) {
            if (input == null || input.getId() <= 0 || input.getAmount() <= 0
                    || !remove(next, input.getId(), input.getAmount())) return null;
        }
        if (output != null && !add(next, output, stackable.test(output.getId()))) return null;
        return next;
    }

    private static boolean remove(Item[] items, int id, int amount) {
        for (int slot = 0; slot < items.length && amount > 0; slot++) {
            Item item = items[slot];
            if (empty(item) || item.getId() != id) continue;
            int removed = Math.min(amount, item.getAmount());
            int remaining = item.getAmount() - removed;
            items[slot] = remaining == 0 ? new Item(-1, 0) : new Item(id, remaining);
            amount -= removed;
        }
        return amount == 0;
    }

    private static boolean add(Item[] items, Item output, boolean stackable) {
        int id = output.getId(), amount = output.getAmount();
        if (id <= 0 || amount <= 0) return false;
        if (stackable) {
            long total = amount;
            int stack = -1;
            for (int i = 0; i < items.length; i++) {
                if (!empty(items[i]) && items[i].getId() == id) {
                    total += items[i].getAmount();
                    if (stack == -1) stack = i;
                }
            }
            if (total > Integer.MAX_VALUE) return false;
            if (stack >= 0) {
                items[stack] = new Item(id, items[stack].getAmount() + amount);
                return true;
            }
            for (int i = 0; i < items.length; i++) {
                if (empty(items[i])) {
                    items[i] = new Item(id, amount);
                    return true;
                }
            }
            return false;
        }
        // Loop over inventory slots, not requested quantity.
        for (int i = 0; i < items.length && amount > 0; i++) {
            if (empty(items[i])) {
                items[i] = new Item(id, 1);
                amount--;
            }
        }
        return amount == 0;
    }

    private static boolean empty(Item item) {
        return item == null || item.getId() <= 0 || item.getAmount() <= 0;
    }
}
