package io.github.piscescup.pcommon.time;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Calendar day boundaries and conversions between wall time and the timeline.
 * A local date-time may denote zero or two instants at an offset transition.
 * Use {@link #toInstantStrict(LocalDateTime, ZoneId)} when guessing is undesirable.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class DateTimeUtils {
    private DateTimeUtils() {}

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
     * @param zone the zone whose rules apply
     * @return the resolved instant
     */
    public static Instant toInstant(LocalDateTime dateTime, ZoneId zone) {
        return dateTime.atZone(zone).toInstant();
    }

    /**
     * Resolves only local times with exactly one valid offset.
     *
     * @param dateTime the wall time
     * @param zone the zone whose rules apply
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
