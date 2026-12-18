package com.ruse.world.content.raids.meridian;

import com.ruse.model.Skill;
import com.ruse.world.entity.impl.player.Player;

/** Independent skill track to keep legacy skill packet indices and saves stable. */
public final class Starbinding {
    private static final String[] NAMES={"off","dawn","veil","echo"};
    private static final int[] LEVEL={0,1,15,35};
    public static int level(Player p){return 1+(int)Math.sqrt(p.getStarXp()/100);}
    static void refresh(Player p){p.getPacketSender().sendString(64987,level(p)+"/99");}
    static void earn(Player p,int xp){
        int before=level(p);
        p.setStarXp(Math.min(960400,p.getStarXp()+xp));
        refresh(p);
        if(level(p)>before)p.sendMessage("Starbinding advanced to level "+level(p)+"!");
    }
    static boolean command(Player p,String cmd,String action){
        if(cmd.equals("starbinding") || cmd.equals("bind")){
            if(cmd.equals("bind")){
                if(!MeridianRaid.atHome(p) || p.getInventory().getAmount(22634)<5){
                    p.sendMessage("At home, use ::bind with five Rift sigils.");return true;
                }
                p.getInventory().delete(22634,5);
                earn(p,1200+level(p)*50);
                p.getSkillManager().addExperience(Skill.PRAYER,250);
            }
            p.sendMessage("Starbinding "+level(p)+"/99 - "+p.getStarXp()+" XP. Complete trials or ::bind 5 sigils.");
            p.sendMessage("::invocation dawn (1), veil (15), echo (35) or off. Active in trials.");
            return true;
        }
        if(cmd.equals("invocation")){
            for(int i=0;i<NAMES.length;i++) if(NAMES[i].equals(action)){
                if(level(p)<LEVEL[i] || p.getSkillManager().getMaxLevel(Skill.PRAYER)<LEVEL[i]){
                    p.sendMessage("Requires Prayer and Starbinding "+LEVEL[i]+".");return true;
                }
                p.setStarPrayer(i);
                p.sendMessage("Trial prayer: "+action+". Only one invocation may be active.");
                return true;
            }
            p.sendMessage("::invocation dawn heals, veil softens raid pulses, echo grants bonus XP. Use off to stop.");
            return true;
        }
        if(!cmd.equals("mint") && !cmd.equals("cash"))return false;
        if(!MeridianRaid.atHome(p) || !(action.equals("1b") || action.equals("2b") || action.equals("1t"))){
            p.sendMessage("At home use ::mint or ::cash with 1b, 2b or 1t.");return true;
        }
        if(exchangeUnit(p,action,cmd.equals("mint"))){
            p.getInventory().refreshItems();
            p.sendMessage((cmd.equals("mint")?"Minted ":"Redeemed ")+action+" ticket.");
        }else p.sendMessage("Check your balance, stack limit and inventory space.");
        return true;
    }
    public static boolean exchange(Player p,boolean trillion,boolean mint){
        return exchangeUnit(p,trillion?"1t":"1b",mint);
    }
    public static boolean exchangeUnit(Player p,String unit,boolean mint){
        boolean trillion=unit.equals("1t"),two=unit.equals("2b");
        if(!trillion && !two && !unit.equals("1b"))return false;
        int low=trillion||two?22968:995, high=trillion?22969:two?22990:22968;
        int units=trillion?1000:two?2:1000000000;
        int src=mint?low:high, dst=mint?high:low, take=mint?units:1, give=mint?1:units;
        var inv=p.getInventory();
        if(inv.getAmount(src)<take || inv.getAmount(dst)>=Integer.MAX_VALUE-give ||
            (inv.getFreeSlots()==0 && !inv.contains(dst) && inv.getAmount(src)>take)){
            return false;
        }
        inv.delete(src,take,false);
        inv.add(new com.ruse.model.Item(dst,give),false);
        return true;
    }
    static void tick(Player p,int tick){
        int prayer=p.getStarPrayer();
        if(prayer==0)return;
        var skills=p.getSkillManager();
        int points=skills.getCurrentLevel(Skill.PRAYER);
        if(points<=0){p.setStarPrayer(0);p.sendMessage("Your invocation faded.");return;}
        if(tick%10==0){
            skills.setCurrentLevel(Skill.PRAYER,points-1,true);
            if(prayer==1)p.heal(10+level(p)/3);
        }
    }
}
