package com.ruse.world.content.covenant;

import com.ruse.model.Locations.Location;
import com.ruse.model.Skill;
import com.ruse.world.content.arenas.ChallengeArena;
import com.ruse.world.content.combat.CombatContainer;
import com.ruse.world.content.combat.CombatType;
import com.ruse.world.content.expeditions.ExpeditionRules.Target;
import com.ruse.world.entity.impl.Character;
import com.ruse.world.entity.impl.mini.MiniPlayer;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.entity.impl.player.Player;
import java.util.Arrays;
import java.util.Locale;
import java.util.logging.*;
import static com.ruse.world.content.covenant.CovenantRules.*;

/** Optional command-driven PvM prayer and aura pilot; never replaces PvP or stock prayers. */
public final class CovenantService {
    private static final Logger LOG=Logger.getLogger(CovenantService.class.getName());
    private static final boolean ENABLED=Boolean.getBoolean("levincia.covenant.enabled");
    private CovenantService(){}

    public static boolean command(Player p,String raw) {
        if(raw==null)return false;
        String[] parts=raw.trim().split("\\s+",3);
        String cmd=parts[0].toLowerCase(Locale.ROOT);
        boolean prayer=cmd.equals("covenant");
        if(!prayer && !cmd.equals("aura"))return false;
        if(p.aonBoxItem>0){p.sendMessage("Resolve your active gamble first.");return true;}
        if(!ENABLED){p.sendMessage("Astral oaths and auras are in testing; ask staff to enable them.");return true;}
        if(!mainPlayer(p)){p.sendMessage("Use this from your main character when alive.");return true;}
        CovenantState state=p.getCovenant();
        long now=System.currentTimeMillis();
        String action=parts.length>1?parts[1].toLowerCase(Locale.ROOT):"status";
        if(prayer) {
            if(action.equals("off")) {state.clearOath();p.sendMessage("Astral oath deactivated.");}
            else if(action.equals("activate") && parts.length==3) {
                Oath chosen=Oath.parse(parts[2]);
                if(chosen==null){p.sendMessage("Choose Astral Edge, Dawnshield, or Rift Focus.");return true;}
                if(!levelEligible(chosen,p.getSkillManager().getMaxLevel(Skill.PRAYER))) {p.sendMessage("Requires Prayer level "+chosen.level+".");return true;}
                if(p.getSkillManager().getCurrentLevel(Skill.PRAYER)<chosen.cost){p.sendMessage("Recharge your Prayer points first.");return true;}
                if(legacyActive(p)){p.sendMessage("Turn off existing prayers and curses before choosing an Astral oath.");return true;}
                if(!locationAllowed(p)){p.sendMessage("Astral oaths are disabled here.");return true;}
                state.oath(chosen);p.sendMessage("@blu@Astral oath active: "+chosen.label+". Costs Prayer on qualifying attacks only.");
            } else {
                p.sendMessage("@blu@Astral Covenant - choose ONE oath.");
                for(Oath o:Oath.values())p.sendMessage(o.label+" | Prayer "+o.level+" | "+(o.percent>0?"+"+o.percent+"% outgoing":(-o.percent)+"% incoming reduction")+" | cost "+o.cost+"/10 Prayer per qualifying attack.");
                p.sendMessage("Rift Focus applies to ranged/magic. Active: "+(state.oath()==null?"none":state.oath().label)+".");
                p.sendMessage("::covenant activate <name> | ::covenant off");
                p.sendMessage("Only Everdeep, invasions and the nine expedition targets; no PvP or stacking with stock prayers.");
            }
        } else {
            if(action.equals("off")){state.stopAura();p.sendMessage("Aura deactivated. Cooldown remains.");}
            else if(action.equals("activate")&&parts.length==3){
                Aura chosen=Aura.parse(parts[2]);
                if(chosen==null){p.sendMessage("Choose ember or glacier.");return true;}
                if(!locationAllowed(p)){p.sendMessage("Auras are disabled here.");return true;}
                if(legacyActive(p)){p.sendMessage("Turn off existing prayers and curses before activating an aura.");return true;}
                if(state.start(chosen,now,p.getArenaLedger().bestWave(),p.getArenaLedger().invasions())){
                    try{p.save();}catch(RuntimeException ex){LOG.log(Level.WARNING,"Aura cooldown save failed",ex);}
                    p.sendMessage("@blu@"+chosen.label+" active for 10 minutes. Shared cooldown: 60 minutes.");
                }else p.sendMessage(state.blocked()?"Aura ledger needs staff review.":"Aura is locked or on cooldown. Use ::aura for details.");
            }else{
                p.sendMessage("@blu@Astral Auras - one aura, 10 minutes active, 60 minute shared cooldown.");
                for(Aura a:Aura.values())p.sendMessage(a.label+" | "+(a.percent>0?"+"+a.percent+"% outgoing":(-a.percent)+"% incoming reduction")+" | "+(a.unlocked(p.getArenaLedger().bestWave(),p.getArenaLedger().invasions())?"unlocked":a==Aura.EMBER?"clear Endless wave 5":"win a qualifying invasion"));
                Aura active=state.aura(now);
                long cooldown=state.cooldown(now);
                long minutes=cooldown/MINUTE+(cooldown%MINUTE==0?0:1);
                p.sendMessage("Active: "+(active==null?"none":active.label+" "+(state.remaining(now)+999)/1000+"s")+
                        " | cooldown: "+minutes+" min.");
                p.sendMessage("::aura activate ember | ::aura activate glacier | ::aura off");
            }
        }
        return true;
    }
    private static boolean mainPlayer(Player p){return p!=null&&p.isRegistered()&&!p.isDying()&&p.getConstitution()>0&&!p.isBot()&&!(p instanceof MiniPlayer);}
    private static boolean locationAllowed(Player p){
        Location l=p.getLocation();
        return l!=null&&l!=Location.WILDERNESS&&l!=Location.DUEL_ARENA&&l!=Location.FREE_FOR_ALL_ARENA
                &&l!=Location.FIGHT_PITS&&l!=Location.FIGHT_PITS_WAIT_ROOM&&l!=Location.RECIPE_FOR_DISASTER
                &&l!=Location.SOD&&l!=Location.PYRAMID&&l!=Location.CUSTOM_RAIDS;
    }
    private static boolean legacyActive(Player p){
        for(boolean v:p.getPrayerActive())if(v)return true;
        for(boolean v:p.getCurseActive())if(v)return true;
        return false;
    }
    public static void legacySelected(Player p){
        CovenantState state=p.getCovenant();
        if(state!=null&&state.oath()!=null){state.clearOath();p.sendMessage("Your Astral oath was deactivated by the existing prayer book.");}
    }
    public static void death(Player p){
        if(p!=null&&p.getCovenant()!=null)p.getCovenant().clearActive();
    }
    /** Only registered normal target spawns or the exact arena clone type. */
    private static boolean eligibleNpc(Player p,NPC npc){
        if(npc==null||!npc.isRegistered()||npc.getConstitution()<=0||npc.isSummoningNpc()
                ||npc.isEventBoss()||npc.getSpawnedFor()!=null||npc.getPosition().getZ()!=p.getPosition().getZ()
                ||p.getPosition().getZ()!=0)return false;
        if(npc instanceof ChallengeArena.RoundNpc)
            return p.getMapInstance() instanceof ChallengeArena && p.getMapInstance()==npc.getMapInstance();
        if(!npc.isExpeditionWorldSpawn()||p.getMapInstance()!=null||npc.getMapInstance()!=null)return false;
        for(Target t:Target.values())if(t.npcId==npc.getId())return true;
        return false;
    }
    private static Style style(CombatType type) {
        if(type==CombatType.MELEE)return Style.MELEE;
        if(type==CombatType.RANGED)return Style.RANGED;
        if(type==CombatType.MAGIC)return Style.MAGIC;
        return null;
    }
    /** Apply after existing protection and before the hit is credited/applied. No fixed scripted damage altered. */
    public static void adjust(Character attacker,Character victim,CombatContainer container){
        if(!ENABLED||container==null||container.getModifiedDamage()!=0)return;
        try{
            boolean outgoing=attacker instanceof Player&&victim instanceof NPC;
            boolean incoming=attacker instanceof NPC&&victim instanceof Player;
            if(!outgoing&&!incoming)return;
            Player p=(Player)(outgoing?attacker:victim);
            NPC npc=(NPC)(outgoing?victim:attacker);
            Style style=style(container.getCombatType());
            if(style==null||!mainPlayer(p)||!locationAllowed(p)||!eligibleNpc(p,npc))return;
            CovenantState state=p.getCovenant();
            synchronized(state){
                if(legacyActive(p)){legacySelected(p);return;}
                CombatContainer.ContainerHit[] hits=container.getHits();
                int[] base=new int[hits.length];
                for(int i=0;i<hits.length;i++) if(hits[i]!=null&&hits[i].isAccurate()&&hits[i].getHit()!=null)
                    base[i]=Math.max(0,hits[i].getHit().getDamage());
                int auraPercent=0;
                Aura aura=state.aura(System.currentTimeMillis());
                if(aura!=null&&aura.applies(outgoing))auraPercent=aura.percent;
                int[] adjusted=scale(base,auraPercent);
                Oath oath=state.oath();
                if(oath!=null){
                    int balance=p.getSkillManager().getCurrentLevel(Skill.PRAYER);
                    if(!levelEligible(oath,p.getSkillManager().getMaxLevel(Skill.PRAYER))||balance<oath.cost){
                        state.clearOath();p.sendMessage("Astral oath deactivated: insufficient Prayer.");
                    }else if(oath.applies(outgoing,style)){
                        int[] combined=scale(base,auraPercent+oath.percent);
                        if(!Arrays.equals(combined,adjusted) && !Arrays.equals(combined,base)){
                            p.getSkillManager().setCurrentLevel(Skill.PRAYER,balance-oath.cost,true);
                            adjusted=combined;
                            if(balance==oath.cost){state.clearOath();p.sendMessage("Astral oath deactivated: out of Prayer points.");}
                        }
                    }
                }
                for(int i=0;i<hits.length;i++)if(base[i]>0&&adjusted[i]!=base[i])hits[i].getHit().setDamage(adjusted[i]);
            }
        }catch(RuntimeException ex){LOG.log(Level.WARNING,"Optional Covenant hit modifier failed",ex);}
    }
}
