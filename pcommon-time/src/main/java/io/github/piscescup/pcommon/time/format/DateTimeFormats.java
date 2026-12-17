package io.github.piscescup.pcommon.time.format;

import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Locale;

/**
 * Immutable, thread-safe formatters for local dates and times. All use
 * {@link Locale#ROOT} and strict resolution, rejecting invalid dates and times.
 * A year uses the proleptic ISO year ({@code uuuu}), including year zero.
 * None of these formats supplies a time zone or UTC offset.
 *
 * <pre>{@code
 * LocalDateTime.parse("2024-02-29 13:45:00", DateTimeFormats.DATE_TIME);
 * DateTimeFormats.BASIC_DATE.format(LocalDate.of(2024, 2, 29)); // 20240229
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class DateTimeFormats {
    /**
     * Local date in {@code uuuu-MM-dd} format.
     */
    public static final DateTimeFormatter DATE = strict("uuuu-MM-dd");

    /**
     * Local time in {@code HH:mm:ss} format, using the 24-hour clock.
     */
    public static final DateTimeFormatter TIME = strict("HH:mm:ss");

    /**
     * Local date and time in {@code uuuu-MM-dd HH:mm:ss} format.
     */
    public static final DateTimeFormatter DATE_TIME = strict("uuuu-MM-dd HH:mm:ss");

    /**
     * Local date and time in {@code uuuu-MM-dd HH:mm:ss.SSS} format with exactly
     * three fractional digits. Formatting truncates sub-millisecond precision.
     */
    public static final DateTimeFormatter DATE_TIME_MILLIS = strict("uuuu-MM-dd HH:mm:ss.SSS");

    /**
     * Local date in {@code uuuuMMdd} format.
     */
    public static final DateTimeFormatter BASIC_DATE = strict("uuuuMMdd");

    /**
     * Local date and time in {@code uuuuMMddHHmmss} format.
     */
    public static final DateTimeFormatter BASIC_DATE_TIME = strict("uuuuMMddHHmmss");

    private DateTimeFormats() {
    }

    private static DateTimeFormatter strict(String pattern) {
        return DateTimeFormatter.ofPattern(pattern, Locale.ROOT).withResolverStyle(ResolverStyle.STRICT);
    }
}
