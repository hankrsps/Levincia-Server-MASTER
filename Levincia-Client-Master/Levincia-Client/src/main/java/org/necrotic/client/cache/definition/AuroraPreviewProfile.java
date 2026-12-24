package org.necrotic.client.cache.definition;

import org.necrotic.client.world.Model;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Separately staged inventory-only artwork. Existing worn models, equipment
 * slots, combat animations and NPC models are not replaced by this preview.
 */
final class AuroraPreviewProfile {
    private static final class Entry {
        final int model, zoom, x, y, offX, offY;
        final String sha;
        Entry(int model, int zoom, int x, int y, String sha, int offX, int offY) {
            this.model = model; this.zoom = zoom; this.x = x; this.y = y; this.sha = sha;
            this.offX = offX; this.offY = offY;
        }
    }

    private static class Holder {
        static final Map<Integer, Entry> ENTRIES = read();
    }

    private AuroraPreviewProfile() {}

    private static Map<Integer, Entry> read() {
        Path path = Model.raw.toPath().resolve("aurora-inventory.properties");
        if (!Files.isRegularFile(path)) return Collections.emptyMap();
        Properties p = new Properties();
        Map<Integer, Entry> entries = new HashMap<>();
        try (Reader in = Files.newBufferedReader(path)) {
            p.load(in);
            if (!"true".equals(p.getProperty("enabled"))) return Collections.emptyMap();
            for (String key : p.stringPropertyNames()) {
                if ("enabled".equals(key)) continue;
                if (!key.startsWith("inventory.")) throw new IllegalArgumentException();
                int itemId = Integer.parseInt(key.substring("inventory.".length()));
                String[] parts = p.getProperty(key).split("\\|");
                if (itemId <= 0 || itemId == 7995 || (parts.length != 5 && parts.length != 7)) throw new IllegalArgumentException();
                Entry entry = new Entry(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]),
                        Integer.parseInt(parts[2]), Integer.parseInt(parts[3]), parts[4],
                        parts.length == 7 ? Integer.parseInt(parts[5]) : 0,
                        parts.length == 7 ? Integer.parseInt(parts[6]) : 0);
                if (entry.model <= 0 || entry.zoom < 100 || entry.zoom > 10000
                        || entry.x < 0 || entry.x > 2047 || entry.y < 0 || entry.y > 2047
                        || entry.offX < -512 || entry.offX > 512 || entry.offY < -512 || entry.offY > 512
                        || !entry.sha.matches("[0-9a-f]{64}")) throw new IllegalArgumentException();
                if (verified(entry)) entries.put(itemId, entry);
            }
            return Collections.unmodifiableMap(entries);
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Aurora inventory preview profile is invalid; retaining original icons.");
            return Collections.emptyMap();
        }
    }

    private static boolean verified(Entry e) {
        Path file = Model.raw.toPath().resolve(e.model + ".dat");
        try {
            if (!Files.isRegularFile(file) || Files.size(file) < 18 || Files.size(file) > 2_000_000) return false;
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) hex.append(String.format("%02x", b & 255));
            return e.sha.contentEquals(hex);
        } catch (Exception ignored) {
            return false;
        }
    }

    private static Entry entry(ItemDefinition definition) {
        int id = definition.id;
        boolean progression = id >= 22573 && id <= 22605 || id >= 22610 && id <= 22633;
        boolean starter = definition.name != null && definition.name.startsWith("Aurora ");
        if (id == 7995 || (!progression && !starter)) return null;
        return Holder.ENTRIES.get(id);
    }

    // Icon projection only. The wearable equipment fields remain untouched.
    static void projection(ItemDefinition definition) {
        Entry e = entry(definition);
        if (e == null) return;
        definition.modelZoom = e.zoom;
        definition.rotationX = e.x;
        definition.rotationY = e.y;
        definition.rotationZ = 0;
        definition.modelOffsetX = e.offX;
        definition.modelOffsetY = e.offY;
    }

    static Model model(ItemDefinition definition) {
        Entry e = entry(definition);
        if (e == null || !verified(e)) return null;
        try {
            return Model.get(e.model);
        } catch (RuntimeException ex) {
            System.err.println("Aurora preview model could not be decoded; using the original model.");
            return null;
        }
    }
}
