package com.ruse.world.content.aoe;

import com.ruse.model.CombatIcon;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

/** Universal weapon splash settings, with the existing per-weapon radius overrides. */
public class AOESystem {

    public static final int DEATH_TOUCH_DART = 22006;
    private static final int MAX_RADIUS = 4;
    private static final int MAX_TOTAL_TARGETS = 49;
    private static final AOESystem SINGLETON = new AOESystem();
    private final Map<Integer, AOEWeaponData> weaponData = new HashMap<>();

    public static boolean isEnabled() {
        return Boolean.parseBoolean(System.getProperty("levincia.aoe.enabled", "true"));
    }

    public void parseData() {
        parseData(Paths.get("data", "AOEWeapons.txt"));
    }

    // Package-private overload for the configuration regression test.
    void parseData(Path filePath) {
        Map<Integer, AOEWeaponData> parsed = new HashMap<>();
        try (Stream<String> lines = Files.lines(filePath)) {
            lines.forEach(line -> {
                String clean = line.trim();
                if (clean.isEmpty() || clean.startsWith("#")) {
                    return;
                }
                String[] columns = clean.split("\\s+");
                try {
                    if (columns.length != 5) {
                        throw new IllegalArgumentException("Expected five columns");
                    }
                    // Keep the first entry for duplicate IDs, as in the original loader.
                    int id = Integer.parseInt(columns[0]);
                    parsed.putIfAbsent(id, new AOEWeaponData(id, Integer.parseInt(columns[1]),
                            Integer.parseInt(columns[2]), Integer.parseInt(columns[3]),
                            getIcon(columns[4])));
                } catch (IllegalArgumentException e) {
                    System.err.println("Skipping invalid AOEWeapons.txt entry: " + clean);
                }
            });
        } catch (IOException e) {
            System.err.println("Could not load AOEWeapons.txt; using the universal default radius: " + e.getMessage());
        }
        weaponData.clear();
        weaponData.putAll(parsed);
    }

    public AOEWeaponData getAOEData(int id) {
        return weaponData.get(id);
    }

    /** Radius in tiles, centered on the primary NPC. Zero disables weapon splash. */
    public int radiusForWeapon(int id) {
        if (!isEnabled() || id <= 0 || id == DEATH_TOUCH_DART) {
            return 0;
        }
        AOEWeaponData override = getAOEData(id);
        int radius = override == null ? Integer.getInteger("levincia.aoe.defaultRadius", 1)
                : override.getRadius();
        return clampRadius(radius);
    }

    public static int clampRadius(int radius) {
        return Math.max(0, Math.min(MAX_RADIUS, radius));
    }

    /** Includes a slot for the primary hit, even when several NPCs share a tile. */
    public static int maxSecondaryTargets(int radius) {
        int diameter = 2 * clampRadius(radius) + 1;
        return Math.min(diameter * diameter, MAX_TOTAL_TARGETS) - 1;
    }

    private CombatIcon getIcon(String str) {
        if (str.equalsIgnoreCase("Range")) {
            return CombatIcon.RANGED;
        } else if (str.equalsIgnoreCase("Melee")) {
            return CombatIcon.MELEE;
        }
        return CombatIcon.MAGIC;
    }

    public static AOESystem getSingleton() {
        return SINGLETON;
    }
}
