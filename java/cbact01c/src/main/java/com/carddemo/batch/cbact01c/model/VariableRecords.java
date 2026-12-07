package com.carddemo.batch.cbact01c.model;

import static com.carddemo.batch.cbact01c.model.AccountRecord.AMOUNT_DIGITS;
import static com.carddemo.batch.cbact01c.model.AccountRecord.AMOUNT_SCALE;
import static com.carddemo.batch.cbact01c.model.AccountRecord.ID_DIGITS;

import com.carddemo.batch.cbact01c.codec.ZonedDecimal;

/** The two record types written to the variable-length VBRCFILE. */
public final class VariableRecords {

    private VariableRecords() {
    }

    /** {@code VBRC-REC1} (12 bytes). */
    public record StatusRecord(long id, char activeStatus) {
        public String text() {
            return Text.unsigned(id, ID_DIGITS) + activeStatus;
        }
    }

    /** {@code VBRC-REC2} (39 bytes). */
    public record BalanceRecord(long id, ZonedDecimal currentBalance, ZonedDecimal creditLimit, String reissueYear) {
        public String text() {
            return Text.unsigned(id, ID_DIGITS)
                    + currentBalance.toZoned(AMOUNT_DIGITS, AMOUNT_SCALE)
                    + creditLimit.toZoned(AMOUNT_DIGITS, AMOUNT_SCALE)
                    + Text.fixed(reissueYear, 4);
        }
    }
}
