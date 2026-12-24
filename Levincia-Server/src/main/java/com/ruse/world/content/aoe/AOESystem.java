package com.ruse.world.content.aoe;

import com.ruse.model.CombatIcon;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

public class AOESystem {
    private static final Logger LOG = Logger.getLogger(AOESystem.class.getName());
    private static final AOESystem SINGLETON = new AOESystem();
    private volatile Map<Integer, AOEWeaponData> weaponData = Collections.emptyMap();

    public void parseData() {
        Path path = Paths.get("data", "AOEWeapons.txt");
        try {
            Map<Integer, AOEWeaponData> parsed = new HashMap<>();
            int lineNumber = 0;
            for (String raw : Files.readAllLines(path)) {
                lineNumber++;
                String line = raw.split("#", 2)[0].trim();
                if (line.isEmpty()) continue;
                String[] parts = line.split("\\s+");
                try {
                    if (parts.length != 5) throw new IllegalArgumentException();
                    int id = Integer.parseInt(parts[0]);
                    int min = Integer.parseInt(parts[1]);
                    int max = Integer.parseInt(parts[2]);
                    int radius = Integer.parseInt(parts[3]);
                    if (id <= 0 || min < 0 || max < min || radius < 0 || radius > 15)
                        throw new IllegalArgumentException();
                    CombatIcon icon;
                    if ("Range".equalsIgnoreCase(parts[4])) icon = CombatIcon.RANGED;
                    else if ("Melee".equalsIgnoreCase(parts[4])) icon = CombatIcon.MELEE;
                    else if ("Magic".equalsIgnoreCase(parts[4])) icon = CombatIcon.MAGIC;
                    else throw new IllegalArgumentException();
                    if (parsed.putIfAbsent(id, new AOEWeaponData(id, min, max, radius, icon)) != null) {
                        LOG.warning("Duplicate AoE weapon on line " + lineNumber + "; keeping the first definition.");
                    }
                } catch (IllegalArgumentException e) {
                    LOG.warning("Invalid AoE configuration on line " + lineNumber + "; retaining previous configuration.");
                    return;
                }
            }
            weaponData = Collections.unmodifiableMap(parsed);
            LOG.info("Loaded " + parsed.size() + " AoE weapons.");
        } catch (IOException e) {
            LOG.warning("Unable to load AoE weapons; retaining previous configuration.");
        }
    }

    public AOEWeaponData getAOEData(int id) {
        return weaponData.get(id);
    }

    public static AOESystem getSingleton() {
        return SINGLETON;
    }
}
