package com.ruse.world.content.raids.meridian;

import com.ruse.engine.task.Task;
import com.ruse.engine.task.TaskManager;
import com.ruse.model.Position;
import com.ruse.model.Graphic;
import com.ruse.world.World;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.entity.impl.player.Player;
import com.ruse.world.instance.DestroyMode;
import com.ruse.world.instance.MapInstance;
import com.ruse.world.region.RegionManager;
import com.ruse.world.region.dynamic.DynamicMap;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import static com.ruse.world.content.raids.meridian.RiftTrials.grant;

/** The public arenas have one shared instance each, accessed on the game thread. */
public final class EclipseBoss extends MapInstance {
    private static final List<String> COMMANDS=List.of("rimehart","kiln","worldboss","eventboss");
    private static final String[] NAMES={"Rimehart","Kiln Mother","Atlas of Thorns","The Clockless King"};
    private static final EclipseBoss[] LIVE=new EclipseBoss[4];
    private static long worldReady, lastEvent=-1;
    private final int kind;
    private DynamicMap map;
    private NPC boss;
    private int ticks, pulses;
    private boolean closed;

    public EclipseBoss(int kind) {super(DestroyMode.MANUAL);this.kind=kind;}

    static boolean eventOpen(long millis) {return millis%3600000L<900000L;}

    public static void schedule() {
        TaskManager.submit(new Task(100,false) {
            long announced=-1;
            public void execute() {
                long now=System.currentTimeMillis(), hour=now/3600000L;
                if(eventOpen(now) && announced!=hour && lastEvent!=hour) {
                    announced=hour;
                    World.sendMessage("@mag@The Clockless King awaits! Join ::eventboss in the first 15 minutes of each hour.");
                }
                if(worldReady!=0 && worldReady<=now) {
                    worldReady=0;
                    World.sendMessage("@gre@Atlas of Thorns has returned. Use ::worldboss at home.");
                }
            }
        });
    }

    static boolean command(Player p,String[] args) {
        if (p.getMapInstance() instanceof EclipseBoss && "rift".equals(args[0]) && args.length>1 && "leave".equals(args[1])) {
            p.getMapInstance().remove(p,true);return true;
        }
        if ("eclipse".equals(args[0])) {
            p.sendMessage("Solo: ::rimehart after First Light, ::kiln after Night Library.");
            p.sendMessage("Shared: ::worldboss (30 min respawn), ::eventboss (first 15 min each hour UTC).");
            p.sendMessage("Deal at least 1% and survive. ::rift leave forfeits. ::talents | ::attendance");
            return true;
        }
        int kind=COMMANDS.indexOf(args[0]);
        if (kind<0) return false;
        if (!MeridianRaid.atHome(p)) {p.sendMessage("Start from home without companions.");return true;}
        if ((kind==0 && !p.getZonesComplete()[5]) || (kind==1 && p.getRoadStage()<3)) {
            p.sendMessage(kind==0?"Finish ::starterzone first.":"Finish ::road first.");return true;
        }
        long now=System.currentTimeMillis();
        if (kind==2 && now<worldReady) {p.sendMessage("Atlas returns in "+((worldReady-now+59999)/60000)+" minutes.");return true;}
        if (kind==3 && LIVE[kind]==null && (!eventOpen(now) || lastEvent==now/3600000L)) {
            p.sendMessage("The King opens once per hour, minutes 00 to 14 UTC.");return true;
        }
        EclipseBoss fight=kind>=2 ? LIVE[kind] : null;
        if (fight==null) {
            fight=new EclipseBoss(kind);
            try {
                fight.initialise();
                if(kind>=2) LIVE[kind]=fight;
                fight.runFight();
            } catch(RuntimeException e) {
                e.printStackTrace();fight.finish("Arena unavailable.");p.sendMessage("Arena unavailable.");return true;
            }
        }
        if (fight.boss.isDying() || fight.getPlayers().size()>=20) {p.sendMessage("Arena closed or full.");return true;}
        p.getMovementQueue().reset();p.getCombatBuilder().reset(true);
        p.getSkillManager().stopSkilling();p.getPacketSender().sendInterfaceRemoval();
        fight.add(p);
        p.sendMessage(NAMES[kind]+": follow the safe-side warnings. Three failed pulses can end your run.");
        if(kind>=2 && fight.getPlayers().size()==1)
            World.sendMessage("@or2@"+NAMES[kind]+" is under attack! Join with ::"+COMMANDS.get(kind)+".");
        return true;
    }

    @Override public void createMap() {
        int region=28026+kind, x=(region>>8)*8,y=(region&255)*8;
        if (RegionManager.getRegion(region)==null || !RegionManager.isBlocked(0,x*8+1,y*8+1))
            throw new IllegalStateException("Missing Eclipse region");
        map=DynamicMap.find(1,1);
        if(map==null || map.getRegion(0)==null) {map=null;throw new IllegalStateException("No region");}
        for(int i=0;i<8;i++) for(int j=0;j<8;j++) map.copy(0,x+i,y+j,0,i,j,0);
        map.apply();
        for(int i=-3;i<=3;i++) for(int j=-3;j<=3;j++)
            if(!RegionManager.isTileEmpty(toPosition(32+i,32+j))) throw new IllegalStateException("Blocked arena");
    }
    @Override public DynamicMap getMap(){return map;}
    @Override public Position getTeleportPosition(Player p){return toPosition(32,29);}
    @Override public boolean isMultiArea(com.ruse.world.entity.impl.Character c){return true;}
    @Override public boolean canTeleport(Player p,Position pos){return false;}
    @Override public void createNpcs(){
        boss=new NPC(14470+kind,toPosition(32,32),false) {
            @Override public void appendDeath(){
                if(isDying())return;
                setDying(true);
                getCombatBuilder().reset(true);
                getMovementQueue().setLockMovement(true).reset();
            }
        };
        boss.setAggressive(false);
        addNpc(boss);
    }
    @Override public void onLeave(Player p){
        p.getCombatBuilder().reset(true);
        if(boss!=null) boss.getCombatBuilder().getDamageMap().remove(p);
        if(getPlayers().isEmpty() && !closed) finish("Arena closed.");
    }

    private void runFight(){
        TaskManager.submit(new Task(1,false){
            public void execute(){
                if(closed){stop();return;}
                try {tickFight();} catch(RuntimeException e){e.printStackTrace();finish("Encounter closed.");}
                if(closed)stop();
            }
        });
    }
    private void tickFight(){
        for(Player p:new ArrayList<>(getPlayers()))
            if(!p.isRegistered() || p.isDying() || p.getConstitution()<=0 || !isWithin(p.getPosition()))
                remove(p,!p.isDying() && isWithin(p.getPosition()));
        if(closed)return;
        if(boss.isDying() && boss.getConstitution()<=0){
            long now=System.currentTimeMillis();
            if(kind==2)worldReady=now+1800000L;
            if(kind==3)lastEvent=now/3600000L;
            for(Player p:getPlayers()){
                var contribution=boss.getCombatBuilder().getDamageMap().get(p);
                if(contribution==null || contribution.getDamage()<boss.getDefinition().getHitpoints()/100){
                    p.sendMessage("You needed 1% damage for loot.");continue;
                }
                grant(p,22806+2*kind+ThreadLocalRandom.current().nextInt(2),1);
                grant(p,22802+kind,1);
                RiftTrials.armory(p,ThreadLocalRandom.current().nextInt(3),kind>=2?1:2);
                p.setEclipseMarks(p.getEclipseMarks()+4+kind);
                p.sendMessage("You earned equipment, a mystery box and talent marks.");
            }
            if(kind>=2)World.sendMessage("@gre@"+NAMES[kind]+" has fallen!");
            finish("Victory!");return;
        }
        if(++ticks>1500){finish("Time expired.");return;}
        int period=40-kind*5;
        boolean vertical=(kind==1 || kind==3) && pulses%2==0;
        boolean positive=(pulses+(kind==3?pulses/2:0))%2==0;
        Position centre=toPosition(32,32);
        if(ticks%period==period-10){
            boss.performGraphic(new Graphic(342));
            String side=vertical?(positive?"NORTH":"SOUTH"):(positive?"EAST":"WEST");
            for(Player p:getPlayers())p.sendMessage("@red@Move "+side+" of the centre within six seconds!");
        }else if(ticks%period==0){
            pulses++;
            for(Player p:new ArrayList<>(getPlayers())){
                int delta=vertical?p.getPosition().getY()-centre.getY():p.getPosition().getX()-centre.getX();
                if((positive?delta:-delta)<=0){
                    int left=p.getConstitution()-Math.max(1,p.getSkillManager().getMaxLevel(com.ruse.model.Skill.CONSTITUTION)/3);
                    if(left<=0){p.sendMessage("The pulse forced you out.");remove(p,true);}
                    else {p.setConstitution(left);p.sendMessage("The pulse drained a third of your health.");}
                }
            }
        }
    }
    private void finish(String message){
        if(closed)return;
        closed=true;
        if(LIVE[kind]==this)LIVE[kind]=null;
        for(Player p:new ArrayList<>(getPlayers())){p.sendMessage(message);remove(p,true);}
        if(boss!=null && boss.isRegistered())World.deregister(boss);
        if(map!=null)destroy();
    }
}
