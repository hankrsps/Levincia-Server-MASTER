import com.ruse.world.content.expeditions.*;
import com.ruse.world.entity.impl.player.Player;
import com.ruse.world.entity.impl.mini.MiniPlayer;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.entity.impl.npc.NPCSpawn;
import static com.ruse.world.content.expeditions.ExpeditionRules.*;

public final class ExpeditionServiceTest {
    private static int checks;
    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) throw new AssertionError(label);
    }
    private static boolean cmd(Player p, String s) { return ExpeditionService.handleCommand(p, s); }
    private static ExpeditionState.View view(Player p) { return p.getExpedition().view(System.currentTimeMillis()); }
    public static void main(String[] args) {
        Player p = new Player();
        check(!cmd(p, "home"), "other commands pass through");
        if (args.length != 0) {
            cmd(p, "expedition start scout");
            check(view(p).tier == null && p.contains("disabled"), "admin flag");
            check(cmd(p, "fieldguide 1718"), "read-only command remains enabled");
            System.out.println("PASS: " + checks + " disabled-mode checks"); return;
        }
        check(cmd(p, "expedition routes") && p.contains("Scout"), "route menu");
        check(cmd(p, "journey") && p.contains("Starter phase"), "starter guide");
        check(cmd(p, "fieldguide Tree Gorgon") && p.contains("Tracked kills"), "field guide");
        p.aonBoxItem = 1;
        cmd(p, "expedition start scout");
        check(view(p).tier == null, "unfinished gamble guard");
        p.aonBoxItem = 0;
        cmd(p, "expedition start scout");
        check(view(p).tier == null, "missing spawns guard");
        for (Target t: Target.values()) NPC.spawns.add(new NPCSpawn(t.npcId, 0));
        cmd(p, "expedition start scout");
        check(view(p).tier == Tier.SCOUT && p.saved == 1, "route starts and saves");
        cmd(p, "expedition start legend");
        check(view(p).tier == Tier.SCOUT, "no route reroll");
        cmd(p, "expedition claim");
        check(p.getPointsHandler().getBossPoints() == 0, "no premature payout");
        int id = target(view(p).tier, view(p).week, 0).npcId;
        NPC npc = new NPC(id);
        npc.world = false; ExpeditionService.onKill(p,npc); npc.world = true;
        npc.event = true; ExpeditionService.onKill(p,npc); npc.event = false;
        npc.summon = true; ExpeditionService.onKill(p,npc); npc.summon = false;
        npc.owner = p; ExpeditionService.onKill(p,npc); npc.owner = null;
        npc.position.z = 2; ExpeditionService.onKill(p,npc); npc.position.z = 0;
        p.bot = true; ExpeditionService.onKill(p,npc); p.bot = false;
        p.registered = false; ExpeditionService.onKill(p,npc); p.registered = true;
        ExpeditionService.onKill(new MiniPlayer(), npc);
        check(view(p).progress == 0, "ineligible kill filters");
        ExpeditionService.onKill(p,new NPC(target(view(p).tier, view(p).week, 1).npcId));
        check(view(p).progress == 0, "wrong target ignored");
        ExpeditionService.onKill(p,npc); 
        check(view(p).progress == 1, "normal kill counts once");
        for (int stage=0; stage<STAGES; stage++) {
            ExpeditionState.View v = view(p);
            NPC next = new NPC(target(v.tier,v.week,stage).npcId);
            for (int count=v.progress; count<v.tier.killsPerStage; count++) ExpeditionService.onKill(p,next);
        }
        check(view(p).completed() && p.saved == 2, "completion saves");
        cmd(p, "expedition claim");
        check(view(p).claimed && p.saved == 3 && p.getPointsHandler().getBossPoints() == 2, "claim saves once");
        cmd(p, "expedition claim");
        check(p.getPointsHandler().getBossPoints() == 2, "no duplicate payout");
        check(cmd(p, "expedition records") && p.contains("Scout /"), "record display");
        System.out.println("PASS: " + checks + " command / kill / reward integration-stub checks");
    }
}
