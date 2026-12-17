package io.github.piscescup.pcommon.time.calendar;

import io.github.piscescup.pcommon.lang.range.Range;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static java.util.Objects.requireNonNull;

/**
 * A business calendar with one or more daily working periods. Each period
 * includes its opening time and excludes its closing time. Periods apply to
 * every business day, including exceptional workdays.
 *
 * <pre>{@code
 * var schedule = WorkSchedule.builder(BusinessCalendar.builder().build())
 *         .addPeriod(LocalTime.of(9, 0), LocalTime.NOON)
 *         .addPeriod(LocalTime.of(13, 0), LocalTime.of(17, 0))
 *         .build();
 * var monday = LocalDate.of(2024, 3, 4);
 * schedule.workingDurationBetween(monday.atTime(11, 0), monday.atTime(14, 0)); // PT2H
 * }</pre>
 *
 * <p>Durations use local wall-clock time, independent of time zones and
 * daylight saving transitions. All arguments must be non-null.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class WorkSchedule {
    private final BusinessCalendar calendar;
    private final List<Range<LocalTime>> periods;
    private final Duration dailyDuration;

    private WorkSchedule(BusinessCalendar calendar, List<Range<LocalTime>> periods) {
        this.calendar = calendar;
        this.periods = List.copyOf(periods);
        dailyDuration = durationBefore(LocalTime.MAX);
    }

    /**
     * Starts a schedule without working periods.
     *
     * @param calendar the calendar that determines business days
     * @return a new builder
     */
    public static Builder builder(BusinessCalendar calendar) {
        return new Builder(requireNonNull(calendar, "calendar"));
    }

    /**
     * Tests whether a local date and time falls in a working period on a business day.
     *
     * @param time the local date and time to check
     * @return whether work is scheduled at that time
     */
    public boolean isWorkingTime(LocalDateTime time) {
        return calendar.isBusinessDay(time.toLocalDate())
            && periods.stream().anyMatch(period -> period.contains(time.toLocalTime()));
    }

    /**
     * Totals working time in {@code [start, end)}, excluding breaks and
     * non-business days. Swapping the endpoints negates the duration.
     *
     * @param start the inclusive start for a forward interval
     * @param end   the exclusive end for a forward interval
     * @return the signed duration of scheduled work
     */
    public Duration workingDurationBetween(LocalDateTime start, LocalDateTime end) {
        long days = calendar.businessDaysBetween(start.toLocalDate(), end.toLocalDate());
        // Count from midnight to midnight, then adjust each partial day.
        return dailyDuration.multipliedBy(days).minus(workedBefore(start)).plus(workedBefore(end));
    }

    private Duration workedBefore(LocalDateTime time) {
        return calendar.isBusinessDay(time.toLocalDate()) ? durationBefore(time.toLocalTime()) : Duration.ZERO;
    }

    private Duration durationBefore(LocalTime time) {
        Duration total = Duration.ZERO;
        for (Range<LocalTime> period : periods) {
            LocalTime start = period.getLowerEndpoint();
            LocalTime end = period.getUpperEndpoint();
            if (time.isAfter(start)) {
                total = total.plus(Duration.between(start, time.isBefore(end) ? time : end));
            }
        }
        return total;
    }

    /**
     * Configures the daily working periods of a schedule.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder {
        private final BusinessCalendar calendar;
        private final List<Range<LocalTime>> periods = new ArrayList<>();

        private Builder(BusinessCalendar calendar) {
            this.calendar = calendar;
        }

        /**
         * Adds a period on the same day. Periods may touch and can be added in any order.
         *
         * @param start the inclusive opening time
         * @param end   the exclusive closing time
         * @return this builder
         * @throws IllegalArgumentException if the period is empty, crosses midnight or overlaps another period
         */
        public Builder addPeriod(LocalTime start, LocalTime end) {
            if (!start.isBefore(end)) throw new IllegalArgumentException("A period must start before it ends");
            Range<LocalTime> period = Range.closedOpen(start, end);
            if (periods.stream().anyMatch(period::overlaps)) {
                throw new IllegalArgumentException("Working periods must not overlap");
            }
            periods.add(period);
            return this;
        }

        /**
         * {@return a schedule with the configured working periods}
         *
         * @throws IllegalStateException if no periods have been added
         */
        public WorkSchedule build() {
            if (periods.isEmpty()) throw new IllegalStateException("At least one working period is required");
            return new WorkSchedule(calendar, periods);
        }
    }
}
