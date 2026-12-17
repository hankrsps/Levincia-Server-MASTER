import com.ruse.model.definitions.*;
import com.ruse.world.content.raids.meridian.RiftTrials;
import com.ruse.world.region.RegionManager;

public class RiftSmoke {
    public static void main(String[] args) throws Exception {
        ItemDefinition.init();
        NpcDefinition.parseNpcs().load();
        for (int id=22634; id<=22638; id++) if (!ItemDefinition.forId(id).isStackable()) throw new AssertionError("Sigil");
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
            System.out.println("Trial " + i + " entry " + spawn);
            trial.destroy();
        }
        System.out.println("Rift checks passed");
    }
}
