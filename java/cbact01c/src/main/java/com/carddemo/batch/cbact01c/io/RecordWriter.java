package com.carddemo.batch.cbact01c.io;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Sequential output file ({@code ORGANIZATION SEQUENTIAL}, opened {@code OUTPUT}).
 *
 * <p>Fixed-length records are written back to back. Variable-length records get the
 * 4-byte header GnuCOBOL uses by default: 2-byte big-endian data length, then 2 zero bytes.
 * (A z/OS RDW has the same shape but its length includes the 4 header bytes.)
 */
public final class RecordWriter implements AutoCloseable {

    private final OutputStream out;

    private RecordWriter(OutputStream out) {
        this.out = out;
    }

    public static RecordWriter open(Path path) throws FileStatusException {
        try {
            return new RecordWriter(new BufferedOutputStream(Files.newOutputStream(path)));
        } catch (IOException e) {
            throw FileStatusException.from(e);
        }
    }

    public void writeFixed(byte[] record) throws FileStatusException {
        try {
            out.write(record);
        } catch (IOException e) {
            throw FileStatusException.from(e);
        }
    }

    public void writeVariable(byte[] record) throws FileStatusException {
        if (record.length > 0xFFFF) {
            throw new IllegalArgumentException("record too long: " + record.length);
        }
        try {
            out.write(new byte[] {(byte) (record.length >>> 8), (byte) record.length, 0, 0});
            out.write(record);
        } catch (IOException e) {
            throw FileStatusException.from(e);
        }
    }

    @Override
    public void close() throws FileStatusException {
        try {
            out.close();
        } catch (IOException e) {
            throw FileStatusException.from(e);
        }
    }
}
