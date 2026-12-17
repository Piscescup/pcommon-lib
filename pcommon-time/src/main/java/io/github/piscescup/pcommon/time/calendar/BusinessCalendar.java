package io.github.piscescup.pcommon.time.calendar;

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static java.time.DayOfWeek.SATURDAY;
import static java.time.DayOfWeek.SUNDAY;
import static java.util.Objects.requireNonNull;

/**
 * A weekly business calendar with holidays and exceptional workdays.
 * Explicit workdays override all other rules. A weekend alone does not count
 * as a holiday. All date arguments must be non-null.
 *
 * <pre>{@code
 * var calendar = BusinessCalendar.builder()
 *         .addHoliday(LocalDate.of(2024, 2, 9))
 *         .addWorkday(LocalDate.of(2024, 2, 10))
 *         .build();
 * calendar.nextBusinessDay(LocalDate.of(2024, 2, 8)); // 2024-02-10
 * }</pre>
 *
 * <p>To guard against a provider that marks every date as a holiday, navigation
 * searches at most 146,097 consecutive dates (one Gregorian 400-year cycle)
 * for each business day. Counting between fixed endpoints has no such limit.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class BusinessCalendar {
    private static final int SEARCH_LIMIT = 146_097;
    private static final HolidayProvider NO_HOLIDAYS = date -> false;

    private final Set<DayOfWeek> weekends;
    private final Set<LocalDate> holidays;
    private final Set<LocalDate> workdays;
    private final HolidayProvider holidayProvider;
    private final boolean repeatsWeekly;

    private BusinessCalendar(Builder builder) {
        weekends = builder.weekends;
        holidays = Set.copyOf(builder.holidays);
        workdays = Set.copyOf(builder.workdays);
        holidayProvider = builder.holidayProvider;
        repeatsWeekly = holidays.isEmpty() && workdays.isEmpty() && holidayProvider == NO_HOLIDAYS;
    }

    /**
     * {@return a builder with Saturday and Sunday weekends and no holidays}
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Tests the weekly rule independently of holidays and workday overrides.
     *
     * @param date the date to check
     * @return whether its day of week is a configured weekend
     */
    public boolean isWeekend(LocalDate date) {
        return weekends.contains(date.getDayOfWeek());
    }

    /**
     * Tests both explicit and provider holidays, including those on weekends.
     *
     * @param date the date to check
     * @return whether the date is a holiday without an overriding workday
     */
    public boolean isHoliday(LocalDate date) {
        requireNonNull(date, "date");
        return !workdays.contains(date) && (holidays.contains(date) || holidayProvider.isHoliday(date));
    }

    /**
     * Tests whether work is scheduled on a date.
     *
     * @param date the date to check
     * @return true for explicit workdays and ordinary weekdays free of holidays
     */
    public boolean isBusinessDay(LocalDate date) {
        requireNonNull(date, "date");
        return workdays.contains(date) || (!isWeekend(date) && !isHoliday(date));
    }

    /**
     * Finds the first business day strictly after a date.
     *
     * @param date the excluded starting date
     * @return the next business day
     * @throws DateTimeException if the search limit or supported date range is exceeded
     */
    public LocalDate nextBusinessDay(LocalDate date) {
        return seek(requireNonNull(date, "date"), 1);
    }

    /**
     * Finds the first business day strictly before a date.
     *
     * @param date the excluded starting date
     * @return the previous business day
     * @throws DateTimeException if the search limit or supported date range is exceeded
     */
    public LocalDate previousBusinessDay(LocalDate date) {
        return seek(requireNonNull(date, "date"), -1);
    }

    private LocalDate seek(LocalDate date, int step) {
        for (int i = 0; i < SEARCH_LIMIT; i++) {
            date = date.plusDays(step);
            if (isBusinessDay(date)) return date;
        }
        throw new DateTimeException("No business day found within " + SEARCH_LIMIT + " days");
    }

    /**
     * Moves by a signed number of business days, excluding the starting date.
     * Zero preserves the input even on a non-business day.
     *
     * @param date the starting date
     * @param days the number of business days, negative to move backward
     * @return the resulting date
     * @throws DateTimeException   if the search limit or supported date range is exceeded
     * @throws ArithmeticException if {@code days} is {@link Long#MIN_VALUE}
     */
    public LocalDate plusBusinessDays(LocalDate date, long days) {
        requireNonNull(date, "date");
        if (days == 0) return date;
        int step = days > 0 ? 1 : -1;
        long remaining = Math.absExact(days);
        LocalDate limit = step > 0 ? LocalDate.MAX : LocalDate.MIN;
        if (remaining > Math.abs(limit.toEpochDay() - date.toEpochDay())) {
            throw new DateTimeException("Business day offset exceeds the supported date range");
        }
        if (repeatsWeekly) {
            // Keep the final step to land on a business day even when starting on a weekend.
            int perWeek = 7 - weekends.size();
            long weeks = (remaining - 1) / perWeek;
            date = date.plusWeeks(step * weeks);
            remaining -= weeks * perWeek;
        }
        while (remaining-- > 0) date = seek(date, step);
        return date;
    }

    /**
     * Moves backward by the given number of business days, excluding the starting date.
     * Zero preserves the input even on a non-business day.
     *
     * @param date the starting date
     * @param days the number of business days, negative to move forward
     * @return the resulting date
     * @throws DateTimeException   if the search limit or supported date range is exceeded
     * @throws ArithmeticException if {@code days} is {@link Long#MIN_VALUE}
     */
    public LocalDate minusBusinessDays(LocalDate date, long days) {
        return plusBusinessDays(date, Math.negateExact(days));
    }

    /**
     * Counts business days in {@code [start, end)}. Swapping the endpoints
     * negates the count. A calendar with date-specific rules checks each date.
     *
     * @param start the inclusive start for a forward interval
     * @param end   the exclusive end for a forward interval
     * @return the signed business day count
     */
    public long businessDaysBetween(LocalDate start, LocalDate end) {
        requireNonNull(start, "start");
        requireNonNull(end, "end");
        if (start.isAfter(end)) return -businessDaysBetween(end, start);
        long count = 0;
        if (repeatsWeekly) {
            long weeks = (end.toEpochDay() - start.toEpochDay()) / 7;
            count = weeks * (7 - weekends.size());
            start = start.plusWeeks(weeks);
        }
        for (LocalDate day = start; day.isBefore(end); day = day.plusDays(1)) {
            if (isBusinessDay(day)) count++;
        }
        return count;
    }

    /**
     * Configures a calendar. Each build takes a snapshot of the configured dates.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder {
        private Set<DayOfWeek> weekends = Set.of(SATURDAY, SUNDAY);
        private final Set<LocalDate> holidays = new HashSet<>();
        private final Set<LocalDate> workdays = new HashSet<>();
        private HolidayProvider holidayProvider = NO_HOLIDAYS;

        private Builder() {
        }

        /**
         * Replaces the weekend rule. Providing no days enables a seven-day work week.
         *
         * @param days the non-null days of the week to exclude by default
         * @return this builder
         * @throws IllegalArgumentException if all seven days are weekends
         */
        public Builder weekends(DayOfWeek... days) {
            Set<DayOfWeek> selected = Set.copyOf(Arrays.asList(days));
            if (selected.size() == 7) throw new IllegalArgumentException("At least one weekday must remain");
            weekends = selected;
            return this;
        }

        /**
         * Replaces the provider of additional holidays. The provider is shared
         * with the resulting calendar and consulted at query time.
         *
         * @param provider the holiday rule
         * @return this builder
         */
        public Builder holidayProvider(HolidayProvider provider) {
            holidayProvider = requireNonNull(provider, "provider");
            return this;
        }

        /**
         * Marks a date as a holiday unless explicitly configured as a workday.
         *
         * @param date the holiday to add
         * @return this builder
         */
        public Builder addHoliday(LocalDate date) {
            holidays.add(requireNonNull(date, "date"));
            return this;
        }

        /**
         * Marks a date as a workday regardless of all other rules and call order.
         *
         * @param date the exceptional workday
         * @return this builder
         */
        public Builder addWorkday(LocalDate date) {
            workdays.add(requireNonNull(date, "date"));
            return this;
        }

        /**
         * {@return a calendar with the current rules}
         */
        public BusinessCalendar build() {
            return new BusinessCalendar(this);
        }
    }
}
