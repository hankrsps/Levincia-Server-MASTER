package com.ruse.world.content.ascendant;

/** Per-encounter phase machine. Monotone thresholds; four-tick telegraph. */
public final class RaidPulseState {
    public enum Event { NONE, WARN, RESOLVE }
    private int phase=1, pending=0, cooldown=0, lastWarningPhase=1;
    public int phase() { return phase; }
    public int radius() { return lastWarningPhase == 3 ? 2 : 1; }
    public Event tick(int health, int maximum) {
        if (health <= 0 || maximum <= 0) { pending=0; return Event.NONE; }
        int now = (long)health*100 <= (long)maximum*35 ? 3
                : (long)health*100 <= (long)maximum*70 ? 2 : 1;
        phase=Math.max(phase,now);
        if (pending > 0) {
            if (--pending == 0) { cooldown=lastWarningPhase==3?8:12; return Event.RESOLVE; }
            return Event.NONE;
        }
        if (phase == 1) return Event.NONE;
        if (phase > lastWarningPhase || cooldown <= 0) {
            lastWarningPhase=phase; pending=4; return Event.WARN;
        }
        cooldown--; return Event.NONE;
    }
    public int damage(int health, int maximum) {
        if (health <= 1 || maximum <= 0) return 0;
        long percent = lastWarningPhase == 3 ? 12 : 8;
        int damage = (int)Math.max(1L,(long)maximum*percent/100);
        return Math.min(health-1, damage); // staging hazard is nonlethal by itself
    }
}
