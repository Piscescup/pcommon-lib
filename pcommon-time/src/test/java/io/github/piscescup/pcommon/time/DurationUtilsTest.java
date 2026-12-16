package io.github.piscescup.pcommon.time;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.time.format.DateTimeParseException;

import static org.junit.jupiter.api.Assertions.*;

class DurationUtilsTest {
    @ParameterizedTest
    @CsvSource({
        "1h30m, PT90M",
        "1d 1h 1m 1s, P1DT1H1M1S",
        "2d12h, PT60H",
        "500ms, PT0.5S",
        "1.5h, PT90M",
        "0.1m, PT6S",
        "0.0000000001h, PT0.00000036S",
        "0.001ms 1us 2ns, PT0.000002002S",
        "-1h 30m, -PT90M",
        "-0.1us, -PT0.0000001S",
        "-0s, PT0S",
        "+2.25h, PT135M",
        "PT1.001S, PT1.001S",
        "-P1DT2H, -PT26H"
    })
    void parsesExactDurations(String input, String expected) {
        assertEquals(Duration.parse(expected), DurationUtils.parse(input));
    }

    @Test
    void acceptsCharSequencesAndWhitespace() {
        assertEquals(Duration.ofMinutes(90), DurationUtils.parse(new StringBuilder(" 1h\t 30m ")));
        assertEquals(Duration.ofMinutes(1), DurationUtils.parse("  PT1M  "));
        assertThrows(NullPointerException.class, () -> DurationUtils.parse(null));
    }

    @Test
    void supportsBothEndsOfTheDurationRange() {
        assertEquals(Duration.ofSeconds(Long.MIN_VALUE), DurationUtils.parse("-9223372036854775808s"));
        assertEquals(Duration.ofSeconds(Long.MAX_VALUE, 999_999_999),
            DurationUtils.parse("9223372036854775807.999999999s"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "", " ", "+", "-", "1", "1 h", "1.5", ".5s", "1.s", "1e2s", "1y", "1M", "1h-2m",
        "1h+2m", "1h 2h", "1s1m", "1ms5s", "2m,", "2h30", "P", "PTbad", "0.5ns",
        "0.0000000001s", "9223372036854775808s", "-9223372036854775808s1ns"
    })
    void rejectsMalformedOrUnrepresentableInputs(String input) {
        assertThrows(DateTimeParseException.class, () -> DurationUtils.parse(input));
    }

    @Test
    void distinguishesCarryIntoTheLastSecondFromOneNanosecondOfOverflow() {
        String prefix = "9223372036854775806s1999ms999us";
        assertEquals(Duration.ofSeconds(Long.MAX_VALUE, 999_999_999),
                DurationUtils.parse(prefix + "999ns"));
        assertEquals(Duration.ofSeconds(Long.MIN_VALUE), DurationUtils.parse("-" + prefix + "1000ns"));
        for (String value : new String[] {prefix + "1000ns", "-" + prefix + "1001ns"}) {
            var failure = assertThrows(DateTimeParseException.class, () -> DurationUtils.parse(value));
            assertInstanceOf(ArithmeticException.class, failure.getCause());
        }
    }

    @Test
    void keepsPrecisionAndErrorPositionsAfterThousandsOfDigits() {
        String seconds = "0".repeat(4096) + "1.000000001" + "0".repeat(4096) + "s";
        assertEquals(Duration.ofSeconds(1, 1), DurationUtils.parse(seconds));
        var invalid = assertThrows(DateTimeParseException.class, () -> DurationUtils.parse(seconds + "12ux"));
        assertEquals(seconds.length() + 2, invalid.getErrorIndex());
        var overflow = assertThrows(DateTimeParseException.class,
                () -> DurationUtils.parse("9".repeat(4096) + "d"));
        assertInstanceOf(ArithmeticException.class, overflow.getCause());
    }

    @Test
    void reportsTheFirstUnrecognizedComponent() {
        var error = assertThrows(DateTimeParseException.class, () -> DurationUtils.parse("1h 30m bad"));
        assertEquals(7, error.getErrorIndex());
        var unit = assertThrows(DateTimeParseException.class, () -> DurationUtils.parse("2m20sec"));
        assertEquals(4, unit.getErrorIndex());
    }
}
