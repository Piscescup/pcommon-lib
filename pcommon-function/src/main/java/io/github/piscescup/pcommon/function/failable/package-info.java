/**
 * Exception-aware ("failable") functional interfaces.
 *
 * <p>This package contains {@code Failable} functional interfaces mirroring those in
 * {@link io.github.piscescup.pcommon.function}, but allowing the functional method
 * to throw an exception of type {@code E}.
 *
 * <p>These interfaces are useful when integrating with APIs that may throw checked
 * exceptions (I/O, reflection, parsing, database operations, etc.) while still keeping
 * functional composition and pipeline readability.
 *
 * <h2>Typed Exception Model</h2>
 * <p>Most interfaces declare a type parameter {@code E extends Throwable} and a
 * primary method such as:
 * <ul>
 *     <li>{@code applyOrThrow(...)} for functions</li>
 *     <li>{@code testOrThrow(...)} for predicates</li>
 *     <li>{@code acceptOrThrow(...)} for consumers</li>
 *     <li>{@code runOrThrow()} for tasks with no result</li>
 *     <li>{@code callOrThrow()} for tasks with a result</li>
 * </ul>
 *
 * <p>Convenience default methods may be provided to adapt to non-throwing counterparts
 * or to handle exceptions via user-supplied strategies.
 *
 * <h2>Chaining operations</h2>
 * <p>Functions and multi-argument consumers use {@code andThen} for an ordinary
 * callback and {@code andThenTry} for a callback that can throw {@code E}.
 * The first exception propagates unchanged and skips all remaining steps.
 *
 * <pre>{@code
 * FailableFunction<String, Path, IOException> path = Path::of;
 * var readTrimmed = path.andThenTry(Files::readString).andThen(String::trim);
 * }</pre>
 *
 * <p>The single-argument {@link io.github.piscescup.pcommon.function.failable.FailableConsumer}
 * has only one {@code andThen} method, which accepts a failable consumer.
 *
 * <p>Predicates of all arities use {@code and} and {@code or} for ordinary
 * predicates, and {@code andTry} and {@code orTry} for failable ones. Both
 * forms short-circuit. {@link io.github.piscescup.pcommon.function.failable.FailableFunctions}
 * provides named adapters such as {@code uncheckedFunction} and
 * {@code uncheckedPredicate} for use with JDK APIs.
 *
 * <h2>Design Goals</h2>
 * <ul>
 *     <li>Make exception flow explicit and type-safe</li>
 *     <li>Enable composition without losing checked-exception information</li>
 *     <li>Minimize boilerplate in high-arity functional pipelines</li>
 * </ul>
 *
 * <p>If you do not need checked-exception support, prefer the non-failable interfaces in
 * {@link io.github.piscescup.pcommon.function}.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.function.failable;
