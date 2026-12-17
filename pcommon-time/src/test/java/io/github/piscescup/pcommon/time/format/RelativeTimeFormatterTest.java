package io.github.piscescup.pcommon.time.format;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RelativeTimeFormatterTest {
    private static final Instant NOW = Instant.parse("2025-01-01T00:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @ParameterizedTest
    @CsvSource({
        "0, just now, 刚刚",
        "-999, just now, 刚刚",
        "999, just now, 刚刚",
        "-1000, 1 second ago, 1秒前",
        "1000, in 1 second, 1秒后",
        "-59999, 59 seconds ago, 59秒前",
        "60000, in 1 minute, 1分钟后",
        "-120000, 2 minutes ago, 2分钟前",
        "3599999, in 59 minutes, 59分钟后",
        "-3600000, 1 hour ago, 1小时前",
        "86399999, in 23 hours, 23小时后",
        "-86400000, 1 day ago, 1天前",
        "172800001, in 2 days, 2天后"
    })
    void usesTheLargestWholeUnit(long offsetMillis, String english, String chinese) {
        Instant target = NOW.plusMillis(offsetMillis);
        assertEquals(english, RelativeTimeFormatter.english(CLOCK).format(target));
        assertEquals(chinese, RelativeTimeFormatter.chinese(CLOCK).format(target));
    }

    @Test
    void acceptsSystemClockFactoriesAndRejectsNullArguments() {
        assertThrows(NullPointerException.class, () -> RelativeTimeFormatter.english().format(null));
        assertThrows(NullPointerException.class, () -> RelativeTimeFormatter.chinese().format(null));
        assertThrows(NullPointerException.class, () -> RelativeTimeFormatter.english(null));
        assertThrows(NullPointerException.class, () -> RelativeTimeFormatter.chinese(null));
    }
}
