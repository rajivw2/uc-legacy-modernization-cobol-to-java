package com.carddemo.batch.cbact01c.codec;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Encoder for {@code PIC S9(n)V9(s) USAGE COMP-3} (packed decimal, sign nibble C/D). */
public final class PackedDecimal {

    private PackedDecimal() {
    }

    /** Number of bytes a packed field with {@code digits} total digits occupies. */
    public static int length(int digits) {
        return digits / 2 + 1;
    }

    public static byte[] encode(BigDecimal value, int digits, int scale) {
        String unscaled = value.abs().setScale(scale, RoundingMode.DOWN).unscaledValue().toString();
        int nibbles = length(digits) * 2 - 1;
        if (unscaled.length() > nibbles) {
            unscaled = unscaled.substring(unscaled.length() - nibbles);
        }
        String padded = "0".repeat(nibbles - unscaled.length()) + unscaled;
        int signNibble = value.signum() < 0 ? 0x0D : 0x0C;

        byte[] packed = new byte[length(digits)];
        for (int i = 0; i < packed.length; i++) {
            int high = padded.charAt(2 * i) - '0';
            int low = (2 * i + 1 < nibbles) ? padded.charAt(2 * i + 1) - '0' : signNibble;
            packed[i] = (byte) ((high << 4) | low);
        }
        return packed;
    }
}
