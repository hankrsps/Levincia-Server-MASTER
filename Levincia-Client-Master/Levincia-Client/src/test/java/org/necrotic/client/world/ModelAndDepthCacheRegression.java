package org.necrotic.client.world;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

public final class ModelAndDepthCacheRegression {
    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        Path raw = Files.createTempDirectory("levincia-model-test");
        AtomicLong clock = new AtomicLong();
        RawModelCache cache = new RawModelCache(raw, 12, 3, 100, clock::get);
        try {
            Path file = raw.resolve("2000000200.dat");
            Files.write(file, new byte[]{1, 2, 3, 4});
            byte[] first = cache.get(2000000200);
            require(Arrays.equals(first, new byte[]{1, 2, 3, 4}), "high model ID");
            for (int i = 0; i < 1000; i++) {
                require(cache.get(2000000200) == first, "warm raw lookup must reuse bytes");
            }
            clock.set(100);
            require(cache.get(2000000200) == first, "unchanged file after refresh");
            Files.write(file, new byte[]{5, 6, 7, 8, 9});
            Files.setLastModifiedTime(file, FileTime.fromMillis(123456789));
            require(cache.get(2000000200) == first, "refresh interval");
            clock.set(200);
            byte[] updated = cache.get(2000000200);
            require(Arrays.equals(updated, new byte[]{5, 6, 7, 8, 9}), "changed raw file refresh");

            require(cache.get(101) == null, "missing raw model");
            Files.write(raw.resolve("101.dat"), new byte[]{11});
            require(cache.get(101) == null, "negative lookup cached");
            clock.set(300);
            require(cache.get(101)[0] == 11, "new custom file discovered");
            Files.delete(file);
            clock.set(400);
            require(cache.get(2000000200) == null, "deleted file reverts to normal cache fallback");

            cache.clear();
            Files.write(raw.resolve("1.dat"), new byte[5]);
            Files.write(raw.resolve("2.dat"), new byte[5]);
            Files.write(raw.resolve("3.dat"), new byte[5]);
            byte[] one = cache.get(1);
            byte[] two = cache.get(2);
            require(cache.get(1) == one, "access updates LRU");
            cache.get(3);
            require(cache.get(1) == one && cache.get(2) != two, "byte-budget eviction");
            Files.write(raw.resolve("4.dat"), new byte[13]);
            require(cache.get(4) != cache.get(4), "oversized file not retained");
            cache.clear();
            // Three negative lookups also evict a previous positive entry.
            byte[] oneAgain = cache.get(1);
            cache.get(99); cache.get(98); cache.get(97);
            require(cache.get(1) != oneAgain, "entry-budget eviction");
            require(cache.get(-1) == null, "invalid ID");
            System.out.println("PASS: 1000 warm model lookups share one byte array; refresh, misses, bounds and LRU");
        } finally {
            try (java.util.stream.Stream<Path> paths = Files.list(raw)) {
                for (Path file : (Iterable<Path>) paths::iterator) Files.deleteIfExists(file);
            }
            Files.deleteIfExists(raw);
        }

        DepthBufferPool pool = new DepthBufferPool(2_000_000, 4);
        Set<float[]> allocations = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            float[] scene = pool.cleared(1280 * 720);
            require(scene[0] == Float.MAX_VALUE && scene[scene.length - 1] == Float.MAX_VALUE, "scene cleared");
            scene[0] = 50; scene[scene.length - 1] = 100;
            allocations.add(scene);
            float[] icon = pool.cleared(32 * 32);
            require(icon[0] == Float.MAX_VALUE, "icon cleared");
            icon[0] = 25;
            allocations.add(icon);
        }
        require(allocations.size() == 2, "200 size switches must use two depth arrays");
        DepthBufferPool bounded = new DepthBufferPool(20, 2);
        float[] a = bounded.cleared(8);
        bounded.cleared(9);
        bounded.cleared(10);
        require(bounded.cleared(8) != a, "depth pool eviction");
        require(bounded.cleared(21) != bounded.cleared(21), "oversized depth array uncached");
        pool.clear();
        require(!allocations.contains(pool.cleared(32 * 32)), "pool cleared");
        System.out.println("PASS: 200 scene/icon buffer acquisitions use two arrays and reset every depth value");
    }
}
