package io.github.piscescup.pcommon.time.cron;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.BitSet;
import java.util.Optional;
import java.util.stream.Stream;

import static java.util.Objects.requireNonNull;

/**
 * An immutable cron schedule for whole seconds in an explicit time zone.
 * Five fields specify minute, hour, day of month, month and weekday.
 * A sixth field at the beginning adds seconds. The default second is zero.
 *
 * <p>Fields support wildcards, comma-separated values, ascending inclusive
 * ranges and positive steps. A step on a single value continues to the
 * end of its field. A stepped wildcard can appear in a list, while a bare
 * wildcard must stand alone. Three-letter English month and weekday names
 * ignore case. Sunday is 0 or 7. Weekday steps are at most seven and end
 * at Saturday unless an explicit range includes the following Sunday.
 * For example, {@code MON/2} selects Monday, Wednesday and Friday, while
 * {@code MON-SUN/2} also selects Sunday.
 *
 * <p>A literal asterisk leaves a day field unrestricted. When both day
 * fields are restricted, matching either one suffices. The month always
 * has to match. A date that never occurs, such as February 31 with unrestricted
 * weekdays, is rejected when parsing.
 *
 * <pre>{@code
 * var schedule = CronExpression.parse("0,30 9-17 * JAN-MAR MON-FRI");
 * var start = ZonedDateTime.parse("2026-01-05T08:59:00+01:00[Europe/Paris]");
 * ZonedDateTime next = schedule.next(start); // 09:00 local time
 * var firstThree = schedule.stream(start).limit(3).toList();
 * }</pre>
 *
 * <p>Search is strictly after the supplied instant. Nonexistent local times
 * in a gap are skipped. Both occurrences in an overlap are returned in
 * instant order. The caller's zone is retained. This class is thread-safe.
 *
 * @implNote Local calendar candidates are computed within a constant-offset
 * segment. Crossing a zone transition restarts the search at its exact instant
 * using the new offset. The search is bounded by a Gregorian 400-year cycle.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class CronExpression {
    private static final long DAYS_PER_CYCLE = 146_097;

    private final String expression;
    private final BitSet months;
    private final BitSet monthDays;
    private final BitSet weekDays;
    private final boolean eitherDay;
    private final BitSet times;

    private CronExpression(String[] fields) {
        expression = String.join(" ", fields);
        int i = fields.length - 5;
        var seconds = CronField.SECOND.parse(i == 0 ? "0" : fields[0]);
        var minutes = CronField.MINUTE.parse(fields[i]);
        var hours = CronField.HOUR.parse(fields[i + 1]);
        monthDays = CronField.MONTH_DAY.parse(fields[i + 2]);
        months = CronField.MONTH.parse(fields[i + 3]);
        weekDays = CronField.WEEK_DAY.parse(fields[i + 4]);
        eitherDay = !fields[i + 2].equals("*") && !fields[i + 4].equals("*");
        if (!eitherDay && months.stream().noneMatch(m -> monthDays.nextSetBit(1) <= Month.of(m).maxLength())) {
            throw new IllegalArgumentException("No valid day in the selected months");
        }
        times = new BitSet();
        for (int hour = hours.nextSetBit(0); hour >= 0; hour = hours.nextSetBit(hour + 1)) {
            for (int minute = minutes.nextSetBit(0); minute >= 0; minute = minutes.nextSetBit(minute + 1)) {
                int start = hour * 3600 + minute * 60;
                for (int s = seconds.nextSetBit(0); s >= 0; s = seconds.nextSetBit(s + 1)) times.set(start + s);
            }
        }
    }

    /**
     * Parses a five- or six-field expression. Hours range from 0 to 23,
     * minutes and seconds from 0 to 59, days of month from 1 to 31,
     * months from 1 to 12 and weekdays from 0 to 7.
     *
     * @param expression the whitespace-separated schedule
     * @return a compiled schedule independent of any default zone
     * @throws IllegalArgumentException for invalid syntax, out-of-range values or impossible dates
     * @throws NullPointerException if the expression is null
     */
    public static CronExpression parse(String expression) {
        String[] fields = expression.strip().split("\\s+");
        if (fields.length != 5 && fields.length != 6) {
            throw new IllegalArgumentException("Expected five or six cron fields");
        }
        return new CronExpression(fields);
    }

    /**
     * Tests the local calendar fields and time at the supplied instant.
     * Fractional seconds never match.
     *
     * @param time the time in the zone to inspect
     * @return whether this is a scheduled occurrence
     */
    public boolean matches(ZonedDateTime time) {
        return time.getNano() == 0 && times.get(time.toLocalTime().toSecondOfDay())
            && months.get(time.getMonthValue()) && dayMatches(time.toLocalDate());
    }

    /**
     * Tests an absolute instant using the supplied zone's calendar.
     *
     * @param instant the instant to inspect
     * @param zone    the calendar zone
     * @return whether the instant is scheduled
     */
    public boolean matches(Instant instant, ZoneId zone) {
        return matches(instant.atZone(zone));
    }

    private boolean dayMatches(LocalDate date) {
        boolean byMonth = monthDays.get(date.getDayOfMonth());
        boolean byWeek = weekDays.get(date.getDayOfWeek().getValue() % 7);
        return eitherDay ? byMonth || byWeek : byMonth && byWeek;
    }

    /**
     * Finds the next occurrence in instant order. A backward clock change
     * can make the next wall-clock label earlier than the starting label.
     *
     * @param after the exclusive lower bound and its zone
     * @return the first later occurrence in the same zone
     * @throws DateTimeException if no occurrence is representable within the search horizon
     */
    public ZonedDateTime next(ZonedDateTime after) {
        return nextBefore(after, Instant.MAX).orElseThrow(() ->
            new DateTimeException("No representable cron occurrence within 400 years"));
    }

    /**
     * Looks for an occurrence strictly between two instants. The starting
     * zone determines the calendar. A window ending at or before the start
     * is empty. This is useful when a schedule must fit a maintenance window.
     *
     * @param after  the exclusive lower bound and calendar zone
     * @param before the exclusive upper bound
     * @return the first occurrence in the window, or empty when none is
     *         representable within the window and search horizon
     */
    public Optional<ZonedDateTime> nextBefore(ZonedDateTime after, Instant before) {
        requireNonNull(before, "before");
        ZoneId zone = after.getZone();
        var rules = zone.getRules();
        Instant cursor = after.toInstant().truncatedTo(ChronoUnit.SECONDS).plusSeconds(1);
        Instant horizon = after.getYear() > Year.MAX_VALUE - 400
            ? Instant.MAX : cursor.plus(DAYS_PER_CYCLE, ChronoUnit.DAYS);
        Instant end = before.isBefore(horizon) ? before : horizon;
        while (cursor.isBefore(end)) {
            var offset = rules.getOffset(cursor);
            Instant maximum = LocalDateTime.MAX.toInstant(offset);
            if (cursor.isAfter(maximum)) break;
            var transition = rules.nextTransition(cursor);
            Instant stop = transition != null && transition.getInstant().isBefore(end)
                ? transition.getInstant() : end;
            LocalDate last = stop.isAfter(maximum) ? LocalDate.MAX : LocalDate.ofInstant(stop.minusNanos(1), offset);
            var local = nextLocal(LocalDateTime.ofInstant(cursor, offset), last);
            if (local != null && local.toInstant(offset).isBefore(stop)) {
                return Optional.of(ZonedDateTime.ofStrict(local, offset, zone));
            }
            cursor = stop;
        }
        return Optional.empty();
    }

    // Restrict each search to one offset segment. Crossing an overlap then
    // starts at the earlier wall-clock label with the new offset.
    private LocalDateTime nextLocal(LocalDateTime start, LocalDate last) {
        long day = start.toLocalDate().toEpochDay();
        int firstSecond = start.toLocalTime().toSecondOfDay();
        while (day <= last.toEpochDay()) {
            LocalDate date = LocalDate.ofEpochDay(day);
            if (!months.get(date.getMonthValue())) {
                day += date.lengthOfMonth() - date.getDayOfMonth() + 1;
            } else {
                if (dayMatches(date)) {
                    int next = times.nextSetBit(firstSecond);
                    if (next >= 0) return date.atTime(LocalTime.ofSecondOfDay(next));
                }
                day++;
            }
            firstSecond = 0;
        }
        return null;
    }

    /**
     * Finds the first scheduled instant strictly after a lower bound.
     *
     * @param after the exclusive lower bound
     * @param zone  the calendar zone
     * @return the next matching instant
     * @throws DateTimeException if no occurrence is representable within the search horizon
     */
    public Instant next(Instant after, ZoneId zone) {
        return next(after.atZone(zone)).toInstant();
    }

    /**
     * Enumerates scheduled occurrences lazily in strictly increasing instant
     * order. Use {@link Stream#limit(long)} to bound a traversal.
     *
     * @param after the exclusive starting point
     * @return a sequential stream in the starting zone
     */
    public Stream<ZonedDateTime> stream(ZonedDateTime after) {
        return Stream.iterate(requireNonNull(after, "after"), this::next).skip(1);
    }

    /**
     * Returns the parsed expression with normalized field separators.
     *
     * @return the schedule using a single space between fields
     */
    @Override
    public String toString() {
        return expression;
    }
}
