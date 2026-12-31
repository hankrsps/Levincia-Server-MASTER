package org.necrotic.client.world;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Verified, isolated original Armory meshes. No cache files are written. */
public final class ArmoryModels {
    public static final int FIRST_MODEL = 2000000200;
    public static final int COUNT = 36;
    private static final String[] HASHES = {
            "a6c4215d9dc79ca35891eb096a410d22c05d8123621dd7d9ec05e869649f749c",
            "4de353706452e1ee146c33eaef53c3686f44e99c64300891b32e519e3c8e2402",
            "bc110f74906e7fe793a366ffff155ed8209c005d257c0ed062a464a5c3f0e5bf",
            "cdf7d419ee282255c788c983b727554b2124d0c365cd8517560a5642519dd361",
            "69f4fb8ba239382a99e95fc52ff0d23d1762a36dd184e579b6fd40ffdf92cdea",
            "e54767b82eae5022a2620af63795f797b90df07d9808321f5addc81de5330c32",
            "05babe08fa89904caf0f43b64873946fed2f5ace12797f96afafd4bd2fb9bda5",
            "55c1bfc3c6bc43de0eabea5d5292b9bca2769c8bcb934244aa384c52fc24180f",
            "74bfe078560bf162ab9f41e879af347f2b4907bd350db77a42f96398383d6f08",
            "277bdd1fbb23576116237af15722d2a08f161cad13848332381778002d3a1fb1",
            "01abebaed10428f1fd60c12ae0a525873d458ae203dad676c80ce3a6be8efc68",
            "d90f7f79275a0ed651ae8c00d69a96b76715331ed7d11eb5511861b521bc3ca3",
            "843bd08dd146f089be398bb3a4317d99cb10dc685d6917ba1bc5d0b338699adc",
            "0ef4122a69c8987faab447f33fa34d663d36515aa175704ddef43f579d7834f4",
            "b70d95c4fa256bb3e51dcf7b34380a2420723ebb6e2e0bee2660e94809e093f2",
            "ff13ff4cd25dc4f7ea1e647b189c9ed8a87ab0fd268cf07d5641e44762f30b8e",
            "d85f8ccd48ba97d25e49f4a8b973312076d292ccc3a89d521c67467a047bf049",
            "eb3ff9472ace948e4ece9748c882bf63e82c8863f530bf75083d46716b5aba81",
            "3b0c855dbcc29622b639b2f51fb571af07c4df60066f1b0701bded5266948ff3",
            "24384b9d5b19c92cd6e8f675bc4ff119d7e9bd94174b99e40d4050a8b6cb2e3a",
            "b0eee4028de01fb2b0595b3c823700d1c72550d16c3906ec293fcb3673c5b7ef",
            "895ab9e059ff909fe0f2141fa8f13f2c4c2e084e49568e8924d671b815f87d95",
            "494c01f01fde4e22c84e455b5b1886cf7f7e9134a5f12eb8839fb861409b40f0",
            "24ee3ee07895fe10763174757267ab84241acce9d339cfe4469f9909faddcf53",
            "eaee76603c37b82712c0446fc17f1e80b8cba7edde69a71615fcbaac1aacbcde",
            "26ccffb57aa9c5a0d50f0580cfa275f71761ca106e69302facfa1d91ced7aeac",
            "cb64953bd3f218fe5afce9821059b42383a2ee73976cd730788839c9d8b5c4af",
            "5d4d1ef268586c86c4474333f8d583ebb962829eb5b022e813fb12dc9273054d",
            "3822a8d334f6d84da45baa942642037d4bf3da3a33abad4108925de5320b431d",
            "1dc89afa9a3730528be756e30c38c18083f2dd1f5f5ba4c783baffa7d5cfd366",
            "493bcf246eaec8d962d17fdf672883da14c4a3ebcc8c5efc2084b3eaff526c6d",
            "5fa455e1878ffdd62a71030cdb06edc5ac20f7756cf4249b9c8a20ca3cfd0ff1",
            "e60f74d3c0f772d7e0cde8c6dfdec5c2e315df5b72ae81b8df7e60f977ff9712",
            "87233aaf9829c94f8e9c1bf875b0f36280d82dc3d8a5911bb2d807a11fd17918",
            "09b92e82be93a5479263994d910fbe50bdcf7e15070a135ac50c1b88ff59ed1c",
            "e00ac2cc1aedca57ce43d300e33d443e7c3a6991bf81963ab79d630ef5883caa"
    };

    private static volatile Map<Integer, byte[]> active = Collections.emptyMap();

    private ArmoryModels() {}

    public static byte[] get(int id) {
        return id >= FIRST_MODEL && id < FIRST_MODEL + COUNT ? active.get(id) : null;
    }

    public static void clear() {
        active = Collections.emptyMap();
    }

    public static void initialize(File raw, Map<Integer, byte[]> existing) {
        clear();
        try (InputStream input = ArmoryModels.class.getResourceAsStream("/levincia/armory/models.zip")) {
            if (input == null) {
                throw new IOException("Missing bundled Armory models");
            }
            Map<Integer, byte[]> verified = new HashMap<>();
            try (ZipInputStream zip = new ZipInputStream(input)) {
                ZipEntry entry;
                while ((entry = zip.getNextEntry()) != null) {
                    String name = entry.getName();
                    if (entry.isDirectory() || !name.matches("20000002[0-3][0-9]\\.dat")) {
                        throw new IOException("Unexpected Armory asset: " + name);
                    }
                    int id = Integer.parseInt(name.substring(0, name.length() - 4));
                    int index = id - FIRST_MODEL;
                    if (index < 0 || index >= COUNT || verified.containsKey(id)) {
                        throw new IOException("Unexpected or duplicate Armory model: " + id);
                    }
                    byte[] data = zip.readNBytes(65537);
                    if (data.length < 18 || data.length > 65536 || !HASHES[index].equals(sha256(data))) {
                        throw new IOException("Armory model failed integrity check: " + id);
                    }
                    Path local = raw.toPath().resolve(name);
                    if (Files.exists(local) && (!Files.isRegularFile(local)
                            || Files.size(local) != data.length || !Arrays.equals(Files.readAllBytes(local), data))) {
                        throw new IOException("Armory raw model ID already occupied: " + id);
                    }
                    if (existing.containsKey(id) && !Arrays.equals(existing.get(id), data)) {
                        throw new IOException("Armory model ID already loaded: " + id);
                    }
                    verified.put(id, data);
                    zip.closeEntry();
                }
            }
            if (verified.size() != COUNT) {
                throw new IOException("Incomplete Armory models: " + verified.size());
            }
            active = Collections.unmodifiableMap(verified);
        } catch (IOException | NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Armory disabled: " + ex.getMessage(), ex);
        }
    }

    private static String sha256(byte[] data) throws NoSuchAlgorithmException {
        StringBuilder hex = new StringBuilder(64);
        for (byte value : MessageDigest.getInstance("SHA-256").digest(data)) {
            hex.append(Character.forDigit((value & 0xff) >>> 4, 16));
            hex.append(Character.forDigit(value & 15, 16));
        }
        return hex.toString();
    }
}
