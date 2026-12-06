// This file is part of the RocketEdge maintenance fork of IBC (GPL-3.0-or-later).
// Added by RocketEdge on 2026-12-06 (GPL section 5(a) notice): checks of test/run-tests.sh, the
// runner build.yml and release.yml call (docs/changes.md, 2026-12-06).

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.stream.Stream;

/**
 * Checks that {@code test/run-tests.sh} refuses to pass when a test would silently never run.
 * Run as a plain program, like the other test classes: one line per check, exit status 1 when any
 * failed. It runs the real script with bash in a temporary directory that holds only the sources
 * a check needs, so it needs {@code bash} and {@code javac} on the PATH (CI and the test image
 * have both) and must start in the repository root, where {@code run-tests.sh} runs it.
 *
 * <p>Why: the runner runs only classes named {@code *Test}. A test file named otherwise compiled
 * and then never ran, and a run with no test class at all could pass, so a lost test would go
 * unnoticed in CI. The runner now stops with exit status 2 and a message in both cases.
 */
public final class RunTestsScriptTest {

    private static final Path SCRIPT = Paths.get("test", "run-tests.sh").toAbsolutePath();

    private static int failures = 0;

    private RunTestsScriptTest() {
    }

    /**
     * Runs every check and exits with status 1 when one failed.
     *
     * @param args ignored
     * @throws IOException when a temporary directory cannot be written or the script not started
     * @throws InterruptedException when interrupted while the script runs
     */
    public static void main(String[] args) throws IOException, InterruptedException {
        aMisnamedTestSourceStopsTheRunBeforeAnyTestRuns();
        noTestSourceStopsTheRunWithItsOwnMessage();
        if (failures > 0) {
            System.out.println(failures + " check(s) failed");
            System.exit(1);
        }
        System.out.println("all checks passed");
    }

    private static void check(String name, String expected, String actual) {
        if (expected.equals(actual)) {
            System.out.println("ok   " + name);
        } else {
            failures++;
            System.out.println("FAIL " + name + System.lineSeparator()
                    + "     expected: [" + expected + "]" + System.lineSeparator()
                    + "     actual:   [" + actual + "]");
        }
    }

    /** The exit status and the combined output of one run of the script. */
    private static final class ScriptRun {
        final int status;
        final String output;

        ScriptRun(int status, String output) {
            this.status = status;
            this.output = output;
        }
    }

    /**
     * Runs {@code bash test/run-tests.sh <dir>/no-jars} in {@code workDir} and waits for it.
     *
     * @param workDir the directory to run in; its {@code test/} holds the sources of the check
     * @return the exit status and the output (standard error merged into standard output)
     */
    private static ScriptRun runScript(Path workDir) throws IOException, InterruptedException {
        Process process = new ProcessBuilder("bash", SCRIPT.toString(), workDir.resolve("no-jars").toString())
                .directory(workDir.toFile())
                .redirectErrorStream(true)
                .start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return new ScriptRun(process.waitFor(), output);
    }

    /** Deletes {@code dir} and everything in it; a check's leftovers must not fail the run. */
    private static void deleteQuietly(Path dir) {
        try (Stream<Path> paths = Files.walk(dir)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        } catch (IOException e) {
            System.out.println("note: could not delete " + dir + ": " + e.getClass().getName());
        }
    }

    private static void aMisnamedTestSourceStopsTheRunBeforeAnyTestRuns() throws IOException, InterruptedException {
        // A valid test class beside a helper: without the name check both compile, SampleTest
        // runs and passes, and the helper's checks (if it had any) would never run.
        Path workDir = Files.createTempDirectory("run-tests-misnamed");
        try {
            Path testDir = Files.createDirectories(workDir.resolve("test"));
            Files.writeString(testDir.resolve("SampleTest.java"), "public class SampleTest {"
                    + " public static void main(String[] args) { System.out.println(\"sample ran\"); } }");
            Files.writeString(testDir.resolve("Helper.java"), "class Helper { }");
            ScriptRun run = runScript(workDir);
            String actual = "exit " + run.status
                    + (run.output.contains("test/Helper.java") ? ", names test/Helper.java" : ", output: " + run.output.trim())
                    + (run.output.contains("sample ran") ? ", ran SampleTest" : "");
            check("a test source not named *Test.java stops the run before any test runs",
                    "exit 2, names test/Helper.java", actual);
        } finally {
            deleteQuietly(workDir);
        }
    }

    private static void noTestSourceStopsTheRunWithItsOwnMessage() throws IOException, InterruptedException {
        // javac alone also exits 2 without sources, so the message tells the two apart.
        Path workDir = Files.createTempDirectory("run-tests-empty");
        try {
            Files.createDirectories(workDir.resolve("test"));
            ScriptRun run = runScript(workDir);
            String actual = "exit " + run.status
                    + (run.output.contains("no test class ran") ? ", says no test class ran" : ", output: " + run.output.trim());
            check("no test source stops the run with its own message", "exit 2, says no test class ran", actual);
        } finally {
            deleteQuietly(workDir);
        }
    }
}
