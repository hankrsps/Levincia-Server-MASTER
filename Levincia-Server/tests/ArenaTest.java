package com.ruse.world.content.arenas;
import com.ruse.world.World;
import com.ruse.world.entity.impl.player.Player;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.content.combat.CombatBuilder.CombatDamageCache;
import static com.ruse.world.content.arenas.ArenaRules.*;

public final class ArenaTest {
    private static int checks;
    static void ck(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    static void pure() {
        long now=DAY*20+MINUTE;
        ArenaLedger l=new ArenaLedger();
        ck(ArenaLedger.decode(l.encode()).encode().equals(l.encode()),"empty round-trip");
        for(int w=1;w<=MAX_WAVE;w++) {
            int count=count(w);
            ck(count>=1&&count<=6,"bounded spawn amount");
            ck(dungeonHp(w,2_500_000)<=2_000_000,"bounded HP");
            for(int i=0;i<count;i++) ck(dungeonNpc(w,i)>0,"valid ID");
        }
        ck(dungeonHp(4,5000)>dungeonHp(1,5000),"scaling");
        for(int w=1;w<=30;w++) {
            int reward=l.completedWave(now,w,0);
            ck(reward==(w%5==0&&w<=25?1:0),"milestone and cap");
        }
        ck(l.bestWave()==30&&l.dungeonRemaining(now)==0,"record / cap");
        ck(l.completedInvasion(now,now-1,0)==2,"first invasion reward");
        ck(l.completedInvasion(now,now-1,0)==0,"same invasion blocked");
        ck(l.completedInvasion(now+1000,now+999,0)==2,"second invasion reward");
        ck(l.completedInvasion(now+2000,now+1999,0)==0,"daily invasion cap");
        l=ArenaLedger.decode(l.encode());
        ck(l.bestWave()==30&&l.invasions()==3&&l.invasionRemaining(now)==0,"reload ledger");
        ck(l.completedWave(now-DAY,5,0)==0,"clock rollback");
        ck(l.dungeonRemaining(now+DAY)==5&&l.invasionRemaining(now+DAY)==4,"UTC day rollover");
        ck(l.completedWave(now+DAY,5,Integer.MAX_VALUE)==0,"prevent balance overflow");
        ck(ArenaLedger.decode("1|1|6|0|1|0|0").blocked(),"bad cap");
        ck(ArenaLedger.decode("1|1|0|0|-1|0|0").blocked(),"bad best");
        ck(ArenaLedger.decode("1|-1|0|0|0|0|21").blocked(),"bad event");
        ck(ArenaLedger.decode(null).blocked(),"missing malformed value");
        ck(ArenaLedger.decode("blocked").completedWave(now,5,0)==0,"fail closed");
        ck(invasionCount(1)==4&&invasionCount(2)==6&&invasionCount(3)==1,"event phases");
        ck(invasionHp(3,16)>invasionHp(3,1),"group HP scaling");
        ck(qualifyingDamage(180000)==3600,"2% qualification");
    }
    static void clear(ChallengeArena a,Player main,Player other,long now,boolean enough) {
        for(NPC n:World.getNpcs().snapshot()) {
            if(!(n instanceof ChallengeArena.RoundNpc)||((ChallengeArena.RoundNpc)n).arena!=a)continue;
            ChallengeArena.RoundNpc boss=(ChallengeArena.RoundNpc)n;
            boss.getCombatBuilder().getDamageMap().put(main,new CombatDamageCache(boss.getDefaultConstitution()));
            if(other!=null)boss.getCombatBuilder().getDamageMap().put(other,new CombatDamageCache(enough? qualifyingDamage(boss.getDefaultConstitution()):1));
            a.defeated(boss,now);
            a.defeated(boss,now); // duplicate task must not count twice
        }
    }
    static void lifecycle() {
        long now=System.currentTimeMillis();
        Player p=new Player(), outsider=new Player();
        ChallengeArena a=new ChallengeArena(p,now);
        a.initialise();ck(a.add(p),"entry");ck(!a.add(outsider),"private run");
        ck(p.getMapInstance()==a,"map isolation");
        for(int w=1;w<=5;w++) {
            long t=now+INTERMISSION*w;
            a.tick(t);ck(World.getNpcs().size()==count(w),"correct wave count");
            clear(a,p,null,t,false);ck(World.getNpcs().size()==0,"death cleanup");
        }
        ck(p.getArenaLedger().bestWave()==5&&p.getPointsHandler().getBossPoints()==1,"wave-five reward");
        ck(p.saved==1,"milestone save");
        a.leave(p);a.tick(now+6*INTERMISSION);
        ck(a.isFinished()&&p.getMapInstance()==null,"leave cleans map");
        ChallengeArena disconnected=new ChallengeArena(p,now);disconnected.initialise();disconnected.add(p);
        disconnected.tick(now+INTERMISSION);p.registered=false;disconnected.tick(now+INTERMISSION+1);
        ck(disconnected.isFinished()&&World.getNpcs().size()==0,"disconnect cleanup");
        p.registered=true;p.moveTo(com.ruse.GameSettings.DEFAULT_POSITION);
        ChallengeArena dying=new ChallengeArena(p,now);dying.initialise();dying.add(p);
        dying.tick(now+INTERMISSION);p.dying=true;dying.tick(now+INTERMISSION+1);
        ck(!dying.isFinished()&&World.getNpcs().size()==0,"death waits for native task");
        p.dying=false;p.moveTo(com.ruse.GameSettings.DEFAULT_POSITION);dying.tick(now+INTERMISSION+2);
        ck(dying.isFinished(),"death return cleanup");

        Player defender=new Player(), weak=new Player(), qualified=new Player();
        ChallengeArena invasion=new ChallengeArena(null,now);invasion.initialise();
        ck(invasion.canJoin(now)&&invasion.add(defender)&&invasion.add(weak)&&invasion.add(qualified),"shared recruitment");
        long t=now+LOBBY_TIME;
        invasion.tick(t);ck(!invasion.canJoin(t)&&!invasion.add(new Player()),"close recruitment");
        clear(invasion,defender,weak,t,false);
        t+=INTERMISSION;invasion.tick(t);clear(invasion,defender,weak,t,false);
        t+=INTERMISSION;invasion.tick(t);
        for(NPC n:World.getNpcs().snapshot())n.getCombatBuilder().getDamageMap().put(qualified,new CombatDamageCache(qualifyingDamage(n.getDefaultConstitution())));
        clear(invasion,defender,weak,t,false);
        ck(defender.getPointsHandler().getBossPoints()==2&&qualified.getPointsHandler().getBossPoints()==2,"multi-defender reward");
        ck(weak.getPointsHandler().getBossPoints()==0,"low contribution excluded");
        invasion.tick(t+1);ck(invasion.isFinished()&&World.getNpcs().size()==0,"invasion cleanup");
        ck(!ArenaService.tryDeath(new NPC(1614,com.ruse.GameSettings.DEFAULT_POSITION,false)),"normal deaths pass through");
        ChallengeArena cancelled=new ChallengeArena(null,now);cancelled.initialise();cancelled.tick(now+LOBBY_TIME);
        ck(cancelled.isFinished(),"empty event cancels");
    }
    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("disabled")) {
            Player p = new Player();
            ck(ArenaService.command(p,"endless start"),"disabled command recognized");
            ck(p.getMapInstance()==null&&p.messages.toString().contains("testing"),"disabled start cannot allocate");
            ArenaService.tick();ck(World.getNpcs().size()==0,"disabled tick cannot spawn");
            System.out.println("PASS: "+checks+" default-disabled checks");return;
        }
        pure();lifecycle();
        Player p=new Player();
        ck(!ArenaService.command(p,"home"),"normal command pass through");
        ck(ArenaService.command(p,"invasion start"),"recognized command");
        ck(p.messages.toString().contains("administrators"),"staff gate");
        ck(ArenaService.command(p,"endless start")&&p.getMapInstance() instanceof ChallengeArena,"start command");
        ck(ArenaService.command(p,"endless leave")&&p.getMapInstance()==null,"leave command");
        System.out.println("PASS: "+checks+" arena rules, save, commands and simulated lifecycle checks");
    }
}
