package org.necrotic.client.world;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;

public final class ArmoryModelsRegression {
    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        Path raw = Files.createTempDirectory("levincia-armory-regression");
        Path local = raw.resolve(ArmoryModels.FIRST_MODEL + ".dat");
        HashMap<Integer, byte[]> loaded = new HashMap<>();
        try {
            require(ArmoryModels.get(ArmoryModels.FIRST_MODEL) == null, "disabled by default");
            ArmoryModels.initialize(raw.toFile(), loaded);
            for (int i = 0; i < ArmoryModels.COUNT; i++) {
                byte[] data = ArmoryModels.get(ArmoryModels.FIRST_MODEL + i);
                require(data != null && data.length > 18, "model " + i);
            }
            require(ArmoryModels.get(ArmoryModels.FIRST_MODEL - 1) == null
                    && ArmoryModels.get(ArmoryModels.FIRST_MODEL + ArmoryModels.COUNT) == null, "isolated IDs");
            require(!Files.exists(local), "bundle initialization must not write cache files");
            byte[] first = ArmoryModels.get(ArmoryModels.FIRST_MODEL);
            Files.write(local, first);
            ArmoryModels.initialize(raw.toFile(), loaded);
            require(ArmoryModels.get(ArmoryModels.FIRST_MODEL) != null, "identical legacy raw file allowed");
            Files.write(local, new byte[]{1, 2, 3});
            try {
                ArmoryModels.initialize(raw.toFile(), loaded);
                throw new AssertionError("occupied raw ID accepted");
            } catch (IllegalStateException expected) {
                require(ArmoryModels.get(ArmoryModels.FIRST_MODEL + 1) == null, "no partial registration");
            }
            require(Files.size(local) == 3, "occupied raw file preserved");
            Files.delete(local);
            loaded.put(ArmoryModels.FIRST_MODEL + 3, new byte[]{1, 2, 3});
            try {
                ArmoryModels.initialize(raw.toFile(), loaded);
                throw new AssertionError("occupied loaded ID accepted");
            } catch (IllegalStateException expected) {
                require(ArmoryModels.get(ArmoryModels.FIRST_MODEL) == null, "no partial registration");
            }
            loaded.clear();
            ArmoryModels.initialize(raw.toFile(), loaded);
            ArmoryModels.clear();
            require(ArmoryModels.get(ArmoryModels.FIRST_MODEL) == null, "unregister");
            System.out.println("PASS: all 36 Armory models, SHA-256 checks, collision gates and no cache writes");
        } finally {
            ArmoryModels.clear();
            Files.deleteIfExists(local);
            Files.deleteIfExists(raw);
        }
    }
}
