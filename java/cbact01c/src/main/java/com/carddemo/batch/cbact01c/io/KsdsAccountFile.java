package com.carddemo.batch.cbact01c.io;

import com.carddemo.batch.cbact01c.model.AccountRecord;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Stand-in for the ACCTDATA VSAM KSDS: reads a line-sequential account extract
 * (the format of {@code app/data/ASCII/acctdata.txt}) and returns the records in
 * ascending key order, which is how sequential access over a KSDS delivers them.
 */
public final class KsdsAccountFile {

    private KsdsAccountFile() {
    }

    public static List<AccountRecord> readInKeyOrder(Path path) throws FileStatusException {
        String content;
        try {
            content = Files.readString(path, StandardCharsets.ISO_8859_1);
        } catch (IOException e) {
            throw FileStatusException.from(e);
        }
        List<AccountRecord> records = new ArrayList<>();
        for (String line : splitLines(content)) {
            records.add(AccountRecord.parse(line));
        }
        records.sort(Comparator.comparingLong(AccountRecord::id));
        for (int i = 1; i < records.size(); i++) {
            if (records.get(i).id() == records.get(i - 1).id()) {
                throw new IllegalArgumentException("duplicate ACCT-ID " + records.get(i).id()
                        + " cannot be loaded into a KSDS");
            }
        }
        return records;
    }

    private static List<String> splitLines(String content) {
        if (content.isEmpty()) {
            return List.of();
        }
        List<String> lines = new ArrayList<>(List.of(content.split("\n", -1)));
        if (lines.get(lines.size() - 1).isEmpty()) {
            lines.remove(lines.size() - 1);
        }
        return lines;
    }
}
