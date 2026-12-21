package org.necrotic.client.world;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/**
 * Bounded cache of native model overrides (including missing-file lookups).
 * Model bytes, not mutable decoded models, are shared. Local edits are
 * rechecked periodically, leaving the normal on-demand cache independent.
 */
final class RawModelCache {
    private final Path directory;
    private final long maxBytes;
    private final int maxEntries;
    private final long refreshNanos;
    private final LongSupplier clock;
    private final LinkedHashMap<Integer, Entry> entries = new LinkedHashMap<>(64, 0.75f, true);
    private long bytes;

    RawModelCache(Path directory) {
        this(directory, 64L * 1024 * 1024, 16384, TimeUnit.SECONDS.toNanos(10), System::nanoTime);
    }

    RawModelCache(Path directory, long maxBytes, int maxEntries, long refreshNanos, LongSupplier clock) {
        if (maxBytes <= 0 || maxEntries <= 0 || refreshNanos <= 0) {
            throw new IllegalArgumentException("Invalid model cache limits");
        }
        this.directory = directory;
        this.maxBytes = maxBytes;
        this.maxEntries = maxEntries;
        this.refreshNanos = refreshNanos;
        this.clock = clock;
    }

    synchronized byte[] get(int id) {
        if (id < 0) return null;
        long now = clock.getAsLong();
        Entry previous = entries.get(id);
        if (previous != null && now - previous.checkedAt < refreshNanos) {
            return previous.data;
        }

        Entry next;
        try {
            Path file = directory.resolve(id + ".dat");
            BasicFileAttributes attributes = Files.readAttributes(file, BasicFileAttributes.class);
            if (!attributes.isRegularFile()) {
                next = new Entry(null, null, now);
            } else if (previous != null && previous.data != null
                    && previous.data.length == attributes.size()
                    && attributes.lastModifiedTime().equals(previous.modified)) {
                previous.checkedAt = now;
                return previous.data;
            } else {
                byte[] data = Files.readAllBytes(file);
                next = new Entry(data, attributes.lastModifiedTime(), now);
            }
        } catch (IOException | SecurityException ex) {
            // Missing/unreadable override: normal model loading still works.
            next = new Entry(null, null, now);
        }

        if (previous != null) {
            entries.remove(id);
            bytes -= previous.size();
        }
        // Preserve support for unusually large models without retaining them
        // forever in this cache. Normal native models are far smaller.
        if (next.size() <= maxBytes) {
            while (!entries.isEmpty() && (entries.size() >= maxEntries || bytes + next.size() > maxBytes)) {
                Iterator<Map.Entry<Integer, Entry>> it = entries.entrySet().iterator();
                bytes -= it.next().getValue().size();
                it.remove();
            }
            entries.put(id, next);
            bytes += next.size();
        }
        return next.data;
    }

    synchronized void clear() {
        entries.clear();
        bytes = 0;
    }

    private static final class Entry {
        final byte[] data;
        final FileTime modified;
        long checkedAt;

        Entry(byte[] data, FileTime modified, long checkedAt) {
            this.data = data;
            this.modified = modified;
            this.checkedAt = checkedAt;
        }

        int size() {
            return data == null ? 0 : data.length;
        }
    }
}
