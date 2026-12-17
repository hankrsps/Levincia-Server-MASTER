package com.ruse.world.content.arenas;

import static com.ruse.world.content.arenas.ArenaRules.*;

/** Saved per character. Fail closed on malformed data; UTC daily bonus limits. */
public final class ArenaLedger {
    private long day = -1, lastInvasion;
    private int dungeonPoints, invasionPoints, bestWave, invasions;
    private boolean blocked;
    public synchronized int bestWave() { return bestWave; }
    public synchronized int invasions() { return invasions; }
    public synchronized boolean blocked() { return blocked; }

    private boolean roll(long now) {
        if (blocked || now <= 0) return false;
        long next = Math.floorDiv(now, DAY);
        if (day > next) return false;
        if (next > day) { day = next; dungeonPoints = invasionPoints = 0; }
        return true;
    }
    public synchronized int dungeonRemaining(long now) { return roll(now) ? DUNGEON_CAP - dungeonPoints : 0; }
    public synchronized int invasionRemaining(long now) { return roll(now) ? INVASION_CAP - invasionPoints : 0; }

    /** Caller only invokes this after an authenticated wave clear, once per run/wave. */
    public synchronized int completedWave(long now, int wave, int balance) {
        if (!roll(now) || wave < 1 || wave > MAX_WAVE) return 0;
        bestWave = Math.max(bestWave, wave);
        if (!milestone(wave) || dungeonPoints >= DUNGEON_CAP || balance < 0 || balance == Integer.MAX_VALUE) return 0;
        dungeonPoints++;
        return 1;
    }
    /** The event start timestamp is unique and persisted; even repeated completion cannot pay twice. */
    public synchronized int completedInvasion(long now, long event, int balance) {
        if (!roll(now) || event <= lastInvasion || event <= 0 || event > now || now - event > INVASION_LIMIT + LOBBY_TIME) return 0;
        lastInvasion = event;
        if (invasions < Integer.MAX_VALUE) invasions++;
        int points = Math.min(2, INVASION_CAP - invasionPoints);
        if (balance < 0 || balance > Integer.MAX_VALUE - points) return 0;
        invasionPoints += points;
        return points;
    }
    public synchronized String encode() {
        if (blocked) return "blocked";
        return "1|" + day + "|" + dungeonPoints + "|" + invasionPoints + "|" + bestWave + "|" + invasions + "|" + lastInvasion;
    }
    public static ArenaLedger decode(String text) {
        ArenaLedger ledger = new ArenaLedger();
        try {
            String[] a = text.split("\\|", -1);
            if (a.length != 7 || !a[0].equals("1")) throw new IllegalArgumentException();
            ledger.day = Long.parseLong(a[1]); ledger.dungeonPoints = Integer.parseInt(a[2]);
            ledger.invasionPoints = Integer.parseInt(a[3]); ledger.bestWave = Integer.parseInt(a[4]);
            ledger.invasions = Integer.parseInt(a[5]); ledger.lastInvasion = Long.parseLong(a[6]);
            if (ledger.day < -1 || ledger.dungeonPoints < 0 || ledger.dungeonPoints > DUNGEON_CAP
                    || ledger.invasionPoints < 0 || ledger.invasionPoints > INVASION_CAP
                    || ledger.bestWave < 0 || ledger.bestWave > MAX_WAVE || ledger.invasions < 0
                    || ledger.lastInvasion < 0 || (ledger.day == -1 && (ledger.bestWave != 0
                    || ledger.invasions != 0 || ledger.lastInvasion != 0 || ledger.dungeonPoints != 0 || ledger.invasionPoints != 0))
                    || (ledger.lastInvasion == 0) != (ledger.invasions == 0)
                    || (ledger.lastInvasion > 0 && Math.floorDiv(ledger.lastInvasion, DAY) > ledger.day))
                throw new IllegalArgumentException();
            return ledger;
        } catch (RuntimeException e) {
            ledger = new ArenaLedger(); ledger.blocked = true; return ledger;
        }
    }
}
