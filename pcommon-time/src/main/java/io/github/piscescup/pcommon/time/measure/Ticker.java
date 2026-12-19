package io.github.piscescup.pcommon.time.measure;

/**
 * A monotonic nanosecond source for measuring elapsed time.
 *
 * <p>This is a {@link FunctionalInterface} whose functional method is {@link #read()}.
 * A ticker's origin is arbitrary: individual readings may be negative and may wrap
 * around from {@link Long#MAX_VALUE} to {@link Long#MIN_VALUE}. Subtract an earlier
 * reading from a later reading obtained from the <em>same</em> ticker to measure
 * elapsed intervals strictly shorter than 2<sup>63</sup> nanoseconds, even when the
 * counter wraps between the two reads.
 *
 * <pre>{@code
 * Ticker ticker = Ticker.system();
 * long start = ticker.read();
 * runTask();
 * long elapsedNanos = ticker.read() - start;
 * }</pre>
 *
 * @apiNote Never compare or subtract readings obtained from different {@code Ticker}
 * instances, and do not interpret a single reading as a wall-clock timestamp. The
 * ticker returned by {@link #system()} is backed by {@link System#nanoTime()}, which
 * is thread-safe and monotonic within a JVM instance.
 * @implSpec Implementations must advance monotonically, though repeated equal readings
 * are permitted when consecutive calls occur within the ticker's resolution. Custom
 * implementations should document whether {@link #read()} is thread-safe.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface Ticker {
    /**
     * Reads the current tick. Implementations must advance monotonically,
     * allowing repeated readings for times closer than the ticker resolution.
     *
     * @return the current reading in nanoseconds
     */
    long read();

    /**
     * Returns a ticker backed by {@link System#nanoTime()}.
     *
     * @return the system ticker
     */
    static Ticker system() {
        return System::nanoTime;
    }
}
