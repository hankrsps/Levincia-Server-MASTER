import com.ruse.model.definitions.*;
import com.ruse.world.content.raids.meridian.RiftTrials;
import com.ruse.world.region.RegionManager;

public class RiftSmoke {
    public static void main(String[] args) throws Exception {
        ItemDefinition.init();
        NpcDefinition.parseNpcs().load();
        for (int id=22634; id<=22654; id++) if (!ItemDefinition.forId(id).isStackable()) throw new AssertionError("Sigil");
        for (int id=22700; id<22772; id++) {
            var gear=ItemDefinition.forId(id);
            if (!gear.isEquitable || gear.isStackable() || gear.getEquipmentSlot()!=new int[]{0,4,7,1}[(id-22700)%4])
                throw new AssertionError("Gear slot "+id);
        }
        for (int i=14480; i<=14495; i++) System.out.println(NpcDefinition.forId(i).getName());
        GameObjectDefinition.init();
        RegionManager.initialise();
        var constructor = RiftTrials.class.getDeclaredConstructor(int.class);
        constructor.setAccessible(true);
        for (int i=0; i<16; i++) {
            RiftTrials trial = constructor.newInstance(i);
            trial.createMap();
            var spawn = trial.getTeleportPosition(null);
            if (!trial.isWithin(spawn) || !RegionManager.isTileEmpty(spawn)) throw new AssertionError(i);
            if (!RegionManager.isBlocked(0,spawn.getX()-30,spawn.getY()-30)) throw new AssertionError("Unsealed " + i);
            System.out.println("Trial " + i + " entry " + spawn);
            var remaining = RiftTrials.class.getDeclaredField("remaining");
            remaining.setAccessible(true);
            remaining.setInt(trial, 25);
            int initial = com.ruse.world.World.getNpcs().size();
            trial.createNpcs();
            int expected = i==3 || i==4 ? 0 : i==14 ? 2 : i==15 ? 3 : 25;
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
