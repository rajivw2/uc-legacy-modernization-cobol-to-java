package com.carddemo.batch.cbact01c.io;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.NoSuchFileException;

/** An I/O failure carrying the COBOL two-character FILE STATUS it corresponds to. */
public final class FileStatusException extends IOException {

    private final String fileStatus;

    public FileStatusException(String fileStatus, String message, Throwable cause) {
        super(message, cause);
        this.fileStatus = fileStatus;
    }

    public String fileStatus() {
        return fileStatus;
    }

    /** Maps a Java I/O failure to the closest FILE STATUS: 35 not found, 37 permission, 30 other. */
    public static FileStatusException from(IOException e) {
        if (e instanceof FileStatusException fse) {
            return fse;
        }
        String status;
        if (e instanceof NoSuchFileException) {
            status = "35";
        } else if (e instanceof AccessDeniedException) {
            status = "37";
        } else {
            status = "30";
        }
        return new FileStatusException(status, e.getMessage(), e);
    }
}
