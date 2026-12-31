package org.necrotic.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Stage and validate a complete cache archive before touching the installed cache. */
final class CacheArchiveInstaller {
    private static final long MAX_EXTRACTED_BYTES = 8L * 1024 * 1024 * 1024;
    private static final int MAX_ENTRIES = 100_000;

    private CacheArchiveInstaller() {
    }

    static void install(Path archive, Path cacheDirectory, int indexCount) throws IOException {
        Files.createDirectories(cacheDirectory);
        Path cacheRoot = cacheDirectory.toRealPath();
        Path stage = Files.createTempDirectory(cacheRoot.getParent(), ".levincia-cache-stage-");
        Path backup = null;
        List<Path> installed = new ArrayList<>();
        List<Path> backedUp = new ArrayList<>();
        boolean preserveBackup = false;

        try {
            unpack(archive, stage);
            if (!Files.isRegularFile(stage.resolve("main_file_cache.dat"))
                    || Files.size(stage.resolve("main_file_cache.dat")) == 0) {
                throw new IOException("Cache archive is missing main_file_cache.dat");
            }
            for (int i = 0; i < indexCount; i++) {
                if (!Files.isRegularFile(stage.resolve("main_file_cache.idx" + i))) {
                    throw new IOException("Cache archive is missing index " + i);
                }
            }

            List<Path> files;
            try (Stream<Path> walk = Files.walk(stage)) {
                files = walk.filter(Files::isRegularFile).map(stage::relativize)
                        // The updater, not the archive, publishes the new version.
                        .filter(relative -> !relative.toString().equalsIgnoreCase("cache_version.txt"))
                        .sorted().collect(Collectors.toList());
            }

            // Validate every destination before making any change.
            for (Path relative : files) {
                checkedTarget(cacheRoot, relative);
                if (relative.getNameCount() == 1 && relative.getFileName().toString()
                        .equalsIgnoreCase(archive.getFileName().toString())) {
                    throw new IOException("Archive attempts to overwrite its update metadata");
                }
            }
            backup = Files.createTempDirectory(cacheRoot.getParent(), ".levincia-cache-backup-");
            for (Path relative : files) {
                Path target = checkedTarget(cacheRoot, relative);
                Files.createDirectories(target.getParent());
                if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
                    Path oldFile = backup.resolve(relative);
                    Files.createDirectories(oldFile.getParent());
                    ClientFileIO.moveReplace(target, oldFile);
                    backedUp.add(relative);
                }
                ClientFileIO.moveReplace(stage.resolve(relative), target);
                installed.add(relative);
            }
        } catch (IOException | RuntimeException failure) {
            // Roll back a partially installed cache, retaining the backup if a
            // filesystem problem prevents full rollback.
            IOException rollbackError = null;
            for (int i = installed.size() - 1; i >= 0; i--) {
                try {
                    Files.deleteIfExists(cacheRoot.resolve(installed.get(i)));
                } catch (IOException e) {
                    rollbackError = e;
                }
            }
            for (int i = backedUp.size() - 1; i >= 0; i--) {
                Path relative = backedUp.get(i);
                try {
                    ClientFileIO.moveReplace(backup.resolve(relative), cacheRoot.resolve(relative));
                } catch (IOException e) {
                    if (rollbackError == null) {
                        rollbackError = e;
                    } else {
                        rollbackError.addSuppressed(e);
                    }
                }
            }
            if (rollbackError != null) {
                preserveBackup = true;
                failure.addSuppressed(rollbackError);
                System.err.println("Cache rollback incomplete; original files retained at " + backup);
            }
            if (failure instanceof IOException) {
                throw (IOException) failure;
            }
            throw new IOException("Cache update failed", failure);
        } finally {
            cleanup(stage);
            if (!preserveBackup && backup != null) {
                cleanup(backup);
            }
        }
    }

    private static void unpack(Path archive, Path stage) throws IOException {
        long total = 0;
        int entryCount = 0;
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (++entryCount > MAX_ENTRIES) {
                    throw new IOException("Too many cache archive entries");
                }
                String name = entry.getName().replace('\\', '/');
                if (name.isEmpty() || name.startsWith("/") || name.contains(":")) {
                    throw new IOException("Invalid archive entry");
                }
                Path relative = Paths.get(name);
                for (Path component : relative) {
                    if (component.toString().equals("..")) {
                        throw new IOException("Archive path escapes cache directory");
                    }
                }
                Path output = stage.resolve(relative).normalize();
                if (!output.startsWith(stage) || output.equals(stage)) {
                    throw new IOException("Archive path escapes cache directory");
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(output);
                    continue;
                }
                Files.createDirectories(output.getParent());
                if (Files.exists(output)) {
                    throw new IOException("Duplicate archive file: " + name);
                }
                CRC32 crc = new CRC32();
                long written = 0;
                try (InputStream input = zip.getInputStream(entry);
                     OutputStream out = Files.newOutputStream(output)) {
                    byte[] buffer = new byte[65536];
                    int count;
                    while ((count = input.read(buffer)) != -1) {
                        total += count;
                        written += count;
                        if (total > MAX_EXTRACTED_BYTES) {
                            throw new IOException("Cache archive exceeds extraction limit");
                        }
                        out.write(buffer, 0, count);
                        crc.update(buffer, 0, count);
                    }
                }
                if (entry.getSize() != written || entry.getCrc() != crc.getValue()) {
                    throw new IOException("Corrupt cache archive entry: " + name);
                }
            }
        }
    }

    private static Path checkedTarget(Path root, Path relative) throws IOException {
        Path target = root.resolve(relative).normalize();
        if (!target.startsWith(root) || target.equals(root)) {
            throw new IOException("Invalid cache destination");
        }
        Path current = root;
        for (Path component : relative) {
            current = current.resolve(component);
            if (Files.isSymbolicLink(current)) {
                throw new IOException("Cache destination contains a symbolic link: " + relative);
            }
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS)) {
                if (current.equals(target) && !Files.isRegularFile(current, LinkOption.NOFOLLOW_LINKS)
                        || !current.equals(target) && !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) {
                    throw new IOException("Cache destination has an unexpected file type: " + relative);
                }
            }
        }
        return target;
    }

    private static void cleanup(Path directory) {
        try (Stream<Path> walk = Files.walk(directory)) {
            for (Path entry : walk.sorted(Comparator.reverseOrder()).collect(Collectors.toList())) {
                Files.deleteIfExists(entry);
            }
        } catch (IOException e) {
            System.err.println("Could not remove temporary cache directory: " + directory);
        }
    }
}
