
/**
 * Provides generic {@code Pair}-based abstractions for holding two related values,
 * with explicit support for both immutable and mutable semantics.
 *
 * <p>Two implementations of {@link io.github.piscescup.pcommon.lang.pair.Pair}
 * provide different mutability guarantees.
 * <ul>
 *   <li>{@link io.github.piscescup.pcommon.lang.pair.ImmutablePair} – an immutable pair whose
 *       components cannot be modified after creation</li>
 *   <li>{@link io.github.piscescup.pcommon.lang.pair.MutablePair} – a mutable pair allowing
 *       controlled updates to its components</li>
 * </ul>
 *
 * <p>Both variants accept null elements and support mapping and consumption
 * through {@link java.util.function} interfaces.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.lang.pair;
