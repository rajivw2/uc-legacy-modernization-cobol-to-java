package com.carddemo.batch.cbact01c;

import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;

/** The job's datasets, named after the CBACT01C DD names. */
public record JobFiles(Path accountFile, Path outFile, Path arrayFile, Path vbrcFile) {

    public JobFiles {
        Objects.requireNonNull(accountFile, "ACCTFILE");
        Objects.requireNonNull(outFile, "OUTFILE");
        Objects.requireNonNull(arrayFile, "ARRYFILE");
        Objects.requireNonNull(vbrcFile, "VBRCFILE");
    }

    /** Resolves files from environment variables ACCTFILE, OUTFILE, ARRYFILE and VBRCFILE. */
    public static JobFiles fromEnvironment(Map<String, String> env) {
        return new JobFiles(path(env, "ACCTFILE"), path(env, "OUTFILE"),
                path(env, "ARRYFILE"), path(env, "VBRCFILE"));
    }

    private static Path path(Map<String, String> env, String ddName) {
        String value = env.get(ddName);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("missing DD " + ddName);
        }
        return Path.of(value);
    }
}
