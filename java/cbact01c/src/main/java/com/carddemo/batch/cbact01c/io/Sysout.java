package com.carddemo.batch.cbact01c.io;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/** Equivalent of COBOL {@code DISPLAY} (to SYSOUT): one line per call, bytes passed through 1:1. */
public final class Sysout {

    private final OutputStream out;

    public Sysout(OutputStream out) {
        this.out = out;
    }

    public void display(String... items) {
        try {
            out.write((String.join("", items) + "\n").getBytes(StandardCharsets.ISO_8859_1));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public void flush() {
        try {
            out.flush();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
