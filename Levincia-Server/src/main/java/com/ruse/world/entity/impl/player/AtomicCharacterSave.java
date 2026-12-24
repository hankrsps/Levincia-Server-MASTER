package com.ruse.world.entity.impl.player;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Objects;

/**
 * Replaces a character snapshot only after the complete replacement has been
 * written and flushed. Never opens the last good snapshot for truncation.
 */
public final class AtomicCharacterSave {
    private AtomicCharacterSave() {}

    public static void write(Path destination, String snapshot, Charset charset) throws IOException {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(charset, "charset");
        Path target = destination.toAbsolutePath().normalize();
        Path parent = target.getParent();
        if (parent == null) throw new IOException("Character save has no parent directory");
        Files.createDirectories(parent);

        // Encode first: a failure here must not touch the existing save.
        ByteBuffer bytes = ByteBuffer.wrap(snapshot.getBytes(charset));
        Path temporary = Files.createTempFile(parent, ".character-", ".tmp");
        try {
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE,
                    StandardOpenOption.TRUNCATE_EXISTING)) {
                while (bytes.hasRemaining()) channel.write(bytes);
                channel.force(true);
            }
            // Keep both files on the same filesystem. If atomic replacement
            // is not supported, fail closed rather than risking truncation.
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
