import com.ruse.world.entity.impl.player.AtomicCharacterSave;
import com.ruse.world.content.progressionzone.ProgressionState;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public final class StabilitySmokeTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) throws IOException {
        int[] goals = {10, 20, 30, 50, 75, 100};
        boolean[] done = ProgressionState.normalizeCompleted(new boolean[]{false, true}, goals.length);
        int[] counts = ProgressionState.normalizeKills(new int[]{-9, 1, 123456}, done, goals);
        check(Arrays.equals(counts, new int[]{0, 20, 30, 0, 0, 0}), "Legacy count normalization");
        check(ProgressionState.firstIncomplete(done) == 0, "Legacy skipped phase must not skip earlier incomplete phase");
        check(!ProgressionState.recordKill(counts, done, goals, 2, 1), "Out-of-order kill denied");
        check(!ProgressionState.recordKill(counts, done, goals, -1, 1), "Invalid phase denied");
        check(counts[2] == 30, "Legacy progress retained");
        for (int i = 0; i < 4; i++) check(!ProgressionState.recordKill(counts, done, goals, 0, 2), "Not ready");
        check(ProgressionState.recordKill(counts, done, goals, 0, 2), "Double credit completion");
        done[0] = true;
        check(!ProgressionState.recordKill(counts, done, goals, 0, 1), "Completed phases cannot claim again");
        check(ProgressionState.firstIncomplete(done) == 2, "Skip only recorded completions");
        done[2] = true;
        done[3] = true; done[4] = true;
        counts[5] = 99;
        check(ProgressionState.recordKill(counts, done, goals, 5, 2) && counts[5] == 100, "Cap final kill count");
        done[5] = true;
        check(ProgressionState.firstIncomplete(done) == -1, "All six complete");
        check(!ProgressionState.recordKill(counts, done, goals, 5, 1), "Final repeat denied");
        check(ProgressionState.percent(8, 10) == 80 && ProgressionState.percent(150, 75) == 100, "UI percentage");
        check(ProgressionState.normalizeCompleted(null, goals.length).length == 6, "Null legacy flags");
        check(ProgressionState.normalizeKills(null, new boolean[6], goals).length == 6, "Null legacy counts");

        Path temp = Files.createTempDirectory("levincia-save-test-");
        try {
            Path target = temp.resolve("chars").resolve("test.json");
            AtomicCharacterSave.write(target, "{\"version\":1}", StandardCharsets.UTF_8);
            check(Files.readString(target).equals("{\"version\":1}"), "Initial save");
            AtomicCharacterSave.write(target, "{\"version\":2,\"name\":\"test\"}", StandardCharsets.UTF_8);
            check(Files.readString(target).contains("\"version\":2"), "Replacement save");
            boolean failed = false;
            try { AtomicCharacterSave.write(target, null, StandardCharsets.UTF_8); }
            catch (NullPointerException e) { failed = true; }
            check(failed && Files.readString(target).contains("\"version\":2"), "Old snapshot survives bad input");
            Path directoryTarget = target.getParent().resolve("do-not-overwrite");
            Files.createDirectory(directoryTarget);
            Files.writeString(directoryTarget.resolve("marker"), "unchanged");
            failed = false;
            try { AtomicCharacterSave.write(directoryTarget, "bad", StandardCharsets.UTF_8); }
            catch (IOException e) { failed = true; }
            check(failed && Files.readString(directoryTarget.resolve("marker")).equals("unchanged"), "Failed move leaves destination intact");
            try (java.util.stream.Stream<Path> files = Files.list(target.getParent())) {
                check(files.noneMatch(p -> p.getFileName().toString().endsWith(".tmp")), "Temporary files cleaned");
            }
        } finally {
            try (java.util.stream.Stream<Path> files = Files.walk(temp)) {
                for (Path f : files.sorted(java.util.Comparator.reverseOrder()).toArray(Path[]::new)) Files.delete(f);
            }
        }
        System.out.println("PASS: progression state and atomic character save");
    }
}
