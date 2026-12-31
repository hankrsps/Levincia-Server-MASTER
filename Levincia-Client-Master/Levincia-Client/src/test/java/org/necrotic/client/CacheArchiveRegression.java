package org.necrotic.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class CacheArchiveRegression {
    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("levincia-cache-test");
        Path cache = Files.createDirectory(directory.resolve("cache"));
        Path archive = directory.resolve("test.zip");
        Path dat = cache.resolve("main_file_cache.dat");
        Path version = cache.resolve("cache_version.txt");
        Path custom = cache.resolve("custom-model.dat");
        Files.writeString(dat, "old cache");
        Files.writeString(version, "1.0");
        Files.writeString(custom, "keep me");
        try {
            archive(archive, false, false);
            CacheArchiveInstaller.install(archive, cache, 2);
            check(Files.readString(dat).equals("new cache"), "cache replaced");
            check(Files.readString(cache.resolve("main_file_cache.idx1")).equals("index1"), "index installed");
            check(Files.readString(version).equals("1.0"), "archive cannot overwrite version marker");
            check(Files.readString(custom).equals("keep me"), "unrelated custom file preserved");

            Files.writeString(dat, "existing cache");
            archive(archive, true, false);
            expectRejected(archive, cache);
            check(!Files.exists(directory.resolve("escaped.txt")), "zip traversal rejected");
            check(Files.readString(dat).equals("existing cache"), "unsafe archive leaves old cache intact");

            archive(archive, false, true);
            expectRejected(archive, cache);
            check(Files.readString(dat).equals("existing cache"), "incomplete archive leaves old cache intact");

            Files.writeString(archive, "not a zip");
            expectRejected(archive, cache);
            check(Files.readString(dat).equals("existing cache"), "invalid zip leaves old cache intact");
            System.out.println("Cache archive regression: PASS");
        } finally {
            try (Stream<Path> walk = Files.walk(directory)) {
                for (Path file : (Iterable<Path>) walk.sorted(Comparator.reverseOrder())::iterator) {
                    Files.deleteIfExists(file);
                }
            }
        }
    }

    private static void archive(Path file, boolean traversal, boolean omitIndex) throws IOException {
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(file))) {
            entry(out, "main_file_cache.dat", "new cache");
            entry(out, "main_file_cache.idx0", "index0");
            if (!omitIndex) {
                entry(out, "main_file_cache.idx1", "index1");
            }
            entry(out, "cache_version.txt", "999");
            if (traversal) {
                entry(out, "../escaped.txt", "unsafe");
            }
        }
    }

    private static void entry(ZipOutputStream out, String name, String text) throws IOException {
        out.putNextEntry(new ZipEntry(name));
        out.write(text.getBytes(StandardCharsets.UTF_8));
        out.closeEntry();
    }

    private static void expectRejected(Path archive, Path cache) throws IOException {
        try {
            CacheArchiveInstaller.install(archive, cache, 2);
            throw new AssertionError("Expected archive rejection");
        } catch (IOException expected) {
            // Expected failure before replacing the existing cache.
        }
    }

    private static void check(boolean value, String message) {
        if (!value) {
            throw new AssertionError(message);
        }
    }
}
