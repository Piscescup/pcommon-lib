package io.github.piscescup.pcommon.function;

/**
 * Marker interface indicating that a function or predicate already caches its
 * results. Calling {@code memorized()} on an instance that implements
 * {@code Memorized} returns the same instance rather than wrapping it again.
 *
 * <p>The built-in {@code memorized()} implementations in this package use an
 * unbounded {@link java.util.concurrent.ConcurrentHashMap} keyed by the
 * invocation arguments (wrapped in a record key so {@code null} reference
 * arguments are supported). A non-null return value is cached; a
 * {@code null} return value (for functions) or a thrown exception leaves the
 * key uncached, so a subsequent call with the same arguments can retry.
 * Because updates run inside {@code computeIfAbsent}, a computation must not
 * recursively invoke the same memoized instance.
 *
 * <p>Built-in types supporting memoization check {@code this instanceof Memorized}
 * via their {@code isMemorized()} default method.
 *
 * <pre>{@code
 * BinFunction<String, String, Integer> distance =
 *     (a, b) -> computeEditDistance(a, b);
 * BinFunction<String, String, Integer> cached = distance.memorized();
 *
 * boolean marked = cached instanceof Memorized; // true
 * boolean same = cached.memorized() == cached;  // true
 * }</pre>
 *
 * @implNote The built-in caches have no size limit or eviction policy. Wrap
 * only pure or effectively idempotent computations over bounded input domains.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see UnaryOperator#memorized()
 * @see BinFunction#memorized()
 * @see BinPredicate#memorized()
 * @see TriFunction#memorized()
 * @see TriPredicate#memorized()
 * @see QuadFunction#memorized()
 * @see QuadPredicate#memorized()
 * @see QuinFunction#memorized()
 * @see QuinPredicate#memorized()
 * @since 1.0.0
 */
public interface Memorized {
}
