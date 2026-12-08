package com.carddemo.batch.cbact01c.codec;

import static com.carddemo.batch.cbact01c.codec.DateFormatConverter.DateLayout.YYYYMMDD;
import static com.carddemo.batch.cbact01c.codec.DateFormatConverter.DateLayout.YYYY_MM_DD;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.carddemo.batch.cbact01c.codec.DateFormatConverter.InvalidDateInputException;
import org.junit.jupiter.api.Test;

class DateFormatConverterTest {

    @Test
    void dashedToCompact() {
        assertEquals("20250520", DateFormatConverter.convert("2025-05-20", YYYY_MM_DD, YYYYMMDD));
    }

    @Test
    void compactToDashed() {
        assertEquals("2025-05-20", DateFormatConverter.convert("20250520", YYYYMMDD, YYYY_MM_DD));
    }

    @Test
    void movesBytesWithoutValidating() {
        assertEquals("        ", DateFormatConverter.convert("", YYYY_MM_DD, YYYYMMDD));
        assertEquals("202552  ", DateFormatConverter.convert("20250520", YYYY_MM_DD, YYYYMMDD));
    }

    @Test
    void rejectsSameLayoutAndDashedCompactInput() {
        assertThrows(InvalidDateInputException.class,
                () -> DateFormatConverter.convert("2025-05-20", YYYY_MM_DD, YYYY_MM_DD));
        assertThrows(InvalidDateInputException.class,
                () -> DateFormatConverter.convert("2025-05-20", YYYYMMDD, YYYY_MM_DD));
    }
}
