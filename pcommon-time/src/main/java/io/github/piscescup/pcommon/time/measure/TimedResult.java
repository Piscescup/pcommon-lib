package io.github.piscescup.pcommon.time.measure;

import java.time.Duration;

import static io.github.piscescup.pcommon.lang.validation.ArgumentValidation.requiresTrue;
import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * Immutable holder pairing the return value and elapsed {@link Duration} of a single
 * successful operation.
 *
 * <p>The {@code elapsed} component must be non-null and non-negative; the compact
 * constructor rejects {@code null} with {@link NullPointerException} and negative
 * durations with {@link IllegalArgumentException}. The {@code value} component may be
 * {@code null}.
 *
 * <p>Because {@link Duration} is immutable, a {@code TimedResult} is shallowly
 * immutable and thread-safe; it is deeply immutable when {@code T} is immutable.
 *
 * <pre>{@code
 * TimedResult<String> result = new TimedResult<>("ok", Duration.ofMillis(12));
 * String value = result.value();      // "ok"
 * Duration took = result.elapsed();   // PT0.012S
 * }</pre>
 *
 * @apiNote The generated {@code toString()} method includes {@code value} directly
 * without redaction. Avoid logging instances verbatim when {@code value} holds
 * sensitive data.
 * @param value   the returned value, possibly null
 * @param elapsed the time taken by the operation
 * @param <T>     the value type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public record TimedResult<T>(T value, Duration elapsed) {
    /**
     * Pairs a return value with a non-negative duration.
     *
     * @param value   the returned value, possibly null
     * @param elapsed the time taken by the operation
     * @throws NullPointerException     if elapsed is null
     * @throws IllegalArgumentException if elapsed is negative
     */
    public TimedResult {
        requireNonNull(elapsed, "elapsed");
        requiresTrue(!elapsed.isNegative(), "Elapsed time must be non-negative");
    }
}
