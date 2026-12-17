package io.github.piscescup.pcommon.time.format;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

import static io.github.piscescup.pcommon.time.format.DateTimeFormats.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DateTimeFormatsTest {
    @Test
    void parsesAndFormatsLeapDayAndYearZero() {
        LocalDate date = LocalDate.of(2024, 2, 29);
        LocalTime time = LocalTime.of(9, 7, 5);
        LocalDateTime value = date.atTime(time);
        assertEquals("2024-02-29", DATE.format(date));
        assertEquals("09:07:05", TIME.format(time));
        assertEquals("20240229", BASIC_DATE.format(date));
        assertEquals("2024-02-29 09:07:05", DATE_TIME.format(value));
        assertEquals("20240229090705", BASIC_DATE_TIME.format(value));
        assertEquals(value, LocalDateTime.parse("20240229090705", BASIC_DATE_TIME));
        assertEquals(value, LocalDateTime.parse("2024-02-29 09:07:05", DATE_TIME));
        assertEquals(LocalDate.of(0, 1, 1), LocalDate.parse("0000-01-01", DATE));
    }

    @Test
    void writesAndRequiresExactlyThreeFractionalDigits() {
        var value = LocalDateTime.of(2025, 1, 1, 0, 0, 0, 12_345_678);
        String text = DATE_TIME_MILLIS.format(value);
        assertEquals("2025-01-01 00:00:00.012", text);
        assertEquals(value.withNano(12_000_000), LocalDateTime.parse(text, DATE_TIME_MILLIS));
        assertThrows(DateTimeParseException.class,
            () -> LocalDateTime.parse("2025-01-01 00:00:00.01", DATE_TIME_MILLIS));
    }

    @Test
    void rejectsInvalidDatesAndTimesInsteadOfRollingOver() {
        assertThrows(DateTimeParseException.class, () -> LocalDate.parse("2025-02-29", DATE));
        assertThrows(DateTimeParseException.class, () -> LocalDate.parse("20250431", BASIC_DATE));
        assertThrows(DateTimeParseException.class, () -> LocalTime.parse("24:00:00", TIME));
        assertThrows(DateTimeParseException.class,
            () -> LocalDateTime.parse("2025-02-29 09:00:00", DATE_TIME));
        assertThrows(DateTimeParseException.class,
            () -> LocalDateTime.parse("20250101240000", BASIC_DATE_TIME));
    }
}
