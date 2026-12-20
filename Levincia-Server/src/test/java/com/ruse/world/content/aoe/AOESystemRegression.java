package com.ruse.world.content.aoe;

import java.nio.file.Files;
import java.nio.file.Path;

/** No test framework required; run main with the compiled server test classpath. */
public final class AOESystemRegression {
    public static void main(String[] args) throws Exception {
        Path file = Files.createTempFile("levincia-aoe-test", ".txt");
        String previousEnabled = System.getProperty("levincia.aoe.enabled");
        String previousRadius = System.getProperty("levincia.aoe.defaultRadius");
        try {
            System.setProperty("levincia.aoe.enabled", "true");
            System.setProperty("levincia.aoe.defaultRadius", "1");
            Files.writeString(file, "# Overrides\n17011 200 12000 3 Magic\n"
                    + "17011 30000 40000 4 Magic\n"
                    + "7995 0 0 2 Melee\n"
                    + "8888 0 0 0 Range\n"
                    + "9999 0 0 100 Range\n"
                    + "invalid line\n\n");
            AOESystem system = new AOESystem();
            system.parseData(file);
            expect(system.radiusForWeapon(4151), 1, "ordinary weapon");
            expect(system.radiusForWeapon(99999), 1, "unlisted custom weapon");
            expect(system.radiusForWeapon(7995), 2, "custom radius");
            expect(system.radiusForWeapon(17011), 3, "first duplicate wins");
            expect(system.radiusForWeapon(8888), 0, "explicit opt-out");
            expect(system.radiusForWeapon(9999), 4, "maximum radius");
            expect(system.radiusForWeapon(-1), 0, "unarmed");
            expect(system.radiusForWeapon(22006), 0, "death-touch dart");
            expect(AOESystem.maxSecondaryTargets(1), 8, "3x3 cap");
            expect(AOESystem.maxSecondaryTargets(2), 24, "5x5 cap");
            expect(AOESystem.maxSecondaryTargets(3), 48, "7x7 cap");
            expect(AOESystem.maxSecondaryTargets(4), 48, "absolute cap");
            expect(AOESystem.maxSecondaryTargets(0), 0, "disabled cap");
            System.setProperty("levincia.aoe.defaultRadius", "2");
            expect(system.radiusForWeapon(4151), 2, "adjustable global radius");
            System.setProperty("levincia.aoe.enabled", "false");
            expect(system.radiusForWeapon(4151), 0, "global disable");
            expect(system.radiusForWeapon(7995), 0, "global disable with override");
            System.setProperty("levincia.aoe.enabled", "true");
            Files.writeString(file, "");
            system.parseData(file);
            expect(system.radiusForWeapon(17011), 2, "reload clears old entries");
            System.out.println("AOE configuration regression: PASS");
        } finally {
            restore("levincia.aoe.enabled", previousEnabled);
            restore("levincia.aoe.defaultRadius", previousRadius);
            Files.deleteIfExists(file);
        }
    }

    private static void expect(int actual, int expected, String name) {
        if (actual != expected) {
            throw new AssertionError(name + ": expected " + expected + ", got " + actual);
        }
    }

    private static void restore(String property, String value) {
        if (value == null) {
            System.clearProperty(property);
        } else {
            System.setProperty(property, value);
        }
    }
}
