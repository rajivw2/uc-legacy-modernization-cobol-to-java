package com.carddemo.batch.cbact01c;

import com.carddemo.batch.cbact01c.io.Sysout;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.nio.file.Path;

/**
 * Command-line entry point.
 *
 * <pre>
 * java -jar cbact01c.jar ACCTFILE OUTFILE ARRYFILE VBRCFILE
 * ACCTFILE=... OUTFILE=... ARRYFILE=... VBRCFILE=... java -jar cbact01c.jar
 * </pre>
 *
 * Exits with the program return code (0, or 999 on abend).
 */
public final class Cbact01cApplication {

    private Cbact01cApplication() {
    }

    public static void main(String[] args) {
        JobFiles files;
        try {
            files = args.length == 4
                    ? new JobFiles(Path.of(args[0]), Path.of(args[1]), Path.of(args[2]), Path.of(args[3]))
                    : JobFiles.fromEnvironment(System.getenv());
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.err.println("usage: cbact01c ACCTFILE OUTFILE ARRYFILE VBRCFILE (or set them as environment variables)");
            System.exit(2);
            return;
        }
        var sysout = new Sysout(new FileOutputStream(FileDescriptor.out));
        System.exit(new AccountExtractJob(files, sysout).run());
    }
}
