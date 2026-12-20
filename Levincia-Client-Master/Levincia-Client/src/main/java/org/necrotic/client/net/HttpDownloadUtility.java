package org.necrotic.client.net;

import org.necrotic.client.ClientFileIO;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Downloads optional client artwork without leaving half-written files. */
public class HttpDownloadUtility {
    private static final int BUFFER_SIZE = 8192;
    private static final long MAX_ASSET_BYTES = 16L * 1024 * 1024;
    private static final int CONNECT_TIMEOUT_MS = 4000;
    private static final int READ_TIMEOUT_MS = 8000;
    private static final long OFFLINE_COOLDOWN_MS = 30_000;
    private static final Map<String, Long> RETRY_AFTER = new ConcurrentHashMap<>();

    public static boolean downloadFile(String fileURL, String saveDir) {
        HttpURLConnection connection = null;
        Path temporary = null;
        String host = null;
        try {
            URL url = new URL(fileURL);
            host = url.getHost().toLowerCase(java.util.Locale.ROOT);
            if (System.currentTimeMillis() < RETRY_AFTER.getOrDefault(host, 0L)) {
                return false;
            }
            // The caller requested a specific local filename. Never trust a
            // remote Content-Disposition header to choose a filesystem path.
            String path = url.getPath();
            String fileName = path.substring(path.lastIndexOf('/') + 1);
            if (fileName.isEmpty() || fileName.equals(".") || fileName.equals("..")
                    || fileName.contains("\\") || fileName.contains(":")) {
                throw new IOException("Invalid download filename");
            }
            Path directory = Paths.get(saveDir).toAbsolutePath().normalize();
            Files.createDirectories(directory);
            Path target = directory.resolve(fileName);
            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.addRequestProperty("User-Agent", "Levincia-Client");
            int response = connection.getResponseCode();
            if (response != HttpURLConnection.HTTP_OK) {
                // Avoid repeating a failed host lookup for other optional images.
                if (response >= 500) {
                    RETRY_AFTER.put(host, System.currentTimeMillis() + OFFLINE_COOLDOWN_MS);
                }
                System.out.println("Optional asset unavailable (HTTP " + response + "): " + fileName);
                return false;
            }
            temporary = Files.createTempFile(directory, ".asset-", ".part");
            long length = connection.getContentLengthLong();
            if (length > MAX_ASSET_BYTES) {
                throw new IOException("Optional client asset exceeds size limit");
            }
            long total = 0;
            try (InputStream input = connection.getInputStream();
                 OutputStream output = Files.newOutputStream(temporary)) {
                byte[] buffer = new byte[BUFFER_SIZE];
                int read;
                while ((read = input.read(buffer)) != -1) {
                    total += read;
                    if (total > MAX_ASSET_BYTES) {
                        throw new IOException("Optional client asset exceeds size limit");
                    }
                    output.write(buffer, 0, read);
                }
            }
            if (total == 0 || (length >= 0 && length != total)) {
                throw new IOException("Incomplete asset download");
            }
            if (fileName.toLowerCase(java.util.Locale.ROOT).endsWith(".png")) {
                byte[] signature = {(byte) 137, 80, 78, 71, 13, 10, 26, 10};
                try (InputStream input = Files.newInputStream(temporary)) {
                    if (!java.util.Arrays.equals(signature, input.readNBytes(signature.length))) {
                        throw new IOException("Expected a PNG image");
                    }
                }
            }
            ClientFileIO.moveReplace(temporary, target);
            RETRY_AFTER.remove(host);
            return true;
        } catch (IOException | RuntimeException e) {
            if (host != null) {
                RETRY_AFTER.put(host, System.currentTimeMillis() + OFFLINE_COOLDOWN_MS);
            }
            System.out.println("Optional client asset download failed: " + e.getMessage());
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException ignored) {
                    // An orphan temporary file must not prevent the client starting.
                }
            }
        }
    }
}
