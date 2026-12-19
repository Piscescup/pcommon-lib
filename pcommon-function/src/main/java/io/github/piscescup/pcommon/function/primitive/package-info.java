/**
 * Primitive-specialized functional interfaces covering all eight Java primitive
 * types ({@code boolean}, {@code byte}, {@code char}, {@code short},
 * {@code int}, {@code long}, {@code float}, and {@code double}).
 *
 * <p>This package provides {@code <Primitive>*} specializations for
 * {@code Supplier}, {@code Consumer}, {@code Predicate}, {@code Function}, and
 * {@code Unary}/{@code Bin}/{@code Tri}/{@code Quad}/{@code Quin} operators,
 * alongside {@code To<Primitive>*Function} interfaces for arities 1–5 to avoid
 * unnecessary boxing.</p>
 *
 * @implNote Types in this package are standalone functional interfaces and do
 * not extend {@link java.util.function} interfaces.
 *
 * <pre>{@code
 * IntTriOperator clamp = (value, min, max) -> Math.max(min, Math.min(max, value));
 * int result = clamp.applyAsInt(120, 0, 100); // 100
 *
 * ToByteFunction<String> firstAscii = s -> (byte) s.charAt(0);
 * byte code = firstAscii.applyAsByte("A"); // 65
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.function.primitive;
