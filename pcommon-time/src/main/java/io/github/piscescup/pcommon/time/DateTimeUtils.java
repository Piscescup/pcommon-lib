package io.github.piscescup.pcommon.time;

import java.time.*;

/**
 * Utility methods for calendar day boundaries and conversions between wall-clock
 * date-times and timeline instants.
 *
 * <p>Because of daylight saving time and historical offset transitions, a
 * {@link LocalDateTime} may map to zero instants (a gap), one instant, or two instants
 * (an overlap) in a given {@link ZoneId}. Use
 * {@link #toInstantStrict(LocalDateTime, ZoneId)} when ambiguous or nonexistent local
 * times must be rejected with a {@link DateTimeException} rather than resolved
 * implicitly.
 *
 * <p>This class is stateless, cannot be instantiated, and all methods are thread-safe.
 * All methods expect non-null arguments.
 *
 * <pre>{@code
 * LocalDate date = LocalDate.of(2026, 3, 29);
 * LocalDateTime dayStart = DateTimeUtils.startOfDay(date);         // 2026-03-29T00:00
 * LocalDateTime dayEnd = DateTimeUtils.endOfDay(date);             // 2026-03-29T23:59:59.999999999
 *
 * ZoneId zone = ZoneId.of("Europe/London");
 * ZonedDateTime zonedStart = DateTimeUtils.startOfDay(date, zone);
 * Instant unique = DateTimeUtils.toInstantStrict(
 *     LocalDateTime.of(2026, 6, 1, 12, 0), zone
 * );
 * }</pre>
 *
 * @apiNote {@link #startOfDay(LocalDate)} and {@link #endOfDay(LocalDate)} operate
 * without a time zone. For zoned days, {@link #startOfDay(LocalDate, ZoneId)}
 * delegates to {@link LocalDate#atStartOfDay(ZoneId)}, which advances to the earliest
 * valid local time at or after midnight if midnight falls in a gap (and may move into
 * the following calendar date when an entire day is skipped).
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class DateTimeUtils {
    private DateTimeUtils() {
    }

    /**
     * {@return midnight on the given date, without a time zone}
     *
     * @param date the calendar date
     */
    public static LocalDateTime startOfDay(LocalDate date) {
        return date.atStartOfDay();
    }

    /**
     * {@return the last nanosecond of the date, without a time zone}
     *
     * @param date the calendar date
     */
    public static LocalDateTime endOfDay(LocalDate date) {
        return date.atTime(LocalTime.MAX);
    }

    /**
     * Finds the earliest valid time at or after local midnight. A zone change
     * can move this into the following day when the entire date is skipped.
     *
     * @param date the calendar date
     * @param zone the zone whose rules apply
     * @return the resolved start of the day
     */
    public static ZonedDateTime startOfDay(LocalDate date, ZoneId zone) {
        return date.atStartOfDay(zone);
    }

    /**
     * Resolves a local time using {@link LocalDateTime#atZone(ZoneId)}.
     * Times in a gap move forward by the gap. In an overlap the earlier
     * of the two instants is selected.
     *
     * @param dateTime the wall time
     * @param zone     the zone whose rules apply
     * @return the resolved instant
     */
    public static Instant toInstant(LocalDateTime dateTime, ZoneId zone) {
        return dateTime.atZone(zone).toInstant();
    }

    /**
     * Resolves only local times with exactly one valid offset.
     *
     * @param dateTime the wall time
     * @param zone     the zone whose rules apply
     * @return the unique instant
     * @throws DateTimeException if the local time falls in a gap or overlap
     */
    public static Instant toInstantStrict(LocalDateTime dateTime, ZoneId zone) {
        var offsets = zone.getRules().getValidOffsets(dateTime);
        if (offsets.size() != 1) {
            throw new DateTimeException("Expected one valid offset for " + dateTime + " in " + zone);
        }
        return dateTime.toInstant(offsets.getFirst());
    }
}
