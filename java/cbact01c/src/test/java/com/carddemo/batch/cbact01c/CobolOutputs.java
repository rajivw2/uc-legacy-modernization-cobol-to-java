package com.carddemo.batch.cbact01c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

import com.carddemo.batch.cbact01c.io.Sysout;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Runs the Java job and compares its outputs with a directory produced by cobol-harness/run-cobol.sh. */
final class CobolOutputs {

    static final Path RESOURCES = Path.of("src/test/resources");
    static final Path INPUTS = RESOURCES.resolve("inputs");
    static final Path GOLDEN = RESOURCES.resolve("golden");

    private static final List<String> DATASETS = List.of("OUTFILE", "ARRYFILE", "VBRCFILE");

    private CobolOutputs() {
    }

    static Path inputFor(String caseName) {
        return INPUTS.resolve(caseName + ".txt");
    }

    /** Runs the Java port on {@code input} inside {@code workDir} and asserts it matches {@code cobolDir}. */
    static void assertJavaMatchesCobol(Path input, Path cobolDir, Path workDir) throws IOException {
        Path javaDir = Files.createDirectories(workDir.resolve("java"));
        var files = new JobFiles(input, javaDir.resolve("OUTFILE"),
                javaDir.resolve("ARRYFILE"), javaDir.resolve("VBRCFILE"));
        var sysout = new ByteArrayOutputStream();
        int rc = new AccountExtractJob(files, new Sysout(sysout)).run();

        int cobolRc = Integer.parseInt(Files.readString(cobolDir.resolve("RC")).trim());
        assertEquals(cobolRc, rc & 0xFF, "return code (COBOL exit status is RC mod 256)");
        assertSameBytes("SYSOUT", Files.readAllBytes(cobolDir.resolve("SYSOUT")), sysout.toByteArray(), 0);

        for (String dataset : DATASETS) {
            Path expected = cobolDir.resolve(dataset);
            Path actual = javaDir.resolve(dataset);
            assertEquals(Files.exists(expected), Files.exists(actual), dataset + " existence");
            if (Files.exists(expected)) {
                int recordLength = switch (dataset) {
                    case "OUTFILE" -> 107;
                    case "ARRYFILE" -> 110;
                    default -> 0;
                };
                assertSameBytes(dataset, Files.readAllBytes(expected), Files.readAllBytes(actual), recordLength);
            }
        }
    }

    private static void assertSameBytes(String name, byte[] expected, byte[] actual, int recordLength) {
        int limit = Math.min(expected.length, actual.length);
        for (int i = 0; i < limit; i++) {
            if (expected[i] != actual[i]) {
                String where = recordLength > 0
                        ? " (record " + (i / recordLength + 1) + ", offset " + (i % recordLength) + ")"
                        : " (" + context(expected, i) + ")";
                fail(String.format("%s differs at byte %d%s: COBOL=0x%02X Java=0x%02X",
                        name, i, where, expected[i] & 0xFF, actual[i] & 0xFF));
            }
        }
        assertEquals(expected.length, actual.length, name + " length");
    }

    private static String context(byte[] data, int index) {
        int start = index;
        while (start > 0 && data[start - 1] != '\n') {
            start--;
        }
        int end = index;
        while (end < data.length && data[end] != '\n') {
            end++;
        }
        return "line: " + new String(data, start, end - start, StandardCharsets.ISO_8859_1).stripTrailing();
    }
}
