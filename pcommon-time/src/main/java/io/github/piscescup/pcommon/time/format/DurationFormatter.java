package io.github.piscescup.pcommon.time.format;

import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.StringJoiner;

/**
 * Immutable, thread-safe duration formatters with nanosecond precision.
 * A minus sign precedes the entire output for a negative duration.
 *
 * <pre>{@code
 * Duration duration = Duration.ofMinutes(90).plusMillis(250);
 * DurationFormatter.compact().format(duration); // 1h 30m 250ms
 * DurationFormatter.chinese().format(duration); // 1小时30分钟250毫秒
 * DurationFormatter.clock().format(duration);   // 01:30:00.25
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class DurationFormatter {
    private enum Style { COMPACT, CHINESE, CLOCK }

    private static final DurationFormatter COMPACT = new DurationFormatter(Style.COMPACT);
    private static final DurationFormatter CHINESE = new DurationFormatter(Style.CHINESE);
    private static final DurationFormatter CLOCK = new DurationFormatter(Style.CLOCK);

    private final Style style;

    private DurationFormatter(Style style) {
        this.style = style;
    }

    /**
     * Formats nonzero components in descending order, separated by spaces.
     * Zero is {@code 0s}. The result can be parsed by
     * {@link io.github.piscescup.pcommon.time.DurationUtils#parse(CharSequence)}.
     *
     * @return the compact formatter
     */
    public static DurationFormatter compact() {
        return COMPACT;
    }

    /**
     * Formats nonzero components using Chinese unit names, from days down to
     * nanoseconds. Zero is {@code 0秒}.
     *
     * @return the Chinese formatter
     */
    public static DurationFormatter chinese() {
        return CHINESE;
    }

    /**
     * Formats {@code HH:mm:ss} with an optional fractional second of up to nine
     * digits. Hours are unbounded by the day, so one day is {@code 24:00:00}.
     *
     * @return the clock formatter
     */
    public static DurationFormatter clock() {
        return CLOCK;
    }

    /**
     * Formats a duration without rounding. A day is exactly 24 hours.
     *
     * @param duration the duration to format
     * @return the formatted duration
     * @throws NullPointerException if the duration is null
     */
    public String format(Duration duration) {
        Objects.requireNonNull(duration, "duration");
        long seconds = duration.getSeconds();
        int nanos = duration.getNano();
        // Duration stores negative fractions as a negative second and a positive adjustment.
        if (seconds < 0 && nanos != 0) {
            seconds++;
            nanos = 1_000_000_000 - nanos;
        }
        // Divide before taking the magnitude to handle Long.MIN_VALUE seconds.
        long hours = Math.abs(seconds / 3600);
        int minutes = (int) Math.abs(seconds / 60 % 60);
        int remainingSeconds = (int) Math.abs(seconds % 60);
        String sign = duration.isNegative() ? "-" : "";
        if (style == Style.CLOCK) {
            String time = String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, remainingSeconds);
            if (nanos == 0) return sign + time;
            String fraction = String.format(Locale.ROOT, "%09d", nanos);
            int end = fraction.length();
            while (fraction.charAt(end - 1) == '0') end--;
            return sign + time + "." + fraction.substring(0, end);
        }

        StringJoiner parts = new StringJoiner(style == Style.CHINESE ? "" : " ", sign, "");
        parts.setEmptyValue(style == Style.CHINESE ? "0秒" : "0s");
        add(parts, hours / 24, "d", "天");
        add(parts, hours % 24, "h", "小时");
        add(parts, minutes, "m", "分钟");
        add(parts, remainingSeconds, "s", "秒");
        add(parts, nanos / 1_000_000, "ms", "毫秒");
        add(parts, nanos / 1_000 % 1_000, "us", "微秒");
        add(parts, nanos % 1_000, "ns", "纳秒");
        return parts.toString();
    }

    private void add(StringJoiner parts, long value, String unit, String chineseUnit) {
        if (value != 0) parts.add(value + (style == Style.CHINESE ? chineseUnit : unit));
    }
}
