package io.github.piscescup.pcommon.time;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Utility methods for comparing {@link Instant} values in an explicit time zone and
 * converting between instants and signed microseconds since the Unix epoch
 * ({@code 1970-01-01T00:00:00Z}).
 *
 * <p>This class is stateless, cannot be instantiated, and all methods are thread-safe.
 * {@link #isSameDay(Instant, Instant, ZoneId)} and {@link #toEpochMicros(Instant)}
 * expect non-null arguments and throw {@link NullPointerException} if any argument is
 * {@code null}.
 *
 * <pre>{@code
 * ZoneId utc = ZoneId.of("UTC");
 * Instant a = Instant.parse("2026-01-15T00:00:00Z");
 * Instant b = Instant.parse("2026-01-15T23:59:59Z");
 * boolean same = InstantUtils.isSameDay(a, b, utc); // true
 *
 * Instant beforeEpoch = InstantUtils.ofEpochMicros(-1L); // 1969-12-31T23:59:59.999999Z
 * long micros = InstantUtils.toEpochMicros(beforeEpoch);  // -1L
 * }</pre>
 *
 * @apiNote {@link #toEpochMicros(Instant)} rounds down (toward negative infinity) to
 * the preceding microsecond, including for instants before the Unix epoch, and throws
 * {@link ArithmeticException} if the result overflows {@code long}. Thus
 * {@code toEpochMicros(ofEpochMicros(x)) == x} holds for every {@code long} value
 * {@code x}, while {@code ofEpochMicros(toEpochMicros(instant))} truncates
 * sub-microsecond nanoseconds toward negative infinity for in-range instants.
 * @implNote {@link #ofEpochMicros(long)} splits {@code micros} using integer division
 * and remainder before delegating to {@link Instant#ofEpochSecond(long, long)}, which
 * normalizes negative nano adjustments and avoids overflow even at
 * {@link Long#MIN_VALUE}.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class InstantUtils {
    private InstantUtils() {
    }

    /**
     * {@return whether both instants fall on the same local date}
     *
     * @param first  the first instant
     * @param second the second instant
     * @param zone   the zone in which to compare dates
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
