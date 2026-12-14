package io.github.piscescup.pcommon.time.calendar;

import java.time.LocalDate;

/**
 * Supplies holiday dates to a {@link BusinessCalendar}. A provider can represent
 * recurring observances or consult an application's holiday data.
 *
 * <pre>{@code
 * HolidayProvider newYear = date -> date.getDayOfYear() == 1;
 * var calendar = BusinessCalendar.builder().holidayProvider(newYear).build();
 * }</pre>
 *
 * <p>Implementations must return consistent answers for the lifetime of a
 * calendar and support concurrent reads if the calendar is shared.</p>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface HolidayProvider {
    /**
     * Checks a date independently of the calendar's weekend and workday overrides.
     *
     * @param date the non-null date to check
     * @return whether the date is a holiday under this provider's rules
     */
    boolean isHoliday(LocalDate date);
}
