package com.ruse.util;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

public final class AtomicSaveFileRegression {
    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("levincia-save-test");
        Path file = directory.resolve("character.json");
        try {
            String original = "{\"level\":99}";
            String updated = "{\"level\":120,\"name\":\"Levincia\"}";
            AtomicSaveFile.write(file, original, StandardCharsets.UTF_8);
            if (!Files.readString(file).equals(original)) {
                throw new AssertionError("First save failed");
            }
            AtomicSaveFile.write(file, updated, StandardCharsets.UTF_8);
            if (!Files.readString(file).equals(updated)) {
                throw new AssertionError("Replacement was incomplete");
            }
            try {
                AtomicSaveFile.write(file, null, StandardCharsets.UTF_8);
                throw new AssertionError("Expected unsuccessful save");
            } catch (NullPointerException expected) {
                if (!Files.readString(file).equals(updated)) {
                    throw new AssertionError("Failed save damaged the previous character file");
                }
            }
            try (Stream<Path> entries = Files.list(directory)) {
                if (entries.count() != 1) {
                    throw new AssertionError("Temporary save file was left behind");
                }
            }
            System.out.println("Atomic character save regression: PASS");
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(directory);
        }
    }
}
