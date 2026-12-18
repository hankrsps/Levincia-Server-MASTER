import com.ruse.model.definitions.*;
import com.ruse.world.content.raids.meridian.RiftTrials;
import com.ruse.world.region.RegionManager;
import com.ruse.model.Item;
import com.ruse.model.container.impl.Equipment;
import com.ruse.world.content.AutoCastSpell;
import com.ruse.world.content.combat.magic.CombatSpells;
import com.ruse.world.content.combat.range.CombatRangedAmmo.RangedWeaponData;
import com.ruse.world.content.combat.strategy.impl.DefaultRangedCombatStrategy;
import com.ruse.world.content.combat.strategy.impl.DefaultMagicCombatStrategy;
import com.ruse.world.entity.impl.player.Player;

import com.ruse.world.content.raids.meridian.Starbinding;
public class RiftSmoke {
    private static void weaponChecks() {
        Player p=new Player(null);
        var purse=p.getInventory();
        purse.set(0,new Item(995,1000000000));
        if(!Starbinding.exchange(p,false,true) || purse.getAmount(22968)!=1 || purse.getAmount(995)!=0)
            throw new AssertionError("1B mint");
        if(!Starbinding.exchange(p,false,false) || purse.getAmount(995)!=1000000000)
            throw new AssertionError("1B redemption");
        purse.set(0,new Item(22968,2));
        if(!Starbinding.exchangeUnit(p,"2b",true) || purse.getAmount(22990)!=1 ||
                !Starbinding.exchangeUnit(p,"2b",false) || purse.getAmount(22968)!=2)
            throw new AssertionError("2B round trip");
        purse.set(0,new Item(22968,1000));
        if(!Starbinding.exchange(p,true,true) || purse.getAmount(22969)!=1 || Starbinding.exchange(p,true,true))
            throw new AssertionError("1T mint");
        if(!Starbinding.exchange(p,true,false) || purse.getAmount(22968)!=1000)
            throw new AssertionError("1T redemption");
        var gear=p.getEquipment();
        for(int id:new int[]{839,841,859,861,11235,22938}){
            gear.set(Equipment.WEAPON_SLOT,new Item(id));
            gear.set(Equipment.AMMUNITION_SLOT,new Item(-1,0));
            var data=RangedWeaponData.getData(p);
            if(data==null || !data.suppliesArrows())throw new AssertionError("Bow "+id);
            p.setRangedWeaponData(data);
            if(!new DefaultRangedCombatStrategy().canAttack(p,p))throw new AssertionError("No arrows "+id);
            if(RangedWeaponData.getAmmunitionData(p)==null)throw new AssertionError("Projectile "+id);
            DefaultRangedCombatStrategy.decrementAmmo(p,p.getPosition());
            gear.set(Equipment.AMMUNITION_SLOT,new Item(892,5));
            DefaultRangedCombatStrategy.decrementAmmo(p,p.getPosition());
            if(gear.get(Equipment.AMMUNITION_SLOT).getAmount()!=5)throw new AssertionError("Arrows "+id);
        }
        int count=0;
        for(int id=1;id<ItemDefinition.getMaxAmountOfItems();id++){
            var def=ItemDefinition.forId(id);
            if(!def.isWeapon() || def.getName()==null || !def.getName().toLowerCase().contains("staff")) continue;
            gear.set(Equipment.WEAPON_SLOT,new Item(id));
            var innate=AutoCastSpell.getAutoCastSpell(p);
            if(innate==null || innate.getSpell().itemsRequired(p).orElse(new Item[0]).length!=0)
                throw new AssertionError("Staff "+id);
            count++;
        }
        gear.set(Equipment.WEAPON_SLOT,new Item(22930));
        var moon=CombatSpells.LUNAR_CRESCENT.getSpell();
        if(!moon.canCast(p,true) || CombatSpells.getSpell(moon.spellId())!=null
                || !new DefaultMagicCombatStrategy().canAttack(p,p) || p.getCastSpell()!=moon)
            throw new AssertionError("Selene");
        gear.set(Equipment.WEAPON_SLOT,new Item(22938));
        if(moon.canCast(p,true) || AutoCastSpell.getAutoCastSpell(p)!=null)throw new AssertionError("Unequip");
        System.out.println("Arrow-free bows and "+count+" staff definitions verified");
    }
    public static void main(String[] args) throws Exception {
        ItemDefinition.init();
        NpcDefinition.parseNpcs().load();
        weaponChecks();
        for (int id=22634; id<=22654; id++) if (!ItemDefinition.forId(id).isStackable()) throw new AssertionError("Sigil");
        for (int id=22700; id<22772; id++) {
            var gear=ItemDefinition.forId(id);
            if (!gear.isEquitable || gear.isStackable() || gear.getEquipmentSlot()!=new int[]{0,4,7,1}[(id-22700)%4])
                throw new AssertionError("Gear slot "+id);
        }
        for (int i=14480; i<=14495; i++) System.out.println(NpcDefinition.forId(i).getName());
        if (NpcDefinition.scaledHealth(1,100,true,false)!=135 ||
                NpcDefinition.scaledHealth(1,100,true,true)!=150 ||
                NpcDefinition.scaledHealth(1,3000000000L,true,true)!=2100000000 ||
                NpcDefinition.scaledHealth(1,10,false,false)!=10) throw new AssertionError("HP scaling");
        int previous=0;
        for(int i=14440;i<=14451;i++){
            int hp=NpcDefinition.forId(i).getHitpoints();
            if(hp<=previous) throw new AssertionError("Wild health "+i);
            previous=hp;
        }
        var rows=java.nio.file.Files.readAllLines(java.nio.file.Path.of(
            "../Levincia-Client-Master/Levincia-Client/src/main/resources/forge/gear-stats.txt"));
        if(rows.size()!=178)throw new AssertionError("Gear count");
        for(String row:rows) {
            var data=row.split(" ");
            int id=Integer.parseInt(data[0]);
            var item=ItemDefinition.forId(id);
            if(!item.isEquitable)throw new AssertionError("Gear "+id);
            for(int i=0;i<14;i++)if(item.getBonus()[i<10?i:i+4]!=Integer.parseInt(data[i+1]) || Integer.parseInt(data[i+1])<=0)
                throw new AssertionError("Gear value "+id+" "+i);
        }
        for(int i=0;i<32;i++){
            var item=ItemDefinition.forId(i>=24 ? 22956+i-24 : 22924+i);
            if (item.getEquipmentSlot()!=new int[]{0,4,7,1,9,10,3,2}[i%8] ||
                    item.isWeapon()!=(i%8==6) || item.isStackable() || item.isTwoHanded()!=(i==14 || i==30))
                throw new AssertionError("Armory slot "+i);
        }
        var relay=RiftTrials.class.getDeclaredMethod("relayReached",int.class,int.class,int.class);
        var tides=RiftTrials.class.getDeclaredMethod("tideSafe",int.class,int.class);
        relay.setAccessible(true);
        tides.setAccessible(true);
        int[][] route={{0,1},{1,0},{0,-1},{-1,0},{1,0},{0,1}};
        for(int i=0;i<route.length;i++) for(int n=-4;n<=4;n++)
            if((boolean)relay.invoke(null,i,n*route[i][0],n*route[i][1])!=(n==4))
                throw new AssertionError("Relay "+i);
        for(int i=0;i<8;i++) for(int n=-2;n<=2;n++)
            if((boolean)tides.invoke(null,i,n)!=(n==(i%2==0?2:-2)))
                throw new AssertionError("Tide "+i);
        GameObjectDefinition.init();
        RegionManager.initialise();
        var home=com.ruse.GameSettings.DEFAULT_POSITION;
        if(home.getX()!=7008 || home.getY()!=8544 || !RegionManager.isTileEmpty(home))throw new AssertionError("Court spawn");
        var constructor = RiftTrials.class.getDeclaredConstructor(int.class);
        constructor.setAccessible(true);
        for (int i=0; i<24; i++) {
            RiftTrials trial = constructor.newInstance(i);
            trial.createMap();
            if(!trial.canTeleport(null,home) || (i>=5 && i<=13 && !trial.canTeleport(null,com.ruse.GameSettings.MARKET_TOWN)))
                throw new AssertionError("Trial exit "+i);
            var spawn = trial.getTeleportPosition(null);
            if (!trial.isWithin(spawn) || !RegionManager.isTileEmpty(spawn)) throw new AssertionError(i);
            for(int dx=-3; dx<=3; dx++) for(int dy=-3; dy<=3; dy++)
                if(!trial.validWalk(spawn,new com.ruse.model.Position(spawn.getX()+dx,spawn.getY()+dy,spawn.getZ())))
                    throw new AssertionError("Blocked entry "+i);
            if(trial.validWalk(spawn,new com.ruse.model.Position(spawn.getX()+30,spawn.getY(),spawn.getZ())))
                throw new AssertionError("Walk through edge "+i);
            if(i==6 && !trial.validWalk(spawn,new com.ruse.model.Position(spawn.getX(),spawn.getY()+16,spawn.getZ())))
                throw new AssertionError("Long starter path rejected");
            if (!RegionManager.isBlocked(0,spawn.getX()-30,spawn.getY()-30)) throw new AssertionError("Unsealed " + i);
            System.out.println("Trial " + i + " entry " + spawn);
            var remaining = RiftTrials.class.getDeclaredField("remaining");
            remaining.setAccessible(true);
            remaining.setInt(trial, 25);
            int initial = com.ruse.world.World.getNpcs().size();
            trial.createNpcs();
            int expected = i==3 || i==4 ? 0 : i==14 ? 2 : i==15 ? 3 : i==22 ? 6 : i==23 ? 1 : 25;
            if (com.ruse.world.World.getNpcs().size()!=initial+expected) throw new AssertionError("Spawn count "+i);
            var field = RiftTrials.class.getDeclaredField("guardians");
            field.setAccessible(true);
            var guardians = (java.util.List<?>)field.get(trial);
            java.util.Set<String> tiles = new java.util.HashSet<>();
            for (Object obj:guardians) {
                var npc = (com.ruse.world.entity.impl.npc.NPC)obj;
                if (!tiles.add(npc.getPosition().toString()) || !RegionManager.isTileEmpty(npc.getPosition()))
                    throw new AssertionError("Overlapping or blocked spawn " + i);
                com.ruse.world.World.deregister(npc);
            }
            if (com.ruse.world.World.getNpcs().size()!=initial) throw new AssertionError("Cleanup " + i);
            if(i==23 && ((com.ruse.world.entity.impl.npc.NPC)guardians.get(0)).getId()!=14452)throw new AssertionError("Keeper");
            if(i==15 || i==22 || i==23){
                var wave=RiftTrials.class.getDeclaredField("wave");
                var x=RiftTrials.class.getDeclaredField("x");
                wave.setAccessible(true); x.setAccessible(true);
                for(int round=1;round<3;round++){
                    guardians.clear();wave.setInt(trial,round);
                    if(i!=22)x.setInt(trial,round==1?12:52);
                    trial.createNpcs();
                    if(guardians.size()!=(i==15?3:i==23?1:6+round*4))throw new AssertionError("Wave count");
                    if(i!=22 && trial.validWalk(spawn,trial.getTeleportPosition(null)))throw new AssertionError("Gate bypass");
                    for(Object obj:guardians){
                        var npc=(com.ruse.world.entity.impl.npc.NPC)obj;
                        if(i==23 && npc.getId()!=14452+round)throw new AssertionError("Wrong Veil boss");
                        if(!RegionManager.isTileEmpty(npc.getPosition()))throw new AssertionError("Wave blocked");
                        com.ruse.world.World.deregister(npc);
                    }
                }
            }
            if (i>=16 && i<22) {
                var wave=RiftTrials.class.getDeclaredField("wave");
                wave.setAccessible(true);
                wave.setInt(trial,1);
                guardians.clear();
                trial.createNpcs();
                var leader=(com.ruse.world.entity.impl.npc.NPC)guardians.get(0);
                if(guardians.size()!=1 || leader.getId()!=14446+i-16)throw new AssertionError("Wild boss "+i);
                com.ruse.world.World.deregister(leader);
            }
            trial.destroy();
        }
        for(int id=22800;id<=22831;id++){
            var item=ItemDefinition.forId(id);
            if (id<22806 ? !item.isStackable() : !item.isEquitable) throw new AssertionError(id);
        }
        var prize=com.ruse.world.content.raids.meridian.EclipseRewards.class.getDeclaredMethod("prize",int.class,int.class);
        prize.setAccessible(true);
        for(int box=0;box<6;box++){
            int[] totals=new int[3];
            for(int roll=0;roll<100;roll++)totals[(int)prize.invoke(null,22800+box,roll)-22814-3*box]++;
            if(!java.util.Arrays.equals(totals,new int[]{50,35,15}))throw new AssertionError("Box "+box);
        }
        var streak=com.ruse.world.content.raids.meridian.EclipseRewards.class.getDeclaredMethod("nextStreak",int.class,int.class,int.class);
        streak.setAccessible(true);
        if ((int)streak.invoke(null,21,2,22)!=3 || (int)streak.invoke(null,21,7,22)!=7 || (int)streak.invoke(null,21,4,23)!=1)
            throw new AssertionError("Streak");
        var event=com.ruse.world.content.raids.meridian.EclipseBoss.class.getDeclaredMethod("eventOpen",long.class);
        event.setAccessible(true);
        if (!(boolean)event.invoke(null,899999L) || (boolean)event.invoke(null,900000L))throw new AssertionError("Event");
        for(int kind=0;kind<4;kind++) {
            var arena=new com.ruse.world.content.raids.meridian.EclipseBoss(kind);
            int before=com.ruse.world.World.getNpcs().size();
            arena.createMap();
            arena.createNpcs();
            if(com.ruse.world.World.getNpcs().size()!=before+1) throw new AssertionError("Boss "+kind);
            arena.destroy();
            if(com.ruse.world.World.getNpcs().size()!=before) throw new AssertionError("Boss cleanup "+kind);
        }
        System.out.println("Rift checks passed");
    }
}
