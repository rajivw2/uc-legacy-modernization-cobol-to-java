package com.carddemo.batch.cbact01c;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.carddemo.batch.cbact01c.codec.PackedDecimal;
import com.carddemo.batch.cbact01c.io.Sysout;
import com.carddemo.batch.cbact01c.model.AccountRecord;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AccountExtractJobTest {

    private static final String ZERO = "00000000000{";

    @TempDir
    Path dir;

    @ParameterizedTest
    @CsvSource({"35, 0035", "00, 0000", "9A, 9065", "4x, 4120"})
    void formatsIoStatusLike9910(String status, String expected) {
        assertEquals(expected, AccountExtractJob.formatIoStatus(status));
    }

    @Test
    void cycleDebitDefaultsOnlyWhenZeroAndOtherwiseCarriesOver() {
        var job = new AccountExtractJob(files(), new Sysout(new ByteArrayOutputStream()));
        byte[] lowValues = new byte[7];
        byte[] defaulted = PackedDecimal.encode(new BigDecimal("2525.00"), 12, 2);

        assertArrayEquals(lowValues, job.toOutRecord(account(1, "00000000100{")).currentCycleDebitComp3());
        assertArrayEquals(defaulted, job.toOutRecord(account(2, ZERO)).currentCycleDebitComp3());
        assertArrayEquals(defaulted, job.toOutRecord(account(3, "00000000100{")).currentCycleDebitComp3());
    }

    @Test
    void rejectsDuplicateKeys() throws IOException {
        String line = account(1, ZERO).image();
        Files.writeString(dir.resolve("acct.txt"), line + "\n" + line + "\n");
        var job = new AccountExtractJob(files(), new Sysout(new ByteArrayOutputStream()));
        assertThrows(IllegalArgumentException.class, job::run);
    }

    private JobFiles files() {
        return new JobFiles(dir.resolve("acct.txt"), dir.resolve("out"), dir.resolve("arry"), dir.resolve("vbrc"));
    }

    private static AccountRecord account(long id, String cycleDebit) {
        return AccountRecord.parse(String.format("%011d", id) + "Y" + ZERO.repeat(3)
                + "2014-11-202025-05-202025-05-20" + ZERO + cycleDebit + " ".repeat(10) + "A000000000");
    }
}
