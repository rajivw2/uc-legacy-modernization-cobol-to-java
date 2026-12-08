package com.carddemo.batch.cbact01c.codec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

class ZonedDecimalTest {

    @ParameterizedTest
    @CsvSource({
        "00000001940{, 194.00",
        "00000012345E, 1234.55",
        "00000005025N, -502.55",
        "99999999999I, 9999999999.99",
        "99999999999R, -9999999999.99",
        "000000000001, 0.01",
    })
    void parsesOverpunchedFields(String field, String expected) {
        assertEquals(new BigDecimal(expected), ZonedDecimal.parse(field, 2).value());
    }

    @Test
    void keepsNegativeZero() {
        ZonedDecimal negativeZero = ZonedDecimal.parse("00000000000}", 2);
        assertTrue(negativeZero.isZero());
        assertTrue(negativeZero.negative());
        assertEquals("00000000000}", negativeZero.toZoned(12, 2));
        assertEquals("000000000000-", negativeZero.toDisplay(12, 2));
    }

    @ParameterizedTest
    @CsvSource({
        "194.00, 00000001940{, 000000019400+",
        "-502.55, 00000005025N, 000000050255-",
        "0.01, 00000000000A, 000000000001+",
        "-1025.00, 00000010250}, 000000102500-",
    })
    void encodesZonedAndDisplay(String value, String zoned, String display) {
        ZonedDecimal decimal = ZonedDecimal.of(value);
        assertEquals(zoned, decimal.toZoned(12, 2));
        assertEquals(display, decimal.toDisplay(12, 2));
    }

    @Test
    void plainTrailingDigitIsPositive() {
        assertFalse(ZonedDecimal.parse("000000000000", 2).negative());
    }

    @Test
    void rejectsNonNumericData() {
        assertThrows(IllegalArgumentException.class, () -> ZonedDecimal.parse("0000000000 {", 2));
        assertThrows(IllegalArgumentException.class, () -> ZonedDecimal.parse("00000000000X", 2));
    }
}
