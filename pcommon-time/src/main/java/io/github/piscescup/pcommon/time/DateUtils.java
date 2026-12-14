package io.github.piscescup.pcommon.time;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.IsoFields;

import static java.time.DayOfWeek.MONDAY;
import static java.time.DayOfWeek.SATURDAY;
import static java.time.DayOfWeek.SUNDAY;
import static java.time.temporal.TemporalAdjusters.nextOrSame;
import static java.time.temporal.TemporalAdjusters.previousOrSame;

/**
 * ISO calendar boundaries and comparisons. Weeks run from Monday through
 * Sunday. Quarters start in January, April, July and October.
 * All end dates are inclusive. A boundary outside the supported date range
 * raises a {@link java.time.DateTimeException}.
 *
 * <pre>{@code
 * LocalDate date = LocalDate.of(2024, 2, 29);
 * DateUtils.startOfWeek(date);    // 2024-02-26
 * DateUtils.endOfQuarter(date);   // 2024-03-31
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class DateUtils {
    private DateUtils() {}

    /**
     * {@return the Monday of that week}
     *
     * @param date a day in the week
     */
    public static LocalDate startOfWeek(LocalDate date) {
        return date.with(previousOrSame(MONDAY));
    }

    /**
     * {@return the Sunday of that week}
     *
     * @param date a day in the week
     */
    public static LocalDate endOfWeek(LocalDate date) {
        return date.with(nextOrSame(SUNDAY));
    }

    /**
     * {@return the first day of that month}
     *
     * @param date a day in the month
     */
    public static LocalDate startOfMonth(LocalDate date) {
        return date.withDayOfMonth(1);
    }

    /**
     * {@return the last day of that month}
     *
     * @param date a day in the month
     */
    public static LocalDate endOfMonth(LocalDate date) {
        return date.withDayOfMonth(date.lengthOfMonth());
    }

    /**
     * {@return the first day of that quarter}
     *
     * @param date a day in the quarter
     */
    public static LocalDate startOfQuarter(LocalDate date) {
        return date.with(IsoFields.DAY_OF_QUARTER, 1);
    }

    /**
     * {@return the last day of that quarter}
     *
     * @param date a day in the quarter
     */
    public static LocalDate endOfQuarter(LocalDate date) {
        return endOfMonth(startOfQuarter(date).plusMonths(2));
    }

    /**
     * {@return January 1 of that year}
     *
     * @param date a day in the year
     */
    public static LocalDate startOfYear(LocalDate date) {
        return date.withDayOfYear(1);
    }

    /**
     * {@return December 31 of that year}
     *
     * @param date a day in the year
     */
    public static LocalDate endOfYear(LocalDate date) {
        return date.withDayOfYear(date.lengthOfYear());
    }

    /**
     * {@return the calendar quarter, from 1 through 4}
     *
     * @param date the date to inspect
     */
    public static int quarterOf(LocalDate date) {
        return date.get(IsoFields.QUARTER_OF_YEAR);
    }

    /**
     * {@return whether the date is Saturday or Sunday}
     *
     * @param date the date to inspect
     * @see io.github.piscescup.pcommon.time.calendar.BusinessCalendar
     */
    public static boolean isWeekend(LocalDate date) {
        return date.getDayOfWeek() == SATURDAY || date.getDayOfWeek() == SUNDAY;
    }

    /**
     * {@return whether the next day starts a new month}
     *
     * @param date the date to inspect
     */
    public static boolean isLastDayOfMonth(LocalDate date) {
        return date.getDayOfMonth() == date.lengthOfMonth();
    }

    /**
     * {@return the number of days left in the year, excluding the date itself}
     *
     * @param date the reference date
     */
    public static int remainingDaysOfYear(LocalDate date) {
        return date.lengthOfYear() - date.getDayOfYear();
    }

    /**
     * Counts completed years. A February 29 birthday advances on March 1
     * in a non-leap year.
     *
     * @param birthday the date of birth
     * @param today the date on which to determine the age
     * @return the number of complete years
     * @throws IllegalArgumentException if the birthday is after today
     */
    public static int age(LocalDate birthday, LocalDate today) {
        if (birthday.isAfter(today)) throw new IllegalArgumentException("Birthday is in the future");
        return (int) ChronoUnit.YEARS.between(birthday, today);
    }

    /**
     * {@return the age according to {@link #age(LocalDate, LocalDate)}}
     *
     * @param birthday the date of birth
     * @param clock the source of today's date and time zone
     * @throws IllegalArgumentException if the birthday is after today
     */
    public static int age(LocalDate birthday, Clock clock) {
        return age(birthday, LocalDate.now(clock));
    }

    /**
     * {@return whether the dates are in the same Monday-to-Sunday week}
     *
     * @param first the first date
     * @param second the second date
     */
    public static boolean isSameWeek(LocalDate first, LocalDate second) {
        return startOfWeek(first).equals(startOfWeek(second));
    }

    /**
     * {@return whether the dates share a calendar year and month}
     *
     * @param first the first date
     * @param second the second date
     */
    public static boolean isSameMonth(LocalDate first, LocalDate second) {
        return first.getYear() == second.getYear() && first.getMonth() == second.getMonth();
    }

    /**
     * {@return whether the dates share a calendar year and quarter}
     *
     * @param first the first date
     * @param second the second date
     */
    public static boolean isSameQuarter(LocalDate first, LocalDate second) {
        return first.getYear() == second.getYear() && quarterOf(first) == quarterOf(second);
    }
}
