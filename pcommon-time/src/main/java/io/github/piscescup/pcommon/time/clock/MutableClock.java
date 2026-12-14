package io.github.piscescup.pcommon.time.clock;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicReference;

import static io.github.piscescup.pcommon.lang.validation.ArgumentValidation.requiresTrue;
import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * A thread-safe clock whose instant changes only on explicit updates.
 * All zone views share the same instant. An advance adds an exact duration
 * on the time line, even across a daylight saving transition.
 *
 * <pre>{@code
 * var clock = MutableClock.of(Instant.EPOCH, ZoneOffset.UTC);
 * clock.advance(Duration.ofMinutes(5));
 * Instant.now(clock); // 1970-01-01T00:05:00Z
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class MutableClock extends Clock {
    private final AtomicReference<Instant> current;
    private final ZoneId zone;

    private MutableClock(AtomicReference<Instant> current, ZoneId zone) {
        this.current = current;
        this.zone = zone;
    }

    /**
     * Creates a clock at the given instant and zone.
     *
     * @param instant the initial instant
     * @param zone the zone used for local dates and times
     * @return a new independently adjustable clock
     * @throws NullPointerException if either argument is null
     */
    public static MutableClock of(Instant instant, ZoneId zone) {
        requireNonNull(instant, "instant");
        requireNonNull(zone, "zone");
        return new MutableClock(new AtomicReference<>(instant), zone);
    }

    /**
     * Atomically replaces the instant in all zone views. The new instant
     * may be earlier than the current one.
     *
     * @param instant the replacement instant
     * @throws NullPointerException if instant is null
     */
    public void setInstant(Instant instant) {
        current.set(requireNonNull(instant, "instant"));
    }

    /**
     * Atomically advances the instant in all zone views. A failed update
     * leaves the stored instant unchanged.
     *
     * @param duration the non-negative amount to advance
     * @return the instant produced by this update
     * @throws NullPointerException if duration is null
     * @throws IllegalArgumentException if duration is negative
     * @throws DateTimeException if the resulting instant is outside the supported range
     * @throws ArithmeticException if the calculation overflows
     */
    public Instant advance(Duration duration) {
        requireNonNull(duration, "duration");
        requiresTrue(!duration.isNegative(), "Advance duration must be non-negative");
        return current.updateAndGet(instant -> instant.plus(duration));
    }

    /**
     * Gets the zone used for local dates and times.
     *
     * @return this view's zone
     */
    @Override
    public ZoneId getZone() {
        return zone;
    }

    /**
     * Views the same mutable instant in another zone. Changes through either
     * view are immediately visible through the other.
     *
     * @param zone the target zone
     * @return a view in that zone, or this clock if the zone matches
     * @throws NullPointerException if zone is null
     */
    @Override
    public MutableClock withZone(ZoneId zone) {
        requireNonNull(zone, "zone");
        return this.zone.equals(zone) ? this : new MutableClock(current, zone);
    }

    /**
     * Reads the current instant without advancing it.
     *
     * @return the stored instant
     */
    @Override
    public Instant instant() {
        return current.get();
    }
}
