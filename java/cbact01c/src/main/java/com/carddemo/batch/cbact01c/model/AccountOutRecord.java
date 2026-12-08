package com.carddemo.batch.cbact01c.model;

import static com.carddemo.batch.cbact01c.model.AccountRecord.AMOUNT_DIGITS;
import static com.carddemo.batch.cbact01c.model.AccountRecord.AMOUNT_SCALE;
import static com.carddemo.batch.cbact01c.model.AccountRecord.ID_DIGITS;

import com.carddemo.batch.cbact01c.codec.PackedDecimal;
import com.carddemo.batch.cbact01c.codec.ZonedDecimal;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

/**
 * {@code OUT-ACCT-REC} written to OUTFILE (fixed 107 bytes).
 *
 * @param currentCycleDebit written as the 7-byte COMP-3 field {@code OUT-ACCT-CURR-CYC-DEBIT}
 */
public record AccountOutRecord(
        long id,
        char activeStatus,
        ZonedDecimal currentBalance,
        ZonedDecimal creditLimit,
        ZonedDecimal cashCreditLimit,
        String openDate,
        String expirationDate,
        String reissueDate,
        ZonedDecimal currentCycleCredit,
        BigDecimal currentCycleDebit,
        String groupId) {

    public static final int LENGTH = 107;

    public byte[] toBytes() {
        var out = new ByteArrayOutputStream(LENGTH);
        out.writeBytes(text(Text.unsigned(id, ID_DIGITS)
                + activeStatus
                + currentBalance.toZoned(AMOUNT_DIGITS, AMOUNT_SCALE)
                + creditLimit.toZoned(AMOUNT_DIGITS, AMOUNT_SCALE)
                + cashCreditLimit.toZoned(AMOUNT_DIGITS, AMOUNT_SCALE)
                + Text.fixed(openDate, 10)
                + Text.fixed(expirationDate, 10)
                + Text.fixed(reissueDate, 10)
                + currentCycleCredit.toZoned(AMOUNT_DIGITS, AMOUNT_SCALE)));
        out.writeBytes(PackedDecimal.encode(currentCycleDebit, AMOUNT_DIGITS, AMOUNT_SCALE));
        out.writeBytes(text(Text.fixed(groupId, 10)));
        return out.toByteArray();
    }

    private static byte[] text(String s) {
        return s.getBytes(StandardCharsets.ISO_8859_1);
    }
}
