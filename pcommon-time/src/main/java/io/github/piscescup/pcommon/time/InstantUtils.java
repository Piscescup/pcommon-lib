package io.github.piscescup.pcommon.time;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Instant comparisons in an explicit time zone and conversions for
 * timestamps stored as signed microseconds since the Unix epoch.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class InstantUtils {
    private InstantUtils() {}

    /**
     * {@return whether both instants fall on the same local date}
     *
     * @param first the first instant
     * @param second the second instant
     * @param zone the zone in which to compare dates
     */
    public static boolean isSameDay(Instant first, Instant second, ZoneId zone) {
        return LocalDate.ofInstant(first, zone).equals(LocalDate.ofInstant(second, zone));
    }

    /**
     * {@return the corresponding instant}
     *
     * @param micros signed microseconds since 1970-01-01T00:00:00Z
     */
    public static Instant ofEpochMicros(long micros) {
        return Instant.ofEpochSecond(micros / 1_000_000, micros % 1_000_000 * 1_000);
    }

    /**
     * Rounds down to the preceding microsecond, including before the epoch.
     *
     * @param instant the timestamp to convert
     * @return signed microseconds since 1970-01-01T00:00:00Z
     * @throws ArithmeticException if the result does not fit in a long
     */
    public static long toEpochMicros(Instant instant) {
        long seconds = instant.getEpochSecond();
        long micros = instant.getNano() / 1_000;
        // At Long.MIN_VALUE the whole seconds alone would underflow.
        if (seconds < 0) {
            seconds++;
            micros -= 1_000_000;
        }
        return Math.addExact(Math.multiplyExact(seconds, 1_000_000), micros);
    }
}
