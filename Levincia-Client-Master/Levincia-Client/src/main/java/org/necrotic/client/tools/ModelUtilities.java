package org.necrotic.client.tools;

import org.necrotic.client.Signlink;
import org.necrotic.client.world.Model;

import java.io.File;
import java.io.IOException;

/**
 * Loads numbered RuneScape-format model files from the external models directory.
 * Files that are not model IDs (for example README files) are ignored.
 */
public final class ModelUtilities {

    private static final File ROOT = new File(Signlink.getCacheDirectory(), "models");

    private ModelUtilities() {
    }

    /**
     * Loads numbered .dat files without failing when the optional directory is absent.
     * OBJ/MQO files must first be converted to the client-supported model format.
     */
    public static void loadModels() throws IOException {
        if (!ROOT.exists()) {
            return;
        }
        if (!ROOT.isDirectory()) {
            throw new IOException("External models path is not a directory: " + ROOT);
        }

        File[] files = ROOT.listFiles();
        if (files == null) {
            throw new IOException("Unable to list external models directory: " + ROOT);
        }

        for (File file : files) {
            if (!file.isFile()) {
                continue;
            }
            String name = file.getName();
            if (!name.toLowerCase(java.util.Locale.ROOT).endsWith(".dat")) {
                continue;
            }
            String idText = name.substring(0, name.length() - 4);
            if (!idText.matches("[0-9]+")) {
                continue;
            }
            final int modelId;
            try {
                modelId = Integer.parseInt(idText);
            } catch (NumberFormatException e) {
                throw new IOException("Invalid model ID in filename: " + name, e);
            }
            Model.load(FileUtilities.getBytesFromFile(file), modelId);
        }
    }
}
