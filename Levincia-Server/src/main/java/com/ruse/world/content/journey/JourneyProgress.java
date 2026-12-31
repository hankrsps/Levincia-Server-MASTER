package com.ruse.world.content.journey;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Set;

/**
 * Per-account progression. All dates are UTC epoch days; a week starts Monday.
 * Only server-side credited kills and stored achievements/logs create rewards.
 * Earned tickets are held until claimed; daily/weekly resets never erase them.
 */
public final class JourneyProgress {
    public static final int DAILY_KILLS = 10, WEEKLY_KILLS = 75, WEEKLY_BOSSES = 4;
    public static final int ATTENDANCE_DAYS = 3, ATTENDANCE_KILLS = 10;
    public static final int VERSION = 1;
    private static final long UNSET = Long.MIN_VALUE;
    private int version = VERSION;
    private boolean suspended;
    private long day = UNSET, week = UNSET;
    private int dailyKills, weeklyKills, loginDays, streak, bestStreak;
    private boolean weeklyAwarded, attendanceAwarded;
    private Set<String> weeklyBosses = new HashSet<>();
    private long lifetimeKills, renown, pendingTickets;
    private int highestBossLogs, highestAchievements;

    public static long today() { return LocalDate.now(ZoneOffset.UTC).toEpochDay(); }
    public static long monday(long epochDay) {
        return epochDay - Math.floorMod(epochDay + 3L, 7L);
    }

    /** Returns false during clock rollback rather than reopening an expired period. */
    public boolean observe(long now) {
        if (suspended || now < 0 || (day != UNSET && now < day)) return false;
        long nextWeek = monday(now);
        if (week != nextWeek) {
            week = nextWeek;
            weeklyKills = loginDays = 0;
            weeklyAwarded = attendanceAwarded = false;
            weeklyBosses.clear();
        }
        if (day != now) {
            streak = day != UNSET && now - day == 1 ? increment(streak) : 1;
            bestStreak = Math.max(bestStreak, streak);
            day = now;
            dailyKills = 0;
            loginDays++;
        }
        attendance();
        return true;
    }

    public void recordBossKill(String boss, long now) {
        if (boss == null || boss.isEmpty() || boss.length() > 80 || !observe(now)) return;
        if (lifetimeKills < Long.MAX_VALUE) lifetimeKills++;
        if (lifetimeKills == 100) earn(250, 25);
        if (lifetimeKills == 500) earn(750, 75);
        if (lifetimeKills == 2000) earn(2000, 200);
        if (dailyKills < DAILY_KILLS && ++dailyKills == DAILY_KILLS) earn(100, 10);
        if (weeklyKills < WEEKLY_KILLS) weeklyKills++;
        if (weeklyBosses.size() < WEEKLY_BOSSES) weeklyBosses.add(boss);
        if (!weeklyAwarded && weeklyKills >= WEEKLY_KILLS && weeklyBosses.size() >= WEEKLY_BOSSES) {
            weeklyAwarded = true;
            earn(750, 50);
        }
        attendance();
    }

    private void attendance() {
        if (!attendanceAwarded && loginDays >= ATTENDANCE_DAYS && weeklyKills >= ATTENDANCE_KILLS) {
            attendanceAwarded = true;
            earn(200, 20);
        }
    }

    /** Retrospective milestones for existing characters; high water marks never decrease. */
    public void updateMilestones(int bossLogs, int achievements) {
        if (suspended) return;
        if (bossLogs > highestBossLogs) {
            if (highestBossLogs < 1 && bossLogs >= 1) earn(250, 25);
            if (highestBossLogs < 3 && bossLogs >= 3) earn(500, 50);
            if (highestBossLogs < 5 && bossLogs >= 5) earn(1000, 100);
            highestBossLogs = bossLogs;
        }
        if (achievements > highestAchievements) {
            if (highestAchievements < 10 && achievements >= 10) earn(100, 15);
            if (highestAchievements < 25 && achievements >= 25) earn(250, 30);
            if (highestAchievements < 50 && achievements >= 50) earn(500, 60);
            highestAchievements = achievements;
        }
    }

    private void earn(int tickets, int reputation) {
        pendingTickets = saturatingAdd(pendingTickets, tickets);
        renown = saturatingAdd(renown, reputation);
    }

    private static int increment(int value) { return value < Integer.MAX_VALUE ? value + 1 : value; }
    private static long saturatingAdd(long value, int amount) {
        return value > Long.MAX_VALUE - amount ? Long.MAX_VALUE : value + amount;
    }

    public boolean claim(int amount) {
        if (suspended || amount <= 0 || amount > pendingTickets) return false;
        pendingTickets -= amount;
        return true;
    }

    public String rank() {
        if (renown >= 3000) return "Legend";
        if (renown >= 1500) return "Paragon";
        if (renown >= 750) return "Champion";
        if (renown >= 300) return "Vanguard";
        if (renown >= 100) return "Scout";
        return "Recruit";
    }

    public int dailyKills() { return dailyKills; }
    public int weeklyKills() { return weeklyKills; }
    public int weeklyBosses() { return weeklyBosses.size(); }
    public int loginDays() { return loginDays; }
    public int streak() { return streak; }
    public int bestStreak() { return bestStreak; }
    public long lifetimeKills() { return lifetimeKills; }
    public long pendingTickets() { return pendingTickets; }
    public long renown() { return renown; }
    public int highestBossLogs() { return highestBossLogs; }
    public int highestAchievements() { return highestAchievements; }
    public boolean weeklyAwarded() { return weeklyAwarded; }
    public boolean attendanceAwarded() { return attendanceAwarded; }
    public boolean suspended() { return suspended; }
    public void suspend() { suspended = true; }

    /** Never silently reset malformed persisted progress, which could re-award milestones. */
    public boolean valid() {
        if (version != VERSION || weeklyBosses == null || weeklyBosses.size() > WEEKLY_BOSSES
                || dailyKills < 0 || dailyKills > DAILY_KILLS || weeklyKills < 0 || weeklyKills > WEEKLY_KILLS
                || loginDays < 0 || loginDays > 7 || streak < 0 || bestStreak < streak
                || lifetimeKills < 0 || renown < 0 || pendingTickets < 0
                || highestBossLogs < 0 || highestAchievements < 0
                || weeklyBosses.size() > weeklyKills || weeklyKills < dailyKills) return false;
        for (String boss : weeklyBosses) if (boss == null || boss.isEmpty() || boss.length() > 80) return false;
        if (day == UNSET) return week == UNSET && loginDays == 0 && dailyKills == 0 && weeklyKills == 0
                && streak == 0 && bestStreak == 0 && !weeklyAwarded && !attendanceAwarded;
        return day >= 0 && week == monday(day) && loginDays >= 1 && streak >= 1
                && weeklyAwarded == (weeklyKills == WEEKLY_KILLS && weeklyBosses.size() == WEEKLY_BOSSES)
                && attendanceAwarded == (loginDays >= ATTENDANCE_DAYS && weeklyKills >= ATTENDANCE_KILLS);
    }
}
