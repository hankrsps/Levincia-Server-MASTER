package com.ruse.world.content.ascendant;

import com.ruse.model.PlayerRights;
import com.ruse.model.Position;
import com.ruse.model.definitions.NpcDefinition;
import com.ruse.world.World;
import com.ruse.world.clip.region.RegionClipping;
import com.ruse.world.content.transportation.TeleportHandler;
import com.ruse.world.content.transportation.TeleportType;
import com.ruse.world.entity.impl.npc.NPC;
import com.ruse.world.entity.impl.player.Player;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Properties;

/** Closed development shard only: no automatic spawns, rewards, or live teleports. */
public final class AscendantTestAccess {
    private static boolean guardsRegistered;
    private static final String[] KEYS = {"boss.obsidian_warden", "boss.verdant_colossus", "boss.astral_leviathan"};
    private static final String[] NAMES = {"Obsidian Warden", "Verdant Colossus", "Astral Leviathan"};
    private AscendantTestAccess() {}

    private static Position position(Properties p, String key) {
        String[] xy = p.getProperty(key, "").split(",", -1);
        if (xy.length != 2) throw new IllegalArgumentException("point");
        int x = Integer.parseInt(xy[0]), y = Integer.parseInt(xy[1]);
        if ((x >> 6) < 60 || (x >> 6) > 75 || (y >> 6) < 150 || (y >> 6) > 236
                || RegionClipping.getRegion(x, y) == null) throw new IllegalArgumentException("region");
        return new Position(x, y, 0);
    }
    public static synchronized void handle(Player player, String[] command) {
        if (player.getRights() != PlayerRights.OWNER || !Boolean.getBoolean("levincia.ascendant.test")) {
            player.sendMessage("Ascendant map testing is disabled."); return;
        }
        if (!player.isRegistered() || player.isDying() || player.isPlayerLocked() || player.busy()
                || player.getCombatBuilder().isAttacking() || player.getCombatBuilder().isBeingAttacked()
                || player.getRegionInstance() != null) {
            player.sendMessage("Leave combat, instances, and interfaces before testing."); return;
        }
        if (command.length != 2) {
            player.sendMessage("Use ::ascendanttest aetherdeep, verdant, or guards."); return;
        }
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(Paths.get("data/ascendant-native/testpoints.properties"))) {
            p.load(in);
            if (p.size() != 5) throw new IllegalArgumentException("points");
            String action = command[1].toLowerCase(Locale.ROOT);
            if ("aetherdeep".equals(action) || "verdant".equals(action)) {
                TeleportHandler.teleportPlayer(player, position(p, action), TeleportType.NORMAL);
            } else if ("guards".equals(action)) {
                if (guardsRegistered) { player.sendMessage("Test guardians already registered."); return; }
                Position[] points = new Position[3];
                for (int i = 0; i < 3; i++) {
                    NpcDefinition def = NpcDefinition.forId(14480 + i);
                    if (def == null || !NAMES[i].equals(def.getName())) throw new IllegalArgumentException("NPC definition");
                    points[i] = position(p, KEYS[i]);
                }
                // Set before enqueuing so a partially failed registration cannot duplicate guardians.
                guardsRegistered = true;
                for (int i = 0; i < 3; i++) World.register(new NPC(14480 + i, points[i]));
                player.sendMessage("Three test guardians registered in their dungeon rooms.");
            } else {
                player.sendMessage("Use ::ascendanttest aetherdeep, verdant, or guards.");
            }
        } catch (Exception ex) {
            player.sendMessage("Test overlay unavailable or incompatible. Verify the staged map and NPC files.");
        }
    }
}
