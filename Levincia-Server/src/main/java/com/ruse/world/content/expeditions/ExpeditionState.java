package com.ruse.world.content.expeditions;

import static com.ruse.world.content.expeditions.ExpeditionRules.*;

/**
 * Account-local expedition ledger. Only one chosen, ordered route and one
 * reward per UTC week. All state is encoded with the normal character save.
 */
public final class ExpeditionState {
    public enum KillResult { IGNORED, COUNTED, STAGE_COMPLETE, FINISHED }

    private long week;
    private Tier tier;
    private int stage, progress, completions;
    private long startedAt, finishedAt;
    private boolean claimed, blocked;
    private final long[] best = new long[Tier.values().length * STAGES];

    /** Forward-only rollover: do not allow a backwards server clock to reopen a claimed week. */
    private boolean advance(long now) {
        long current = weekOf(now);
        if (blocked || now < 0 || current < week) return false;
        if (current > week) {
            week = current;
            tier = null;
            stage = progress = 0;
            startedAt = finishedAt = 0;
            claimed = false;
        }
        return true;
    }

    public synchronized boolean start(long now, Tier chosen) {
        if (!advance(now) || chosen == null || tier != null) return false;
        tier = chosen;
        startedAt = now;
        return true;
    }

    public synchronized KillResult recordKill(long now, int npcId) {
        if (!advance(now) || tier == null || stage == STAGES || now < startedAt
                || npcId != target(tier, week, stage).npcId) return KillResult.IGNORED;
        if (++progress < tier.killsPerStage) return KillResult.COUNTED;
        progress = 0;
        stage++;
        if (stage < STAGES) return KillResult.STAGE_COMPLETE;
        finishedAt = now;
        if (completions < Integer.MAX_VALUE) completions++;
        long elapsed = Math.max(1, now - startedAt);
        int index = recordIndex(tier, week);
        if (best[index] == 0 || elapsed < best[index]) best[index] = elapsed;
        return KillResult.FINISHED;
    }

    /** Return point amount, and take the claim, only with room in the existing balance. */
    public synchronized int claim(long now, int existingBalance) {
        if (!advance(now) || tier == null || stage != STAGES || claimed || now < finishedAt
                || existingBalance < 0 || existingBalance > Integer.MAX_VALUE - tier.bonusBossPoints) return 0;
        claimed = true;
        return tier.bonusBossPoints;
    }

    public synchronized View view(long now) {
        boolean ready = advance(now);
        return new View(ready, blocked, week, tier, stage, progress, claimed,
                completions, startedAt, finishedAt, best.clone());
    }

    public static final class View {
        public final boolean ready, blocked, claimed;
        public final long week, startedAt, finishedAt;
        public final Tier tier;
        public final int stage, progress, completions;
        private final long[] best;
        private View(boolean ready, boolean blocked, long week, Tier tier, int stage, int progress,
                     boolean claimed, int completions, long startedAt, long finishedAt, long[] best) {
            this.ready = ready; this.blocked = blocked; this.week = week; this.tier = tier;
            this.stage = stage; this.progress = progress; this.claimed = claimed;
            this.completions = completions; this.startedAt = startedAt; this.finishedAt = finishedAt;
            this.best = best;
        }
        public long bestTime(Tier tier, int rotation) {
            if (tier == null || rotation < 0 || rotation >= STAGES) throw new IllegalArgumentException("Invalid record");
            return best[tier.ordinal() * STAGES + rotation];
        }
        public boolean completed() { return tier != null && stage == STAGES; }
        public long elapsed(long now) {
            if (tier == null) return 0;
            return Math.max(0, (completed() ? finishedAt : now) - startedAt);
        }
    }

    /** Strict numeric encoding avoids Gson reflecting or mutating private fields. */
    public synchronized String encode() {
        if (blocked) return "blocked";
        StringBuilder s = new StringBuilder("1|").append(week).append('|')
                .append(tier == null ? "NONE" : tier.name()).append('|').append(stage)
                .append('|').append(progress).append('|').append(startedAt).append('|').append(finishedAt)
                .append('|').append(claimed ? 1 : 0).append('|').append(completions).append('|');
        for (int i = 0; i < best.length; i++) {
            if (i > 0) s.append(',');
            s.append(best[i]);
        }
        return s.toString();
    }

    /** A missing property is a fresh ledger. A malformed one fails closed, never reissues rewards. */
    public static ExpeditionState decode(String saved) {
        if (saved == null) return new ExpeditionState();
        try {
            if (saved.length() > 512) throw new IllegalArgumentException();
            String[] p = saved.split("\\|", -1);
            if (p.length != 10 || !"1".equals(p[0])) throw new IllegalArgumentException();
            ExpeditionState s = new ExpeditionState();
            s.week = Long.parseLong(p[1]);
            s.tier = "NONE".equals(p[2]) ? null : Tier.valueOf(p[2]);
            s.stage = Integer.parseInt(p[3]);
            s.progress = Integer.parseInt(p[4]);
            s.startedAt = Long.parseLong(p[5]);
            s.finishedAt = Long.parseLong(p[6]);
            if (!"0".equals(p[7]) && !"1".equals(p[7])) throw new IllegalArgumentException();
            s.claimed = "1".equals(p[7]);
            s.completions = Integer.parseInt(p[8]);
            String[] records = p[9].split(",", -1);
            if (s.week < 0 || s.week > 10_000_000 || s.completions < 0 || records.length != s.best.length) throw new IllegalArgumentException();
            int recordCount = 0;
            for (int i = 0; i < records.length; i++) {
                s.best[i] = Long.parseLong(records[i]);
                if (s.best[i] < 0 || s.best[i] > WEEK_MS) throw new IllegalArgumentException();
                if (s.best[i] > 0) recordCount++;
            }
            if (recordCount > s.completions || (s.completions > 0 && recordCount == 0)) throw new IllegalArgumentException();
            if (s.tier == null) {
                if (s.stage != 0 || s.progress != 0 || s.startedAt != 0 || s.finishedAt != 0 || s.claimed)
                    throw new IllegalArgumentException();
            } else {
                if (s.stage < 0 || s.stage > STAGES || s.progress < 0 || s.progress >= s.tier.killsPerStage
                        || s.startedAt <= 0 || weekOf(s.startedAt) != s.week) throw new IllegalArgumentException();
                if (s.stage < STAGES) {
                    if (s.finishedAt != 0 || s.claimed) throw new IllegalArgumentException();
                } else if (s.progress != 0 || s.completions == 0 || s.finishedAt < s.startedAt
                        || weekOf(s.finishedAt) != s.week || s.best[recordIndex(s.tier, s.week)] == 0
                        || s.best[recordIndex(s.tier, s.week)] > Math.max(1, s.finishedAt - s.startedAt)) {
                    throw new IllegalArgumentException();
                }
            }
            return s;
        } catch (RuntimeException e) {
            ExpeditionState s = new ExpeditionState();
            s.blocked = true;
            return s;
        }
    }
}
