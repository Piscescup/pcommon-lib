package io.github.piscescup.pcommon.time.measure;

import java.time.Duration;

import static io.github.piscescup.pcommon.lang.validation.ArgumentValidation.requiresTrue;
import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * The result and elapsed time of one successful operation.
 *
 * @param value the returned value, possibly null
 * @param elapsed the time taken by the operation
 * @param <T> the value type
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public record TimedResult<T>(T value, Duration elapsed) {
    /**
     * Pairs a return value with a non-negative duration.
     *
     * @param value the returned value, possibly null
     * @param elapsed the time taken by the operation
     * @throws NullPointerException if elapsed is null
     * @throws IllegalArgumentException if elapsed is negative
     */
    public TimedResult {
        requireNonNull(elapsed, "elapsed");
        requiresTrue(!elapsed.isNegative(), "Elapsed time must be non-negative");
    }
}
