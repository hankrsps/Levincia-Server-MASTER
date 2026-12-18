package com.ruse.world.content.raids.meridian;

import com.ruse.model.definitions.ItemDefinition;
import com.ruse.world.entity.impl.player.Player;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import static com.ruse.world.content.raids.meridian.RiftTrials.grant;

/** Account-bound progress, separate from the existing global perks and daily tasks. */
public final class EclipseRewards {
    private static final List<String> PERKS = List.of("off","siphon","insight","salvage");
    private static final int[] COST = {0,12,18,24};
    private EclipseRewards() {}

    static int nextStreak(int last,int streak,int today) {
        return last==today-1 ? Math.min(7,streak+1) : 1;
    }

    public static void login(Player p) {
        Starbinding.refresh(p);
        int today=(int)LocalDate.now(ZoneOffset.UTC).toEpochDay();
        if (p.getEclipseDay()>=today) return;
        int day=nextStreak(p.getEclipseDay(),p.getEclipseStreak(),today);
        int id=22800+Math.min(day-1,5);
        if (p.getInventory().getFreeSlots()==0 && !p.getInventory().contains(id)) {
            p.sendMessage("Free one slot and use ::attendance to collect your daily box.");
            return;
        }
        p.getInventory().add(id,1);
        p.setEclipseDay(today);
        p.setEclipseStreak(day);
        p.setEclipseMarks(p.getEclipseMarks()+(day==7?3:1));
        p.sendMessage("Login day "+day+": "+ItemDefinition.forId(id).getName()+" and perk marks. Use ::talents.");
    }

    static int prize(int box,int roll) {
        if(box==22991 && roll>=0 && roll<100)return 22970+(roll<50?0:roll<85?4:8)+ThreadLocalRandom.current().nextInt(4);
        if (box<22800 || box>22805 || roll<0 || roll>=100) throw new IllegalArgumentException();
        return 22814+(box-22800)*3+(roll<50?0:roll<85?1:2);
    }

    public static boolean open(Player p,int id) {
        if (id!=22991 && (id<22800 || id>22805)) return false;
        if (p.busy() || p.isDying() || !p.getInventory().contains(id)) return true;
        if (p.getInventory().getFreeSlots()==0 && p.getInventory().getAmount(id)>1) {
            p.sendMessage("Make room for the prize."); return true;
        }
        int reward=prize(id,ThreadLocalRandom.current().nextInt(100));
        p.getInventory().delete(id,1);
        p.getInventory().add(reward,1);
        p.performAnimation(new com.ruse.model.Animation(827));
        p.performGraphic(new com.ruse.model.Graphic(342));
        grant(p,22634,id==22991?10:id-22799);
        p.sendMessage("You found "+ItemDefinition.forId(reward).getName()+"!");
        return true;
    }

    static void wave(Player p,int mode) {
        p.setEclipseMarks(p.getEclipseMarks()+1);
        if (ThreadLocalRandom.current().nextInt(4)==0) grant(p,22800+Math.min(4,(mode-5)/2),1);
    }

    static void clear(Player p,int mode) {
        p.setEclipseMarks(p.getEclipseMarks()+(mode==15?5:1));
        if (mode==15 || (mode>=5 && mode<=13))
            grant(p,mode==15?22805:22800+Math.min(4,(mode-5)/2),1);
        else if (ThreadLocalRandom.current().nextInt(mode==3 || mode==4?8:3)==0)
            grant(p,22800+ThreadLocalRandom.current().nextInt(3),1);
    }

    static boolean command(Player p,String[] args) {
        if ("attendance".equals(args[0])) {
            if (!p.busy() && !p.isDying()) login(p);
            p.sendMessage("Login streak: "+p.getEclipseStreak()+" days. Resets at midnight UTC.");
            return true;
        }
        if (!"talents".equals(args[0])) return false;
        int selected=args.length>1 ? PERKS.indexOf(args[1]) : -1;
        if (selected<0) {
            p.sendMessage("Marks: "+p.getEclipseMarks()+". Active: "+PERKS.get(p.getEclipsePerk())+". One active perk.");
            p.sendMessage("::talents siphon (12) heals 12 per trial kill. Insight (18) adds 20% trial Slayer XP.");
            p.sendMessage("Salvage (24) gives 12.5% extra relic chance. Unlock once, switch at home for free.");
            return true;
        }
        if (!MeridianRaid.atHome(p)) {p.sendMessage("Change talents at home.");return true;}
        int flag=1<<selected;
        if ((p.getEclipseUnlocks()&flag)==0) {
            if (p.getEclipseMarks()<COST[selected]) {p.sendMessage("Earn more marks from waves and daily logins.");return true;}
            p.setEclipseMarks(p.getEclipseMarks()-COST[selected]);
            p.setEclipseUnlocks(p.getEclipseUnlocks()|flag);
        }
        p.setEclipsePerk(selected);
        p.sendMessage("Trial talent: "+PERKS.get(selected)+". Marks left: "+p.getEclipseMarks());
        return true;
    }
}
