package com.ruse.world.content.covenant;

import static com.ruse.world.content.covenant.CovenantRules.*;

/** Transient combat selections; only the aura cooldown persists across logout. */
public final class CovenantState {
    private Oath oath;
    private Aura aura;
    private long activeUntil, readyAt;
    private boolean blocked;

    public synchronized Oath oath() {return oath;}
    public synchronized void oath(Oath value) {oath=value;}
    public synchronized void clearOath() {oath=null;}
    public synchronized boolean blocked(){return blocked;}
    public synchronized Aura aura(long now) {
        if(now<=0 || now>=activeUntil || (aura!=null && now<activeUntil-AURA_DURATION)) {aura=null;activeUntil=0;}
        return aura;
    }
    public synchronized long remaining(long now){return aura(now)==null?0:Math.max(0,activeUntil-now);}
    public synchronized long cooldown(long now){return Math.max(0,readyAt-Math.max(0,now));}
    public synchronized boolean start(Aura next,long now,int bestWave,int invasions) {
        if(blocked || next==null || !next.unlocked(bestWave,invasions) || now<=0 || now<readyAt || now>Long.MAX_VALUE-AURA_COOLDOWN)return false;
        aura=next;activeUntil=now+AURA_DURATION;readyAt=now+AURA_COOLDOWN;return true;
    }
    public synchronized void stopAura(){aura=null;activeUntil=0;}
    public synchronized void clearActive(){oath=null;stopAura();}
    public synchronized String encode(){return blocked?"blocked":"1|"+readyAt;}
    public static CovenantState decode(String s) {
        CovenantState state=new CovenantState();
        try{
            String[] a=s.split("\\|",-1);
            if(a.length!=2||!a[0].equals("1"))throw new IllegalArgumentException();
            long cooldown=Long.parseLong(a[1]);if(cooldown<0)throw new IllegalArgumentException();
            state.readyAt=cooldown;
        }catch(RuntimeException ex){state.blocked=true;}
        return state;
    }
}
