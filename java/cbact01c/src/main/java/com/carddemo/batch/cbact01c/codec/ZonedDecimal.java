package com.carddemo.batch.cbact01c.codec;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Objects;

/**
 * A signed zoned-decimal value ({@code PIC S9(n)V9(s) USAGE DISPLAY}).
 *
 * <p>The sign is kept apart from the magnitude because COBOL preserves a negative zero
 * through a {@code MOVE}, which {@link BigDecimal} cannot represent.
 *
 * <p>Text encoding uses the trailing overpunch convention of the CardDemo ASCII data files
 * (EBCDIC zone semantics): {@code '{'}/{@code 'A'-'I'} for +0..+9, {@code '}'}/{@code 'J'-'R'}
 * for -0..-9. A plain trailing digit is read as positive.
 */
public record ZonedDecimal(BigDecimal magnitude, boolean negative) {

    private static final String POSITIVE_OVERPUNCH = "{ABCDEFGHI";
    private static final String NEGATIVE_OVERPUNCH = "}JKLMNOPQR";

    public ZonedDecimal {
        Objects.requireNonNull(magnitude, "magnitude");
        if (magnitude.signum() < 0) {
            throw new IllegalArgumentException("magnitude must not be negative: " + magnitude);
        }
    }

    public static ZonedDecimal of(BigDecimal value) {
        return new ZonedDecimal(value.abs(), value.signum() < 0);
    }

    public static ZonedDecimal of(String value) {
        return of(new BigDecimal(value));
    }

    /** Decodes a zoned field such as {@code "00000001940{"} with {@code scale} implied decimals. */
    public static ZonedDecimal parse(String field, int scale) {
        if (field.isEmpty()) {
            throw new IllegalArgumentException("empty zoned decimal field");
        }
        int last = field.length() - 1;
        char signChar = field.charAt(last);
        int lastDigit;
        boolean negative;
        if (signChar >= '0' && signChar <= '9') {
            lastDigit = signChar - '0';
            negative = false;
        } else if (POSITIVE_OVERPUNCH.indexOf(signChar) >= 0) {
            lastDigit = POSITIVE_OVERPUNCH.indexOf(signChar);
            negative = false;
        } else if (NEGATIVE_OVERPUNCH.indexOf(signChar) >= 0) {
            lastDigit = NEGATIVE_OVERPUNCH.indexOf(signChar);
            negative = true;
        } else {
            throw new IllegalArgumentException("invalid zoned decimal sign in '" + field + "'");
        }
        String leading = field.substring(0, last);
        if (!leading.chars().allMatch(c -> c >= '0' && c <= '9')) {
            throw new IllegalArgumentException("invalid zoned decimal digits in '" + field + "'");
        }
        BigInteger unscaled = new BigInteger(leading + lastDigit);
        return new ZonedDecimal(new BigDecimal(unscaled, scale), negative);
    }

    public BigDecimal value() {
        return negative ? magnitude.negate() : magnitude;
    }

    public boolean isZero() {
        return magnitude.signum() == 0;
    }

    /** Encodes as a {@code digits}-long overpunched field, truncating high-order digits like a COBOL MOVE. */
    public String toZoned(int digits, int scale) {
        String unscaled = unscaledDigits(digits, scale);
        int lastDigit = unscaled.charAt(digits - 1) - '0';
        char sign = (negative ? NEGATIVE_OVERPUNCH : POSITIVE_OVERPUNCH).charAt(lastDigit);
        return unscaled.substring(0, digits - 1) + sign;
    }

    /** Renders the value the way GnuCOBOL {@code DISPLAY}s a signed display item: digits then sign. */
    public String toDisplay(int digits, int scale) {
        return unscaledDigits(digits, scale) + (negative ? '-' : '+');
    }

    private String unscaledDigits(int digits, int scale) {
        String unscaled = magnitude.setScale(scale, java.math.RoundingMode.DOWN).unscaledValue().toString();
        if (unscaled.length() > digits) {
            return unscaled.substring(unscaled.length() - digits);
        }
        return "0".repeat(digits - unscaled.length()) + unscaled;
    }
}
