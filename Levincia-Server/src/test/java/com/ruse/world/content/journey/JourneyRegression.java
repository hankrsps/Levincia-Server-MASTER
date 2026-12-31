package com.ruse.world.content.journey;

import com.ruse.model.Item;
import java.time.LocalDate;

public final class JourneyRegression {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        long monday = LocalDate.of(2026, 12, 21).toEpochDay();
        check(JourneyProgress.monday(monday + 6) == monday, "Sunday belongs to the previous Monday");
        check(JourneyProgress.monday(monday + 7) == monday + 7, "Monday starts a new week");
        JourneyProgress s = new JourneyProgress();
        check(s.valid() && s.observe(monday), "new account");
        for (int i=0; i<10; i++) s.recordBossKill("HANTO", monday);
        check(s.dailyKills() == 10 && s.pendingTickets() == 100 && s.renown() == 10, "daily reward earned once");
        for (int i=0; i<65; i++) s.recordBossKill("HANTO", monday);
        check(s.weeklyKills() == 75 && s.weeklyBosses() == 1 && s.pendingTickets() == 100, "same boss cannot satisfy diversity");
        for (String boss : new String[]{"RADITZ","GOKU","VOLCANO"}) s.recordBossKill(boss, monday);
        check(s.weeklyAwarded() && s.pendingTickets() == 850, "weekly reward once");
        for (int i=0; i<5; i++) s.observe(monday);
        check(s.loginDays() == 1 && s.streak() == 1, "relog cannot count extra attendance");
        check(s.observe(monday+1) && s.dailyKills() == 0 && s.weeklyKills() == 75, "daily rollover preserves weekly totals");
        s.observe(monday+3);
        check(s.streak() == 1 && s.bestStreak() == 2 && s.loginDays() == 3, "flexible attendance and best streak");
        check(s.attendanceAwarded() && s.pendingTickets() == 1050, "attendance reward requires kills");
        check(!s.observe(monday+1) && s.pendingTickets() == 1050, "backward clock cannot reopen rewards");
        check(s.observe(monday+7) && s.weeklyKills() == 0 && s.weeklyBosses() == 0 && s.loginDays() == 1, "weekly rollover");
        check(s.pendingTickets() == 1050, "earned rewards survive period ends");
        check(s.claim(1000) && s.pendingTickets() == 50 && !s.claim(51), "bounded partial claim");
        check(!s.claim(0) && !s.claim(-10), "invalid claim");
        s.updateMilestones(5,50);
        long expected = 50+250+500+1000+100+250+500;
        check(s.pendingTickets() == expected && s.highestBossLogs() == 5, "retrospective milestones");
        s.updateMilestones(1,2); s.updateMilestones(5,50);
        check(s.pendingTickets() == expected, "high water mark prevents duplicate rewards");
        check(s.valid(), "progress invariants");

        JourneyProgress idle = new JourneyProgress();
        idle.observe(monday); idle.observe(monday+1); idle.observe(monday+2);
        check(!idle.attendanceAwarded() && idle.pendingTickets() == 0, "login-only accounts earn no currency");
        for (int i=0; i<10; i++) idle.recordBossKill("HANTO", monday+2);
        check(idle.attendanceAwarded() && idle.pendingTickets() == 300, "activity qualifies attendance");
        for (int i=10; i<100; i++) idle.recordBossKill("HANTO", monday+2);
        check(idle.lifetimeKills() == 100 && idle.pendingTickets() == 550, "first lifetime boss milestone");
        idle.suspend();
        idle.recordBossKill("HANTO", monday+2);
        check(idle.pendingTickets() == 550 && !idle.claim(1), "invalid data fails closed");

        Item[] full = {new Item(1,1), new Item(2,1)};
        check(JourneyRewards.plan(full, 100) == null, "full inventory retains reward");
        Item[] almostFull = {new Item(5022, Integer.MAX_VALUE - 20), new Item(2, 1)};
        JourneyRewards.Claim c = JourneyRewards.plan(almostFull, 100);
        check(c.amount == 20 && c.items[0].getAmount() == Integer.MAX_VALUE, "stack headroom bounds claim");
        check(almostFull[0].getAmount() == Integer.MAX_VALUE - 20, "planner does not mutate live inventory");
        check(JourneyRewards.plan(c.items, 80) == null, "max stack cannot receive tickets");
        c = JourneyRewards.plan(new Item[]{new Item(-1,0)}, 500);
        check(c.amount == 500 && c.items[0].getId() == 5022, "claim into empty slot");
        System.out.println("Journey regression passed");
    }
}
