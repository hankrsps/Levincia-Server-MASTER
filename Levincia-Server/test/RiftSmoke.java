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
            remaining.setInt(trial, 3);
            int initial = com.ruse.world.World.getNpcs().size();
            trial.createNpcs();
            int expected = i==3 || i==4 ? 0 : i==14 ? 2 : 3;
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
        System.out.println("Rift checks passed");
    }
}
