package com.ruse.net;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Bounded, thread-safe input buffer. The game thread receives a finite snapshot
 * each tick; packets arriving while it processes that snapshot wait for the next.
 */
final class TickPacketQueue<T> {
    private final int limit;
    private final Deque<T> priority = new ArrayDeque<>();
    private final Deque<T> ordinary = new ArrayDeque<>();
    private long generation;

    TickPacketQueue(int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("Packet limit must be positive");
        }
        this.limit = limit;
    }

    synchronized boolean offer(T message, boolean prioritized) {
        if (message == null || priority.size() + ordinary.size() >= limit) {
            return false;
        }
        (prioritized ? priority : ordinary).addLast(message);
        return true;
    }

    synchronized Batch<T> drain() {
        List<T> messages = new ArrayList<>(priority.size() + ordinary.size());
        messages.addAll(priority);
        messages.addAll(ordinary);
        priority.clear();
        ordinary.clear();
        return new Batch<>(messages, generation);
    }

    synchronized void clear() {
        priority.clear();
        ordinary.clear();
        generation++;
    }

    synchronized boolean isCurrent(Batch<T> batch) {
        return batch.generation == generation;
    }

    static final class Batch<T> {
        final List<T> messages;
        private final long generation;

        private Batch(List<T> messages, long generation) {
            this.messages = messages;
            this.generation = generation;
        }
    }
}
