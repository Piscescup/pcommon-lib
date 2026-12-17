package io.github.piscescup.pcommon.time.format;

import io.github.piscescup.pcommon.time.DurationUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DurationFormatterTest {
    @ParameterizedTest
    @CsvSource({
        "PT0S, 0s, 0秒, 00:00:00",
        "P1DT1H1M1S, 1d 1h 1m 1s, 1天1小时1分钟1秒, 25:01:01",
        "PT100H, 4d 4h, 4天4小时, 100:00:00",
        "PT90M, 1h 30m, 1小时30分钟, 01:30:00",
        "PT0.5S, 500ms, 500毫秒, 00:00:00.5",
        "-PT1H30M, -1h 30m, -1小时30分钟, -01:30:00",
        "-PT0.000000001S, -1ns, -1纳秒, -00:00:00.000000001",
        "-PT1.002003004S, -1s 2ms 3us 4ns, -1秒2毫秒3微秒4纳秒, -00:00:01.002003004"
    })
    void formatsWithoutLosingPrecision(String source, String compact, String chinese, String clock) {
        Duration duration = Duration.parse(source);
        assertEquals(compact, DurationFormatter.compact().format(duration));
        assertEquals(chinese, DurationFormatter.chinese().format(duration));
        assertEquals(clock, DurationFormatter.clock().format(duration));
        assertEquals(duration, DurationUtils.parse(compact));
    }

    @Test
    void compactRoundTripsEvenAtTheLimits() {
        for (long seconds : new long[]{Long.MIN_VALUE, -1, 0, 1, Long.MAX_VALUE}) {
            for (int nanos : new int[]{0, 1, 999_999_999}) {
                Duration duration = Duration.ofSeconds(seconds, nanos);
                assertEquals(duration, DurationUtils.parse(DurationFormatter.compact().format(duration)));
            }
        }
    }

    @Test
    void rejectsNull() {
        assertThrows(NullPointerException.class, () -> DurationFormatter.clock().format(null));
    }
}
