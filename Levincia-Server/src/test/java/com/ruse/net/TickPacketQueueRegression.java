package com.ruse.net;

import java.util.Arrays;
import java.util.concurrent.CountDownLatch;

public final class TickPacketQueueRegression {
    public static void main(String[] args) throws Exception {
        TickPacketQueue<Integer> queue = new TickPacketQueue<>(3);
        check(queue.offer(1, false), "ordinary packet accepted");
        check(queue.offer(2, true), "priority accepted");
        check(queue.offer(3, false), "third accepted");
        check(!queue.offer(4, true), "excess rejected");
        TickPacketQueue.Batch<Integer> batch = queue.drain();
        check(batch.messages.equals(Arrays.asList(2, 1, 3)), "stable priority order, no dropped valid packet");
        check(queue.offer(5, false), "new packet queued for next tick");
        check(batch.messages.size() == 3, "snapshot unchanged");
        check(queue.isCurrent(batch), "snapshot still valid");
        queue.clear();
        check(!queue.isCurrent(batch), "transition invalidates old snapshot");
        check(queue.drain().messages.isEmpty(), "clear removes new packets");

        TickPacketQueue<Integer> concurrent = new TickPacketQueue<>(50);
        CountDownLatch start = new CountDownLatch(1);
        Thread[] producers = new Thread[4];
        for (int i = 0; i < producers.length; i++) {
            producers[i] = new Thread(() -> {
                try {
                    start.await();
                    for (int j = 0; j < 100; j++) {
                        concurrent.offer(j, false);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            producers[i].start();
        }
        start.countDown();
        for (Thread producer : producers) {
            producer.join();
        }
        check(concurrent.drain().messages.size() == 50, "concurrent producers stay bounded");
        System.out.println("Tick packet queue regression: PASS");
    }

    private static void check(boolean result, String message) {
        if (!result) {
            throw new AssertionError(message);
        }
    }
}
