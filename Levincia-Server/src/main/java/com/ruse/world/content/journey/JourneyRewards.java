package com.ruse.world.content.journey;

import com.ruse.model.Item;

/** Calculates a new inventory with a bounded PVM-ticket claim. No input is mutated. */
public final class JourneyRewards {
    public static final int ITEM_ID = 5022;
    private JourneyRewards() {}

    public static Claim plan(Item[] original, long pending) {
        if (original == null || pending <= 0) return null;
        int stack = -1, empty = -1;
        long quantity = 0;
        for (int i = 0; i < original.length; i++) {
            Item slot = original[i];
            if (slot == null || slot.getId() <= 0 || slot.getAmount() <= 0) {
                if (empty == -1) empty = i;
            } else if (slot.getId() == ITEM_ID) {
                quantity += slot.getAmount();
                if (stack == -1) stack = i;
            }
        }
        long room = Integer.MAX_VALUE - quantity;
        int amount = (int) Math.min(pending, Math.max(0L, room));
        if (amount <= 0 || (stack == -1 && empty == -1)) return null;
        int index = stack == -1 ? empty : stack;
        Item[] next = original.clone();
        next[index] = new Item(ITEM_ID, amount + (stack == -1 ? 0 : original[stack].getAmount()));
        return new Claim(next, amount);
    }

    public static final class Claim {
        public final Item[] items;
        public final int amount;
        private Claim(Item[] items, int amount) {
            this.items = items;
            this.amount = amount;
        }
    }
}
