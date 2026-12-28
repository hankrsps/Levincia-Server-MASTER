package com.ruse.world.content.ascendant;

import java.util.function.IntPredicate;

/** Pure, all-or-nothing inventory changes; never mutates its input. */
public final class InventoryPlan {
    private final int[] ids;
    private final int[] amounts;
    public InventoryPlan(int[] ids, int[] amounts) {
        if (ids == null || amounts == null || ids.length != amounts.length || ids.length != 28)
            throw new IllegalArgumentException("Invalid inventory snapshot");
        this.ids = ids.clone(); this.amounts = amounts.clone();
        for (int i = 0; i < 28; i++) {
            if (this.ids[i] <= 0 || this.amounts[i] <= 0) { this.ids[i] = -1; this.amounts[i] = 0; }
        }
    }
    public int[] ids() { return ids.clone(); }
    public int[] amounts() { return amounts.clone(); }
    public boolean remove(int id, int amount) {
        if (id <= 0 || amount <= 0) return false;
        long total = 0;
        for (int i = 0; i < ids.length; i++) if (ids[i] == id) total += amounts[i];
        if (total < amount) return false;
        for (int i = 0; i < ids.length && amount > 0; i++) if (ids[i] == id) {
            int used = Math.min(amount, amounts[i]); amounts[i] -= used; amount -= used;
            if (amounts[i] == 0) ids[i] = -1;
        }
        return true;
    }
    private int free() {
        for (int i = 0; i < ids.length; i++) if (ids[i] <= 0) return i;
        return -1;
    }
    public boolean add(int id, int amount, IntPredicate stackable) {
        if (id <= 0 || amount <= 0) return false;
        if (stackable.test(id)) {
            long total = amount;
            int slot = -1;
            for (int i = 0; i < ids.length; i++) if (ids[i] == id) {
                total += amounts[i]; if (slot < 0) slot = i;
            }
            if (total >= Integer.MAX_VALUE) return false;
            if (slot < 0) slot = free();
            if (slot < 0) return false;
            ids[slot] = id; amounts[slot] += amount;
            return true;
        }
        int spaces = 0;
        for (int existing : ids) if (existing <= 0) spaces++;
        if (amount > spaces) return false;
        for (int i = 0; i < amount; i++) { int slot = free(); ids[slot] = id; amounts[slot] = 1; }
        return true;
    }
}
