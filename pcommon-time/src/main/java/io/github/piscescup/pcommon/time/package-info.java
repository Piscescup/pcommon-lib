/**
 * Utilities for the Java time API. Calendar operations use ISO dates. Methods
 * that read the current time accept {@link java.time.Clock} for repeatable tests.
 *
 * <ul>
 *     <li>{@link io.github.piscescup.pcommon.time.range.DateRanges} partitions calendar dates.</li>
 *     <li>{@link io.github.piscescup.pcommon.time.calendar.BusinessCalendar} applies workday rules.</li>
 *     <li>{@link io.github.piscescup.pcommon.time.format.DurationFormatter} formats elapsed times.</li>
 *     <li>{@link io.github.piscescup.pcommon.time.clock.MutableClock} controls the current instant.</li>
 *     <li>{@link io.github.piscescup.pcommon.time.measure.Stopwatch} measures elapsed time with a ticker.</li>
 * </ul>
 *
 * <pre>{@code
 * var calendar = BusinessCalendar.builder().addHoliday(LocalDate.of(2024, 1, 1)).build();
 * var week = DateRanges.weekOf(LocalDate.of(2024, 1, 1));
 * DateRanges.businessDays(week, calendar).count(); // 4
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.time;
