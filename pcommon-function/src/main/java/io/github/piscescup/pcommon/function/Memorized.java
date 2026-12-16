package io.github.piscescup.pcommon.function;

/**
 * Marks a function or predicate that already caches its results.
 * Calling {@code memorized()} again returns the same instance.
 *
 * <p>The built-in implementations use a thread-safe cache keyed by the
 * arguments. Null reference arguments are supported. A null return value
 * or an exception leaves the key uncached, so a later call can retry.
 * A computation must not recursively invoke the same memoized instance.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public interface Memorized {
}
