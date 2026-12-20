package org.necrotic.client;

import org.necrotic.Configuration;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Downloads and validates the optional full-cache update. */
public class CacheDownloader {
    private static final String CACHE_FILE_NAME = "." + Configuration.CLIENT_NAME + ".zip";
    private static final String CACHE_URL = "https://www.dropbox.com/s/k1s1smkiykb8elo/.Avalon.zip?dl=1";
    private static final String NEWEST_VERSION_FILE_URL = "https://www.dropbox.com/s/xjq5otq1ffxppnr/cache_version.txt?dl=1";
    private static final String CURRENT_VERSION_FILE = "cache_version.txt";
    private static final int CONNECT_TIMEOUT_MS = 8000;
    private static final int READ_TIMEOUT_MS = 15000;

    public static final String URL_TO_LOADING_IMAGES = "https://" + Configuration.CLIENT_NAME + "317.com/resources/";
    public static final String MIRROR_URL_TO_LOADING_IMAGES = URL_TO_LOADING_IMAGES;
    public static volatile boolean UPDATING = true;

    public static boolean updatedCache() {
        try {
            // Levincia currently ships with manual cache updates disabled.
            // Respect this before contacting the old version/download hosts.
            if (Configuration.STOP_CACHE_UPDATES) {
                return true;
            }
            double newest = getNewestVersion();
            double current = getCurrentVersion();
            if (!Double.isFinite(newest) || newest < 0) {
                return false;
            }
            if (cacheDownloadRequired(newest, current) || forceUpdateCache()) {
                downloadCache();
                Path directory = Paths.get(Signlink.getCacheDirectory());
                Path archive = directory.resolve(CACHE_FILE_NAME);
                try {
                    // Windows cannot reliably replace open cache files. Reopen
                    // the installed (or restored) cache before the client uses it.
                    Signlink.release();
                    CacheArchiveInstaller.install(archive, directory, Client.CACHE_INDEX_COUNT);
                } finally {
                    Signlink.openCacheFiles();
                }
                setLatestCacheVersion(newest);
                Files.deleteIfExists(archive);
            }
            return true;
        } catch (IOException | RuntimeException e) {
            System.err.println("Cache update was not completed: " + e.getMessage());
            return false;
        } finally {
            UPDATING = false;
        }
    }

    public static boolean forceUpdateCache() {
        String host = Configuration.SERVER_HOST();
        return Configuration.FORCE_CACHE_UPDATE && ("localhost".equalsIgnoreCase(host)
                || "127.0.0.1".equals(host) || "::1".equals(host));
    }

    public static boolean cacheDownloadRequired(double newest, double current) {
        return Double.isFinite(newest) && newest > current;
    }

    private static HttpURLConnection open(String address) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
        connection.setReadTimeout(READ_TIMEOUT_MS);
        connection.addRequestProperty("User-Agent", "Levincia-Client");
        return connection;
    }

    public static void downloadCache() throws IOException {
        Path directory = Paths.get(Signlink.getCacheDirectory());
        Files.createDirectories(directory);
        Path temporary = Files.createTempFile(directory, ".cache-download-", ".part");
        HttpURLConnection connection = null;
        try {
            connection = open(CACHE_URL);
            int response = connection.getResponseCode();
            if (response != HttpURLConnection.HTTP_OK) {
                throw new IOException("Cache host returned HTTP " + response);
            }
            long length = connection.getContentLengthLong();
            long total = 0;
            try (InputStream input = connection.getInputStream();
                 OutputStream output = Files.newOutputStream(temporary)) {
                byte[] buffer = new byte[65536];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    output.write(buffer, 0, count);
                    total += count;
                    if (length > 0 && Client.getClient() != null) {
                        int progress = (int) Math.min(100L, total * 100L / length);
                        Client.getClient().setLoadingPercentage(progress);
                    }
                }
            }
            if (total == 0 || (length >= 0 && length != total)) {
                throw new IOException("Incomplete cache download");
            }
            ClientFileIO.moveReplace(temporary, directory.resolve(CACHE_FILE_NAME));
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
            Files.deleteIfExists(temporary);
        }
    }

    public static double getCurrentVersion() {
        Path file = Paths.get(Signlink.getCacheDirectory(), CURRENT_VERSION_FILE);
        try {
            double version = Double.parseDouble(Files.readString(file, StandardCharsets.UTF_8).trim());
            return Double.isFinite(version) && version >= 0 ? version : 0.0;
        } catch (IOException | NumberFormatException e) {
            return 0.0;
        }
    }

    public static double getNewestVersion() {
        HttpURLConnection connection = null;
        try {
            connection = open(NEWEST_VERSION_FILE_URL);
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                return Double.NaN;
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    connection.getInputStream(), StandardCharsets.UTF_8))) {
                String line = reader.readLine();
                return line == null ? Double.NaN : Double.parseDouble(line.trim());
            }
        } catch (IOException | NumberFormatException e) {
            System.out.println("Cache version service unavailable; keeping current cache.");
            return Double.NaN;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    public static void setLatestCacheVersion(double newest) throws IOException {
        ClientFileIO.writeText(Paths.get(Signlink.getCacheDirectory(), CURRENT_VERSION_FILE),
                Double.toString(newest), StandardCharsets.UTF_8);
    }
}
