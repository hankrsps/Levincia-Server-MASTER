import com.ruse.world.content.expeditions.ExpeditionState;
import com.ruse.world.content.expeditions.ExpeditionRules;
import java.time.Instant;
import java.util.HashSet;
import static com.ruse.world.content.expeditions.ExpeditionRules.*;

public class ExpeditionStateTest {
    static int checks;
    static void check(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }
    static long ms(String iso) { return Instant.parse(iso).toEpochMilli(); }
    static long MON = ms("2026-12-14T00:00:00Z");
    static long now = MON + 3600_000L;
    static long week = weekOf(now);

    static void complete(ExpeditionState s, Tier t, long start) {
        long w = weekOf(start);
        for (int stage = 0; stage < STAGES; stage++) {
            int id = target(t, w, stage).npcId;
            int incorrect = target(t, w, (stage + 1) % STAGES).npcId;
            check(s.recordKill(start + 1000, incorrect) == ExpeditionState.KillResult.IGNORED, "out of order");
            for (int i = 0; i < t.killsPerStage; i++) {
                ExpeditionState.KillResult r = s.recordKill(start + 2000L + stage * 10000 + i, id);
                check(r == (i != t.killsPerStage - 1 ? ExpeditionState.KillResult.COUNTED :
                        stage < STAGES - 1 ? ExpeditionState.KillResult.STAGE_COMPLETE : ExpeditionState.KillResult.FINISHED), "kill result");
            }
        }
    }

    public static void main(String[] args) {
        check(weekOf(MON - 1) + 1 == weekOf(MON), "UTC Monday reset");
        check(weekOf(MON + WEEK_MS - 1) == weekOf(MON), "Sunday last millisecond");
        check(weekOf(MON + WEEK_MS) == weekOf(MON) + 1, "next week");
        for (Tier t : Tier.values()) {
            HashSet<Integer> allFirsts = new HashSet<>();
            for (int r = 0; r < 3; r++) {
                HashSet<Integer> ids = new HashSet<>();
                for (int i = 0; i < 3; i++) ids.add(target(t, week + r, i).npcId);
                check(ids.size() == 3, "unique targets");
                allFirsts.add(target(t, week + r, 0).npcId);
            }
            check(allFirsts.size() == 3, "rotating order");
            ExpeditionState s = new ExpeditionState();
            check(s.recordKill(now, target(t,week,0).npcId) == ExpeditionState.KillResult.IGNORED, "no enrollment");
            check(s.claim(now,0) == 0, "no premature claim");
            check(s.start(now,t), "start");
            check(!s.start(now,Tier.SCOUT), "no second start/reroll");
            check(s.recordKill(now-1,target(t,week,0).npcId)==ExpeditionState.KillResult.IGNORED, "clock rollback");
            check(s.claim(now,0) == 0, "unfinished claim");
            s.recordKill(now+1,target(t,week,0).npcId);
            String partial = s.encode();
            ExpeditionState restored = ExpeditionState.decode(partial);
            check(partial.equals(restored.encode()), "partial persistence");
            check(restored.view(now+1).progress == 1, "partial counter");
            // Start a fresh ledger to check every exact stage transition.
            s = new ExpeditionState();
            check(s.start(now,t), "fresh");
            complete(s,t,now);
            ExpeditionState.View v = s.view(now+100_000);
            check(v.completed() && v.completions == 1 && v.bestTime(t,rotation(week)) > 0, "finish and record");
            check(s.recordKill(now+100_000,target(t,week,2).npcId)==ExpeditionState.KillResult.IGNORED, "no extra completion");
            check(s.claim(now+100_000,Integer.MAX_VALUE)==0, "overflow protection");
            check(s.claim(now+100_000,-1)==0, "negative balance protection");
            check(s.claim(now+100_000,0)==t.bonusBossPoints,"one claim");
            check(s.claim(now+100_001,0)==0,"duplicate claim blocked");
            ExpeditionState reloaded=ExpeditionState.decode(s.encode());
            check(reloaded.view(now+100_002).claimed,"claim persisted");
            check(reloaded.claim(now+100_002,0)==0,"reconnect cannot reclaim");
            check(!reloaded.start(now+100_002,t),"no extra route");
            long oldBest=v.bestTime(t,rotation(week));
            long next=now+WEEK_MS;
            check(reloaded.view(next).tier==null,"week clears active route");
            check(reloaded.view(next).completions==1,"lifetime preserved");
            check(reloaded.view(next).bestTime(t,rotation(week))==oldBest,"records preserved");
            check(reloaded.claim(next,0)==0,"old reward not reissued");
            check(!reloaded.start(now,t),"clock rollback after rollover");
            check(reloaded.start(next,t),"new week accepts route");
            complete(reloaded,t,next);
            check(reloaded.view(next+100_000).completions==2,"lifetime two");
            check(reloaded.claim(next+100_001,0)==t.bonusBossPoints,"new week's claim");
        }
        ExpeditionState s=new ExpeditionState();
        check(s.start(now,Tier.SCOUT),"unclaimed finish");
        complete(s,Tier.SCOUT,now);
        check(s.claim(now+WEEK_MS,0)==0,"unclaimed expired");
        check(s.start(now+WEEK_MS,Tier.LEGEND),"new tier next week");
        for (String bad : new String[]{"bad","blocked","1|0|NONE|0|0|0|0|2|0|0,0,0,0,0,0,0,0,0",
                "1|0|NONE|3|0|0|0|0|0|0,0,0,0,0,0,0,0,0","1|2|SCOUT|1|100|0|0|0|0|0,0,0,0,0,0,0,0,0"}) {
            ExpeditionState invalid=ExpeditionState.decode(bad);
            check(invalid.view(now).blocked, "bad save blocked");
            check(invalid.claim(now,0)==0 && !invalid.start(now,Tier.SCOUT),"malformed cannot award");
        }
        check(findTarget("Ember")==Target.EMBER,"partial name");
        check(findTarget("9838")==Target.EMBER,"id lookup");
        check(findTarget("g")==null,"ambiguous query");
        check(rank(0).equals("Recruit")&&rank(20).equals("Meridian Legend"),"rank thresholds");
        System.out.println("ExpeditionStateTest: "+checks+" checks passed.");
    }
}
