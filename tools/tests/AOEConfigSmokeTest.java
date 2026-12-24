import com.ruse.world.content.aoe.AOESystem;
import com.ruse.world.content.aoe.AOEWeaponData;
import com.ruse.model.CombatIcon;
import java.nio.file.Files;
import java.nio.file.Path;

public final class AOEConfigSmokeTest {
    private static void require(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        Path data = Path.of("data");
        Files.createDirectories(data);
        Path file = data.resolve("AOEWeapons.txt");
        if (Files.exists(file)) throw new IllegalStateException("Run in a new isolated test directory.");
        AOESystem system = AOESystem.getSingleton();
        Files.writeString(file, "# synthetic test\n101   10 20 3 Magic\n101 30 40 4 Melee\n102\t1\t2\t0\tRange\n");
        system.parseData();
        AOEWeaponData first = system.getAOEData(101);
        require(first != null && first.getRadius() == 3 && first.getMaxDamage() == 20
                && first.getIcon() == CombatIcon.MAGIC, "First duplicate must win");
        require(system.getAOEData(102).getIcon() == CombatIcon.RANGED, "Whitespace parser failed");
        require(system.getAOEData(999) == null, "Unknown weapon must be absent");
        Files.writeString(file, "101 1 2 4 InvalidIcon\n");
        system.parseData();
        require(system.getAOEData(101) == first, "Malformed reload changed active configuration");
        Files.writeString(file, "103 10 20 2 Melee\n");
        system.parseData();
        require(system.getAOEData(101) == null && system.getAOEData(103) != null,
                "Successful reload must replace, not append");
        System.out.println("AoE config smoke test passed.");
    }
}
