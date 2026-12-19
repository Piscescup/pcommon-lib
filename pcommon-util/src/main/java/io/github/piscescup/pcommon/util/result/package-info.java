/**
 * Sealed result types for representing operations that may succeed with a value
 * or fail with an exception or a typed error.
 *
 * <p>{@link io.github.piscescup.pcommon.util.result.Try} captures
 * {@link java.lang.Exception} failures (restoring the thread interrupt flag for
 * {@link java.lang.InterruptedException}) while allowing
 * {@link java.lang.Error} instances to propagate immediately. Pattern matching
 * over {@link io.github.piscescup.pcommon.util.result.Try.Success} and
 * {@link io.github.piscescup.pcommon.util.result.Try.Failure} is exhaustive.</p>
 *
 * <p>{@link io.github.piscescup.pcommon.util.result.Result} distinguishes a
 * successful value from a business error and propagates callback exceptions.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.util.result;
