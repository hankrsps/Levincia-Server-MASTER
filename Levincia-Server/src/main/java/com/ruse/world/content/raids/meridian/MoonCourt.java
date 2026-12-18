package com.ruse.world.content.raids.meridian;

import com.ruse.GameSettings;
import com.ruse.model.Skill;
import com.ruse.model.definitions.ItemDefinition;
import com.ruse.world.entity.impl.player.Player;
import com.ruse.world.content.transportation.TeleportHandler;
import java.util.concurrent.ThreadLocalRandom;
import static com.ruse.world.content.raids.meridian.RiftTrials.grant;

public final class MoonCourt {
    private static final int[][] STOCK={{22800,22801,22802,22803,22804,22805},{22991,22964,22965,22966,22967,22930}};
    private static final int[][] COST={{1,2,3,4,5,6},{3,8,12,10,8,15}};
    private static final String[] ROUTE={"ash","briar","hollow","briar","ash","hollow"};
    private static final int[] TARGET={14490,14491,14492,14491,14490,14492};
    private static final int[] QUOTA={25,35,45,55,65,75};
    private static final String[] GIFTS={"none","harvest","wisdom","fortune"};

    public static boolean command(Player p,String[] args){
        String c=args[0],a=args.length>1?args[1]:"";
        switch(c){
            case "boxodds":
                p.sendMessage("Court boxes: 50% helm, 35% mantle, 15% pendant. Each includes bonus sigils.");
                p.sendMessage("Tempest: 50% Chainbound, 35% Red Vow, 15% Sable. Equal chance per slot.");return true;
            case "town":
                if(MeridianRaid.atHome(p))TeleportHandler.teleportPlayer(p,GameSettings.MARKET_TOWN.copy(),p.getSpellbook().getTeleportType());
                else p.sendMessage("Use ::town from Moon Court to visit the original market.");
                return true;
            case "shop1b":case "shop2b": open(p,c.equals("shop1b")?0:1);return true;
            case "court":
                p.sendMessage("Moon Court: ::shop1b | ::shop2b | ::hunt | ::gifts | ::town");
                p.sendMessage("At home: ::mint 1b, ::mint 2b or ::mint 1t. Reverse with ::cash.");return true;
            case "hunt":
                if(!p.isCourtHunt()){
                    if(!MeridianRaid.atHome(p)){p.sendMessage("Visit Maelis at ::home to accept your next task.");return true;}
                    p.setCourtHunt(true);p.setCourtKills(0);
                }
                int i=p.getCourtContracts()%ROUTE.length;
                p.sendMessage("Maelis: "+p.getCourtKills()+"/"+QUOTA[i]+" "+com.ruse.model.definitions.NpcDefinition.forId(TARGET[i]).getName()+" kills. Use ::rift "+ROUTE[i]+".");
                p.sendMessage("Return to the same hunt after each wave. Use ::gifts for perks.");return true;
            case "gifts":
                int choice=java.util.Arrays.asList(GIFTS).indexOf(a);
                if(choice>=0 && choice!=p.getCourtGift() && MeridianRaid.atHome(p)){
                    int cost=choice==0?0:3;
                    if(p.getCourtMarks()<cost){p.sendMessage("Earn three marks by finishing contracts.");return true;}
                    p.setCourtMarks(p.getCourtMarks()-cost);p.setCourtGift(choice);
                }
                p.sendMessage("Court marks: "+p.getCourtMarks()+" | Active: "+GIFTS[p.getCourtGift()]+". Switching costs 3 marks at home.");
                p.sendMessage("::gifts harvest (+sigils), wisdom (+50% task XP), fortune (extra box) or none (free).");return true;
            default:return false;
        }
    }
    public static void interact(Player p,int npc){
        if(npc==14455)command(p,new String[]{"hunt"});
        else if(npc==14458){
            if(MeridianRaid.atHome(p))p.getBank(p.getCurrentBankTab()).open();
        }else open(p,npc-14456);
    }
    static void open(Player p,int shop){
        if(!MeridianRaid.atHome(p)){p.sendMessage("Visit the Moon Court plaza at ::home.");return;}
        int base=30810+10*shop;
        p.getPacketSender().sendInterface(base);
        for(int j=0;j<6;j++)
            p.getPacketSender().sendString(base+2+j,ItemDefinition.forId(STOCK[shop][j]).getName()+"    -    "+COST[shop][j]+" x "+(shop+1)+"B ticket");
    }
    public static boolean click(Player p,int id){
        int base=p.getInterfaceId();
        if(base!=30810 && base!=30820 || id<base+2 || id>base+8)return false;
        p.getPacketSender().sendInterfaceRemoval();
        if(id==base+8 || !MeridianRaid.atHome(p))return true;
        int shop=(base-30810)/10,slot=id-base-2;
        int currency=shop==0?22968:22990,item=STOCK[shop][slot],price=COST[shop][slot];
        var inv=p.getInventory();
        if(inv.getAmount(currency)<price){p.sendMessage("You need "+price+" Levincia "+(shop+1)+"B tickets.");return true;}
        if(inv.getFreeSlots()==0 || inv.getAmount(item)==Integer.MAX_VALUE){p.sendMessage("Make room in your pack.");return true;}
        inv.delete(currency,price);inv.add(item,1);
        p.sendMessage("Bought "+ItemDefinition.forId(item).getName()+".");
        return true;
    }
    static void kill(Player p,int npc){
        if(!p.isCourtHunt())return;
        int i=p.getCourtContracts()%ROUTE.length;
        if(npc!=TARGET[i])return;
        int n=p.getCourtKills()+1;
        p.setCourtKills(n);
        if(n<QUOTA[i]){
            if(n%5==0)p.sendMessage("Court hunt: "+n+"/"+QUOTA[i]+".");
            return;
        }
        p.setCourtHunt(false);p.setCourtKills(0);p.setCourtContracts(p.getCourtContracts()+1);
        p.setCourtMarks(p.getCourtMarks()+1+i/2);
        p.getSkillManager().addExperience(Skill.SLAYER,QUOTA[i]*(p.getCourtGift()==2?150:100));
        grant(p,22634,5+i+(p.getCourtGift()==1?5:0));
        if(i==5 || p.getCourtGift()==3)grant(p,22991,1);
        p.sendMessage("Contract complete! Court marks: "+p.getCourtMarks()+". Visit Maelis for another hunt.");
    }
}
