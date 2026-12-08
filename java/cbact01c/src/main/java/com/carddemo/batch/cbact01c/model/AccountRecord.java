package com.carddemo.batch.cbact01c.model;

import com.carddemo.batch.cbact01c.codec.ZonedDecimal;

/**
 * Account master record, copybook {@code CVACT01Y} (RECLN 300).
 *
 * @param image the raw 300-character record, as shown by {@code DISPLAY ACCOUNT-RECORD}
 */
public record AccountRecord(
        long id,
        char activeStatus,
        ZonedDecimal currentBalance,
        ZonedDecimal creditLimit,
        ZonedDecimal cashCreditLimit,
        String openDate,
        String expirationDate,
        String reissueDate,
        ZonedDecimal currentCycleCredit,
        ZonedDecimal currentCycleDebit,
        String addressZip,
        String groupId,
        String image) {

    public static final int LENGTH = 300;
    public static final int ID_DIGITS = 11;
    /** {@code PIC S9(10)V99}. */
    public static final int AMOUNT_DIGITS = 12;
    public static final int AMOUNT_SCALE = 2;

    /** Parses one record; short input is space-padded and long input truncated, like a line-sequential READ. */
    public static AccountRecord parse(String line) {
        String image = Text.fixed(line, LENGTH);
        var fields = new FieldReader(image);
        String idText = fields.next(ID_DIGITS);
        if (!idText.chars().allMatch(Character::isDigit)) {
            throw new IllegalArgumentException("ACCT-ID is not numeric: '" + idText + "'");
        }
        return new AccountRecord(
                Long.parseLong(idText),
                fields.next(1).charAt(0),
                fields.amount(),
                fields.amount(),
                fields.amount(),
                fields.next(10),
                fields.next(10),
                fields.next(10),
                fields.amount(),
                fields.amount(),
                fields.next(10),
                fields.next(10),
                image);
    }

    /**
     * The record as GnuCOBOL shows it with {@code DISPLAY ACCOUNT-RECORD} after the program has
     * used its amount fields: GnuCOBOL rewrites each signed field it reads into canonical
     * overpunch form, so a plain trailing digit such as {@code "000000000000"} becomes
     * {@code "00000000000{"}. All other bytes are unchanged.
     */
    public String imageWithNormalizedSigns() {
        var sb = new StringBuilder(image);
        replaceAmount(sb, 12, currentBalance);
        replaceAmount(sb, 24, creditLimit);
        replaceAmount(sb, 36, cashCreditLimit);
        replaceAmount(sb, 78, currentCycleCredit);
        replaceAmount(sb, 90, currentCycleDebit);
        return sb.toString();
    }

    private static void replaceAmount(StringBuilder sb, int offset, ZonedDecimal amount) {
        sb.replace(offset, offset + AMOUNT_DIGITS, amount.toZoned(AMOUNT_DIGITS, AMOUNT_SCALE));
    }

    private static final class FieldReader {
        private final String image;
        private int position;

        FieldReader(String image) {
            this.image = image;
        }

        String next(int length) {
            String field = image.substring(position, position + length);
            position += length;
            return field;
        }

        ZonedDecimal amount() {
            return ZonedDecimal.parse(next(AMOUNT_DIGITS), AMOUNT_SCALE);
        }
    }
}
