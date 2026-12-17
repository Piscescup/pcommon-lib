package io.github.piscescup.pcommon.time.format;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Formats an instant relative to the current reading of a clock. The largest
 * whole unit among days, hours, minutes and seconds is shown, discarding
 * smaller units. Days are fixed at 24 hours regardless of the clock's zone.
 * Differences under one second are rendered as {@code just now} or {@code 刚刚}.
 *
 * <pre>{@code
 * Instant now = Instant.parse("2025-01-01T12:00:00Z");
 * Clock clock = Clock.fixed(now, ZoneOffset.UTC);
 * RelativeTimeFormatter.english(clock).format(now.minusSeconds(120)); // 2 minutes ago
 * RelativeTimeFormatter.chinese(clock).format(now.plusSeconds(60));   // 1分钟后
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class RelativeTimeFormatter {
    private final Clock clock;
    private final boolean chinese;

    private RelativeTimeFormatter(Clock clock, boolean chinese) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.chinese = chinese;
    }

    /**
     * {@return an English formatter using the system clock}
     */
    public static RelativeTimeFormatter english() {
        return english(Clock.systemUTC());
    }

    /**
     * Creates an English formatter with a reference clock.
     *
     * @param clock the clock to read on each call to {@link #format(Instant)}
     * @return the formatter
     * @throws NullPointerException if the clock is null
     */
    public static RelativeTimeFormatter english(Clock clock) {
        return new RelativeTimeFormatter(clock, false);
    }

    /**
     * {@return a Chinese formatter using the system clock}
     */
    public static RelativeTimeFormatter chinese() {
        return chinese(Clock.systemUTC());
    }

    /**
     * Creates a Chinese formatter with a reference clock.
     *
     * @param clock the clock to read on each call to {@link #format(Instant)}
     * @return the formatter
     * @throws NullPointerException if the clock is null
     */
    public static RelativeTimeFormatter chinese(Clock clock) {
        return new RelativeTimeFormatter(clock, true);
    }

    /**
     * Describes a past, present or future instant relative to the clock.
     *
     * @param target the instant to describe
     * @return the localized description
     * @throws NullPointerException if the target is null
     */
    public String format(Instant target) {
        Objects.requireNonNull(target, "target");
        Duration difference = Duration.between(clock.instant(), target);
        long seconds = difference.abs().getSeconds();
        if (seconds == 0) return chinese ? "刚刚" : "just now";

        boolean past = difference.isNegative();
        if (seconds >= 86_400) return describe(seconds / 86_400, "day", "天", past);
        if (seconds >= 3_600) return describe(seconds / 3_600, "hour", "小时", past);
        if (seconds >= 60) return describe(seconds / 60, "minute", "分钟", past);
        return describe(seconds, "second", "秒", past);
    }

    private String describe(long value, String unit, String chineseUnit, boolean past) {
        if (chinese) return value + chineseUnit + (past ? "前" : "后");
        String phrase = value + " " + unit + (value == 1 ? "" : "s");
        return past ? phrase + " ago" : "in " + phrase;
    }
}
