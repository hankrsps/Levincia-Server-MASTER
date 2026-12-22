package com.ruse.world.content.journey;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

public final class JourneyPersistenceRegression {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        Gson gson = new Gson();
        JourneyProgress initial = new JourneyProgress();
        for (int i=0; i<10; i++) initial.recordBossKill("HANTO", 20812L);
        initial.updateMilestones(3,25);
        JsonObject saved = gson.toJsonTree(initial).getAsJsonObject();
        JourneyProgress loaded = JourneyPersistence.load(saved, gson);
        check(!loaded.suspended() && loaded.valid(), "valid account save");
        check(loaded.dailyKills() == 10 && loaded.pendingTickets() == initial.pendingTickets()
                && loaded.highestBossLogs() == 3, "progress and pending balances round trip");
        loaded.updateMilestones(3,25);
        loaded.recordBossKill("HANTO", 20812L);
        check(loaded.pendingTickets() == initial.pendingTickets(), "no duplicate payout after reload");
        check(loaded.claim(100), "claim stored tickets");
        JourneyProgress afterClaim = JourneyPersistence.load(gson.toJsonTree(loaded), gson);
        check(afterClaim.pendingTickets() == loaded.pendingTickets(), "claim state survives reload");
        saved.remove("pendingTickets");
        check(JourneyPersistence.load(saved, gson).suspended(), "incomplete record suspends");
        saved.addProperty("pendingTickets", -1L);
        check(JourneyPersistence.load(saved, gson).suspended(), "corrupt balance suspends");
        System.out.println("Journey persistence regression passed");
    }
}
