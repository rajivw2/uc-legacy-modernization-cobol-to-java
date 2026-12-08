package com.carddemo.batch.cbact01c;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Compiles and runs the original CBACT01C with GnuCOBOL on each sample input and compares the
 * Java port with it. Skipped when {@code cobc} is not installed.
 */
@EnabledIf("cobcAvailable")
class LiveCobolEquivalenceTest {

    private static final Path HARNESS = Path.of("cobol-harness/run-cobol.sh");

    @TempDir
    Path workDir;

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"acctdata", "edge-cases", "empty", "missing-acctfile"})
    void javaOutputMatchesFreshCobolRun(String caseName) throws Exception {
        Path input = CobolOutputs.inputFor(caseName);
        Path cobolDir = workDir.resolve("cobol");
        Process process = new ProcessBuilder("bash", HARNESS.toString(), input.toString(), cobolDir.toString())
                .redirectErrorStream(true)
                .start();
        String log = new String(process.getInputStream().readAllBytes());
        process.waitFor(5, TimeUnit.MINUTES);
        assertEquals(0, process.exitValue(), "run-cobol.sh failed:\n" + log);

        CobolOutputs.assertJavaMatchesCobol(input, cobolDir, workDir);
    }

    static boolean cobcAvailable() {
        try {
            Process process = new ProcessBuilder("cobc", "--version").redirectErrorStream(true).start();
            process.getInputStream().readAllBytes();
            return process.waitFor(30, TimeUnit.SECONDS) && process.exitValue() == 0 && Files.isRegularFile(HARNESS);
        } catch (IOException | InterruptedException e) {
            return false;
        }
    }
}
