package io.github.piscescup.pcommon.time;

import java.time.Duration;
import java.time.LocalTime;

import static java.util.Objects.requireNonNull;

/**
 * Wall-clock calculations for daily intervals that may cross midnight.
 * All days are treated as 24 hours. For elapsed time across a zone transition,
 * compare the corresponding instants instead.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class TimeUtils {
    private TimeUtils() {}

    /**
     * Tests a start-inclusive, end-exclusive window on a 24-hour clock.
     * For example, 01:00 belongs to the window from 22:00 to 06:00.
     *
     * @param time the time to test
     * @param start the inclusive start
     * @param end the exclusive end, on the next day if earlier than start
     * @return whether the time falls in the window, false for equal endpoints
     */
    public static boolean isBetween(LocalTime time, LocalTime start, LocalTime end) {
        requireNonNull(time, "time");
        return end.isBefore(start)
                ? !time.isBefore(start) || time.isBefore(end)
                : !time.isBefore(start) && time.isBefore(end);
    }

    /**
     * {@return the forward duration in [0, 24 hours), zero for equal times}
     *
     * @param start the start time
     * @param end the end time, on the next day if earlier than start
     */
    public static Duration until(LocalTime start, LocalTime end) {
        Duration duration = Duration.between(start, end);
        return duration.isNegative() ? duration.plusDays(1) : duration;
    }
}
