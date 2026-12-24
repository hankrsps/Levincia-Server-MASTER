package com.ruse.world.entity.impl.player;

import com.ruse.model.Item;
import com.ruse.model.definitions.ItemDefinition;
import com.ruse.model.container.impl.Equipment;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.logging.Logger;

/**
 * Opt-in visual starter gear replacements. A missing or invalid profile uses
 * the original mode-specific starter pack. Never grants an undefined item.
 * Restart the server and matching tested client together when activating.
 */
public final class StarterKitProfile {
    private static final Logger LOG = Logger.getLogger(StarterKitProfile.class.getName());

    private StarterKitProfile() {}

    private static class Holder {
        private static final Map<Integer, Integer> REPLACEMENTS = load();
    }

    private static Map<Integer, Integer> load() {
        Path path = Path.of("data", "def", "starter-kit.properties");
        if (!Files.isRegularFile(path)) return Collections.emptyMap();
        Properties p = new Properties();
        try (Reader input = Files.newBufferedReader(path)) {
            p.load(input);
            if (!"true".equals(p.getProperty("enabled"))) return Collections.emptyMap();
            if (!"client-and-server-tested".equals(p.getProperty("approval"))) {
                throw new IllegalArgumentException("Missing explicit client/server test approval");
            }
            Map<Integer, Integer> replacements = new HashMap<>();
            for (String key : p.stringPropertyNames()) {
                if (key.equals("enabled") || key.equals("approval")) continue;
                if (!key.startsWith("replace.")) throw new IllegalArgumentException("Unknown profile key");
                int oldId = Integer.parseInt(key.substring("replace.".length()));
                String[] fields = p.getProperty(key).split("\\|", 2);
                if (fields.length != 2) throw new IllegalArgumentException("Missing expected item name");
                int newId = Integer.parseInt(fields[0].trim());
                if (oldId <= 0 || newId <= 0 || oldId == newId || oldId == 7995 || newId == 7995
                        || oldId >= ItemDefinition.getMaxAmountOfItems()
                        || newId >= ItemDefinition.getMaxAmountOfItems()) {
                    throw new IllegalArgumentException("Invalid or protected item ID");
                }
                ItemDefinition old = ItemDefinition.forId(oldId);
                ItemDefinition replacement = ItemDefinition.forId(newId);
                if (old.getId() != oldId || replacement.getId() != newId
                        || !old.isEquitable || !replacement.isEquitable
                        || old.isStackable() || replacement.isStackable()
                        || old.isNoted() || replacement.isNoted()
                        || old.getEquipmentType().getSlot() != replacement.getEquipmentType().getSlot()
                        || !replacement.getName().equals(fields[1].trim())
                        || !replacement.getName().startsWith("Aurora ")) {
                    throw new IllegalArgumentException("Undefined, nonwearable or incompatible starter replacement");
                }
                int slot = old.getEquipmentType().getSlot();
                if (slot != Equipment.HEAD_SLOT && slot != Equipment.BODY_SLOT && slot != Equipment.LEG_SLOT
                        && slot != Equipment.WEAPON_SLOT && slot != Equipment.SHIELD_SLOT
                        && slot != Equipment.FEET_SLOT && slot != Equipment.HANDS_SLOT && slot != Equipment.CAPE_SLOT) {
                    throw new IllegalArgumentException("Starter replacement must be armor or a weapon");
                }
                replacements.put(oldId, newId);
            }
            if (replacements.isEmpty()) throw new IllegalArgumentException("Empty starter profile");
            LOG.info("Loaded " + replacements.size() + " verified starter equipment replacements.");
            return Collections.unmodifiableMap(replacements);
        } catch (IOException | IllegalArgumentException e) {
            LOG.warning("Starter gear profile inactive: " + e.getMessage() + ". Keeping original starter kits.");
            return Collections.emptyMap();
        }
    }

    static Item[] resolve(Item[] original) {
        Item[] result = new Item[original.length];
        Map<Integer, Integer> replacements = Holder.REPLACEMENTS;
        for (int i = 0; i < original.length; i++) {
            Item item = original[i];
            result[i] = new Item(replacements.getOrDefault(item.getId(), item.getId()), item.getAmount());
        }
        return result;
    }

    static boolean canFit(Player player, Item[] items) {
        long slots = 0;
        Map<Integer, Long> totals = new HashMap<>();
        for (Item item : items) {
            if (item.getId() <= 0 || item.getAmount() <= 0) return false;
            totals.merge(item.getId(), (long) item.getAmount(), Long::sum);
        }
        for (Map.Entry<Integer, Long> entry : totals.entrySet()) {
            int current = player.getInventory().getAmount(entry.getKey());
            if ((long) current + entry.getValue() >= Integer.MAX_VALUE) return false;
            ItemDefinition definition = ItemDefinition.forId(entry.getKey());
            if (definition.isStackable()) {
                if (current == 0) slots++;
            } else {
                slots += entry.getValue();
            }
        }
        return slots <= player.getInventory().getFreeSlots();
    }
}
