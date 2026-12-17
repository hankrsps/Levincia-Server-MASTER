package com.ruse.world.content.covenant;
import java.util.Arrays;
import com.ruse.model.Locations.Location;
import com.ruse.world.content.arenas.ChallengeArena;
import com.ruse.world.content.combat.*;
import com.ruse.world.entity.impl.Character;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.entity.impl.player.Player;
import com.ruse.world.entity.impl.mini.MiniPlayer;
import static com.ruse.world.content.covenant.CovenantRules.*;
public final class CovenantTest {
    private static int checks;
    private static void ok(boolean b){checks++;if(!b)throw new AssertionError("Check "+checks);}
    private static int hit(Character a, Character v,CombatType style,int n){CombatContainer c=new CombatContainer(style,n);CovenantService.adjust(a,v,c);return c.hits[0].hit.damage;}
    private static void command(Player p,String s){ok(CovenantService.command(p,s));}
    private static void rules(){
        ok(Oath.parse("astral_edge")==Oath.ASTRAL_EDGE);
        ok(Oath.parse("Dawnshield")==Oath.DAWNSHIELD);
        ok(Oath.parse("bad")==null);
        ok(Aura.parse("Glacier Ward")==Aura.GLACIER);
        ok(!levelEligible(Oath.ASTRAL_EDGE,599));ok(levelEligible(Oath.ASTRAL_EDGE,600));
        ok(Arrays.equals(scale(new int[]{0,1,100,200},13),new int[]{0,1,113,226}));
        ok(Arrays.equals(scale(new int[]{0,1,100},-12),new int[]{0,1,88}));
        ok(scale(new int[]{Integer.MAX_VALUE},13)[0]==Integer.MAX_VALUE);
        ok(Arrays.equals(scale(new int[]{Integer.MAX_VALUE-100,100},13),new int[]{Integer.MAX_VALUE-100,100}));
        ok(Arrays.equals(scale(new int[]{100,-1},10),new int[]{100,-1}));
        try{scale(new int[]{100},14);throw new AssertionError();}catch(IllegalArgumentException expected){checks++;}
        CovenantState s=new CovenantState();long t=1000000;
        ok(!s.start(Aura.EMBER,t,4,0));ok(s.start(Aura.EMBER,t,5,0));ok(s.aura(t)==Aura.EMBER);
        ok(!s.start(Aura.GLACIER,t+1,5,1));ok(s.aura(t+AURA_DURATION)==null);
        CovenantState loaded=CovenantState.decode(s.encode());ok(loaded.aura(t)==null);ok(loaded.cooldown(t)==AURA_COOLDOWN);
        ok(!loaded.start(Aura.GLACIER,t+AURA_COOLDOWN-1,5,1));ok(loaded.start(Aura.GLACIER,t+AURA_COOLDOWN,5,1));
        loaded.clearActive();ok(loaded.aura(t+AURA_COOLDOWN)==null);ok(loaded.cooldown(t+AURA_COOLDOWN)==AURA_COOLDOWN);
        ok(CovenantState.decode("broken").blocked());ok(CovenantState.decode("1|-1").blocked());
        ok(!CovenantState.decode(null).start(Aura.EMBER,t,100,100));
        CovenantState rollback=new CovenantState();ok(rollback.start(Aura.EMBER,t,5,1));ok(rollback.aura(t-1)==null);
    }
    public static void main(String[] args){
        Player p=new Player();NPC npc=new NPC();
        if(args.length>0){command(p,"covenant activate Astral Edge");ok(p.state.oath()==null);p.state.oath(Oath.ASTRAL_EDGE);ok(hit(p,npc,CombatType.MELEE,100)==100);System.out.println("Disabled mode PASS ("+checks+" checks)");return;}
        rules();ok(!CovenantService.command(p,"trade"));
        p.skills.max=599;command(p,"covenant activate Astral Edge");ok(p.state.oath()==null);
        p.skills.max=990;p.skills.current=9;command(p,"covenant activate Astral Edge");ok(p.state.oath()==null);
        p.skills.current=500;p.prayers[0]=true;command(p,"covenant activate Astral Edge");ok(p.state.oath()==null);p.prayers[0]=false;
        command(p,"covenant activate Astral Edge");ok(p.state.oath()==Oath.ASTRAL_EDGE);
        CombatContainer multi=new CombatContainer(CombatType.MELEE,100,200,0,100);multi.hits[3].accurate=false;
        CovenantService.adjust(p,npc,multi);ok(multi.hits[0].hit.damage==106&&multi.hits[1].hit.damage==212&&multi.hits[2].hit.damage==0&&multi.hits[3].hit.damage==100);ok(p.skills.current==490);
        ok(hit(p,npc,CombatType.MELEE,0)==0&&p.skills.current==490);
        ok(hit(p,new Player(),CombatType.MELEE,100)==100&&p.skills.current==490);
        CombatContainer fixed=new CombatContainer(CombatType.MELEE,100);fixed.fixed=10;CovenantService.adjust(p,npc,fixed);ok(fixed.hits[0].hit.damage==100);
        p.loc=Location.WILDERNESS;ok(hit(p,npc,CombatType.MELEE,100)==100);p.loc=Location.DEFAULT;
        npc.id=12;ok(hit(p,npc,CombatType.MELEE,100)==100);npc.id=9838;
        npc.world=false;ok(hit(p,npc,CombatType.MELEE,100)==100);npc.world=true;
        npc.event=true;ok(hit(p,npc,CombatType.MELEE,100)==100);npc.event=false;
        npc.summoned=true;ok(hit(p,npc,CombatType.MELEE,100)==100);npc.summoned=false;
        npc.owner=p;ok(hit(p,npc,CombatType.MELEE,100)==100);npc.owner=null;
        npc.pos.z=1;ok(hit(p,npc,CombatType.MELEE,100)==100);npc.pos.z=0;
        MiniPlayer mini=new MiniPlayer();mini.state.oath(Oath.ASTRAL_EDGE);ok(hit(mini,npc,CombatType.MELEE,100)==100);
        ChallengeArena.RoundNpc round=new ChallengeArena.RoundNpc();round.map=new ChallengeArena();ok(hit(p,round,CombatType.MELEE,100)==100);p.map=round.map;ok(hit(p,round,CombatType.MELEE,100)==106);p.map=null;
        command(p,"covenant activate Dawnshield");ok(hit(npc,p,CombatType.MELEE,100)==92);ok(p.skills.current==465);
        command(p,"covenant activate Rift Focus");ok(hit(p,npc,CombatType.MELEE,100)==100);ok(hit(p,npc,CombatType.MAGIC,100)==110&&p.skills.current==445);
        command(p,"aura activate ember");ok(p.state.aura(System.currentTimeMillis())==null);
        p.ledger.wave=5;command(p,"aura activate ember");ok(p.state.aura(System.currentTimeMillis())==Aura.EMBER);ok(p.saved==1);
        ok(hit(p,npc,CombatType.RANGED,100)==113&&p.skills.current==425);
        command(p,"covenant off");ok(hit(p,npc,CombatType.MELEE,100)==103);
        p.curses[0]=true;ok(hit(p,npc,CombatType.MELEE,100)==100);p.curses[0]=false;
        command(p,"covenant activate Astral Edge");CovenantService.legacySelected(p);ok(p.state.oath()==null);
        CovenantService.death(p);ok(p.state.aura(System.currentTimeMillis())==null);ok(p.state.cooldown(System.currentTimeMillis())>0);
        p.ledger.wins=1;command(p,"aura activate glacier");ok(p.state.aura(System.currentTimeMillis())==null);
        Player q=new Player();q.ledger.wins=1;command(q,"aura activate glacier");command(q,"covenant activate Dawnshield");ok(hit(npc,q,CombatType.RANGED,100)==88);
        q.skills.current=15;ok(hit(npc,q,CombatType.MAGIC,100)==88);ok(q.state.oath()==null&&q.skills.current==0);ok(hit(npc,q,CombatType.MAGIC,100)==96);
        command(q,"aura off");ok(hit(npc,q,CombatType.MAGIC,100)==100);
        Player melee=new Player();melee.ledger.wave=3;command(melee,"aura activate duskfang");ok(hit(melee,npc,CombatType.MELEE,100)==103);ok(hit(melee,npc,CombatType.RANGED,100)==100);
        command(melee,"aura activate ember");ok(melee.state.aura(System.currentTimeMillis())==Aura.DUSKFANG);
        Player ward=new Player();ward.ledger.wave=9;command(ward,"aura activate stormward");ok(ward.state.aura(System.currentTimeMillis())==null);
        ward.ledger.wave=10;command(ward,"aura activate stormward");ok(hit(npc,ward,CombatType.RANGED,100)==96);ok(hit(npc,ward,CombatType.MAGIC,100)==96);ok(hit(npc,ward,CombatType.MELEE,100)==100);
        command(ward,"covenant activate Dawnshield");ok(hit(npc,ward,CombatType.MAGIC,100)==88);
        System.out.println("Covenant pilot PASS ("+checks+" checks)");
    }
}
