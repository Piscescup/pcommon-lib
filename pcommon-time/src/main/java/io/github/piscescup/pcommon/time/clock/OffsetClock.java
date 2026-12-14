package io.github.piscescup.pcommon.time.clock;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicReference;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * A clock that follows a base clock with a dynamically adjustable offset.
 * Offset updates are atomic and shared by all zone views. Reading the base
 * instant and the offset are separate operations.
 *
 * <pre>{@code
 * var clock = OffsetClock.of(Clock.systemUTC(), Duration.ofMinutes(5));
 * clock.adjust(Duration.ofMinutes(-2)); // now three minutes ahead
 * clock.setOffset(Duration.ZERO);       // follow the base clock again
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class OffsetClock extends Clock {
    private final Clock base;
    private final AtomicReference<Duration> offset;

    private OffsetClock(Clock base, AtomicReference<Duration> offset) {
        this.base = base;
        this.offset = offset;
    }

    /**
     * Creates a clock in the base zone with an independently adjustable offset.
     *
     * @param base the clock to read on every call to {@link #instant()}
     * @param offset the initial shift, which may be negative
     * @return a new clock with the specified shift
     * @throws NullPointerException if either argument is null
     */
    public static OffsetClock of(Clock base, Duration offset) {
        requireNonNull(base, "base");
        requireNonNull(offset, "offset");
        return new OffsetClock(base, new AtomicReference<>(offset));
    }

    /**
     * Gets the shift currently applied to the base clock.
     *
     * @return the current offset
     */
    public Duration offset() {
        return offset.get();
    }

    /**
     * Atomically replaces the offset in all zone views.
     *
     * @param offset the replacement shift, which may be negative
     * @throws NullPointerException if offset is null
     */
    public void setOffset(Duration offset) {
        this.offset.set(requireNonNull(offset, "offset"));
    }

    /**
     * Atomically adds a signed duration to the offset in all zone views.
     *
     * @param delta the change to apply, which may be negative
     * @return the offset produced by this update
     * @throws NullPointerException if delta is null
     * @throws ArithmeticException if the resulting offset overflows
     */
    public Duration adjust(Duration delta) {
        requireNonNull(delta, "delta");
        return offset.updateAndGet(value -> value.plus(delta));
    }

    /**
     * Gets the current base clock's zone.
     *
     * @return this view's zone
     */
    @Override
    public ZoneId getZone() {
        return base.getZone();
    }

    /**
     * Views the base clock in another zone, sharing the adjustable offset.
     *
     * @param zone the target zone
     * @return a view in that zone, or this clock if the zone matches
     * @throws NullPointerException if zone is null
     */
    @Override
    public OffsetClock withZone(ZoneId zone) {
        requireNonNull(zone, "zone");
        return getZone().equals(zone) ? this : new OffsetClock(base.withZone(zone), offset);
    }

    /**
     * Reads the base clock and adds the current offset.
     *
     * @return the shifted instant
     * @throws DateTimeException if the shifted instant is outside the supported range
     * @throws ArithmeticException if the calculation overflows
     */
    @Override
    public Instant instant() {
        return base.instant().plus(offset());
    }
}
