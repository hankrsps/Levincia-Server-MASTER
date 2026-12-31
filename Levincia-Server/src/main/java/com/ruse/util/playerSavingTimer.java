package com.ruse.util;

import com.ruse.world.World;
import com.ruse.world.entity.impl.player.Player;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.TimeUnit;

/** Stagger periodic character saves over game ticks instead of saving everybody at once. */
public class playerSavingTimer {

    private static final long SAVE_INTERVAL_MS = TimeUnit.MINUTES.toMillis(5);
    private static final long TICK_BUDGET_NS = TimeUnit.MILLISECONDS.toNanos(25);
    private static final int MAX_SAVES_PER_TICK = 5;
    private static final Deque<Player> pending = new ArrayDeque<>();

    public static long massSaveTimer = System.currentTimeMillis();

    public static synchronized void massSaving() {
        long now = System.currentTimeMillis();
        if (pending.isEmpty() && (now - massSaveTimer >= SAVE_INTERVAL_MS || now < massSaveTimer)) {
            World.getPlayers().forEach(pending::addLast);
            massSaveTimer = now;
        }

        long start = System.nanoTime();
        for (int count = 0; count < MAX_SAVES_PER_TICK && !pending.isEmpty(); count++) {
            Player player = pending.removeFirst();
            if (player.isRegistered()) {
                player.save();
            }
            // A slow filesystem must not make every game tick save an entire batch.
            if (System.nanoTime() - start >= TICK_BUDGET_NS) {
                break;
            }
        }
    }
}
