package io.github.piscescup.pcommon.time.measure;

/**
 * A nanosecond source for measuring elapsed time. Its origin is arbitrary.
 * Readings may be negative and may wrap from {@link Long#MAX_VALUE} to
 * {@link Long#MIN_VALUE}. Subtract readings from the same ticker to measure
 * intervals shorter than 2<sup>63</sup> nanoseconds.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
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
