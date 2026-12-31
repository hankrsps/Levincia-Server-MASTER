package com.ruse.world.content.raids.system;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

public final class RaidRunStateRegression {
    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) throws InterruptedException {
        RaidRunState first = new RaidRunState();
        RaidRunState second = new RaidRunState();
        require(!first.claimCompletion(), "never started");
        first.entered(true);
        second.entered(true);

        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger wins = new AtomicInteger();
        List<Thread> workers = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            Thread worker = new Thread(() -> {
                try {
                    start.await();
                    if (first.claimCompletion()) wins.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            worker.start();
            workers.add(worker);
        }
        start.countDown();
        for (Thread worker : workers) worker.join();
        require(wins.get() == 1, "exactly one successful completion claim");
        require(!first.active() && !first.claimCompletion(), "completed raid cannot reward again");
        require(second.active() && second.claimCompletion(), "unrelated raid still has its own completion");
        first.entered(true);
        first.entered(false);
        require(!first.claimCompletion(), "failed raid cannot award completion");
        System.out.println("RaidRunStateRegression PASS");
    }
}
