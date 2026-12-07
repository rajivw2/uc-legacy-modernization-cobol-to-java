package com.carddemo.batch.cbact01c.codec;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PackedDecimalTest {

    @Test
    void s9_10v99IsSevenBytes() {
        assertEquals(7, PackedDecimal.length(12));
    }

    @Test
    void encodesPositiveNegativeAndZero() {
        assertArrayEquals(bytes(0x00, 0x00, 0x00, 0x02, 0x52, 0x50, 0x0C),
                PackedDecimal.encode(new BigDecimal("2525.00"), 12, 2));
        assertArrayEquals(bytes(0x00, 0x00, 0x00, 0x02, 0x50, 0x00, 0x0D),
                PackedDecimal.encode(new BigDecimal("-2500.00"), 12, 2));
        assertArrayEquals(bytes(0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x0C),
                PackedDecimal.encode(BigDecimal.ZERO, 12, 2));
    }

    private static byte[] bytes(int... values) {
        byte[] result = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            result[i] = (byte) values[i];
        }
        return result;
    }
}
