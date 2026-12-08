package com.carddemo.batch.cbact01c.codec;

/**
 * Port of the HLASM routine {@code COBDATFT} (copybook {@code CODATECN}).
 *
 * <p>The routine only rearranges bytes; it does not validate that the input is a real date.
 */
public final class DateFormatConverter {

    /** Layout of the date text. */
    public enum DateLayout {
        /** {@code CODATECN-TYPE '1'} / {@code CODATECN-OUTTYPE '2'}. */
        YYYYMMDD,
        /** {@code CODATECN-TYPE '2'} / {@code CODATECN-OUTTYPE '1'}. */
        YYYY_MM_DD
    }

    /** Raised where COBDATFT would set {@code CODATECN-ERROR-MSG} to {@code 'INVALID INPUT'}. */
    public static final class InvalidDateInputException extends IllegalArgumentException {
        InvalidDateInputException() {
            super("INVALID INPUT");
        }
    }

    private static final int INPUT_LENGTH = 20;

    private DateFormatConverter() {
    }

    /**
     * Converts between the two layouts. Returns 10 characters for {@code YYYY_MM_DD} output
     * and 8 for {@code YYYYMMDD} output.
     */
    public static String convert(String input, DateLayout from, DateLayout to) {
        String in = padRight(input, INPUT_LENGTH);
        if (from == to) {
            throw new InvalidDateInputException();
        }
        return switch (from) {
            case YYYYMMDD -> {
                if (in.charAt(4) == '-') {
                    throw new InvalidDateInputException();
                }
                yield in.substring(0, 4) + '-' + in.substring(4, 6) + '-' + in.substring(6, 8);
            }
            case YYYY_MM_DD -> in.substring(0, 4) + in.substring(5, 7) + in.substring(8, 10);
        };
    }

    static String padRight(String s, int length) {
        if (s.length() >= length) {
            return s.substring(0, length);
        }
        return s + " ".repeat(length - s.length());
    }
}
