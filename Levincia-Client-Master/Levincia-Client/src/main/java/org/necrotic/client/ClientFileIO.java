package org.necrotic.client;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Shared same-directory replacement for fully written client files. */
public final class ClientFileIO {
    private ClientFileIO() {
    }

    public static void moveReplace(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public static void writeText(Path destination, String contents, Charset charset) throws IOException {
        Path target = destination.toAbsolutePath().normalize();
        Files.createDirectories(target.getParent());
        Path temporary = Files.createTempFile(target.getParent(), ".levincia-write-", ".tmp");
        try {
            Files.write(temporary, contents.getBytes(charset));
            moveReplace(temporary, target);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
