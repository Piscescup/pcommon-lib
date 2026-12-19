package io.github.piscescup.pcommon.function.failable;

import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;


/**
 * Represents a function that accepts five arguments and produces a result,
 * potentially throwing a {@link Throwable} of type {@code E}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a> whose
 * functional method is {@link #applyOrThrow(Object, Object, Object, Object, Object)}.
 *
 * <p>Provides per-argument preprocessing with standard {@link Function}
 * instances ({@link #composeX1(Function)} through {@link #composeX5(Function)}),
 * post-composition with either a standard {@link Function}
 * ({@link #andThen(Function)}) or a {@link FailableFunction}
 * ({@link #andThenTry(FailableFunction)}), factories ({@link #constant(Object)},
 * {@link #of(FailableQuinFunction)}), and variance widening
 * ({@link #narrow(FailableQuinFunction)}).
 *
 * <p>Exception and null handling:
 * {@link #applyOrThrow(Object, Object, Object, Object, Object)} imposes no
 * null checks of its own. {@link #constant(Object)} rejects a {@code null}
 * value, and composition, {@link #of(FailableQuinFunction)}, and
 * {@link #narrow(FailableQuinFunction)} reject {@code null} function arguments
 * with {@link NullPointerException}. Any exception of type {@code E} (or any
 * unchecked exception) thrown during preprocessing, this function, or
 * {@code after} propagates directly to the caller without wrapping.
 *
 * <pre>{@code
 * FailableQuinFunction<Path, String, Charset, OpenOption, Integer, String, IOException> readOrWrite =
 *     FailableQuinFunction.of((path, body, charset, opt, retries) -> {
 *         Files.writeString(path, body, charset, opt);
 *         return Files.readString(path, charset);
 *     });
 *
 * FailableQuinFunction<Path, String, Charset, OpenOption, Integer, Integer, IOException> length =
 *     readOrWrite.andThen(String::length);
 * }</pre>
 *
 * @apiNote {@link #andThenTry(FailableFunction)} requires the exact same
 * exception type {@code E}. Use {@link #narrow(FailableQuinFunction)} or
 * {@link FailableFunction#narrow(FailableFunction)} to widen exception types
 * before composing.
 * @param <X1> the type of the first argument to the function
 * @param <X2> the type of the second argument to the function
 * @param <X3> the type of the third argument to the function
 * @param <X4> the type of the fourth argument to the function
 * @param <X5> the type of the fifth argument to the function
 * @param <Y>  the type of the result of the function
 * @param <E>  the type of exception that may be thrown by this function
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see io.github.piscescup.pcommon.function.QuinFunction
 * @since 1.0.0
 */
@FunctionalInterface
public interface FailableQuinFunction<X1, X2, X3, X4, X5, Y, E extends Throwable> {

    /**
     * Transforms the first argument before invoking this function.
     *
     * @param before the transformation to apply to the first argument
     * @param <V>    the new first argument type
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableQuinFunction<V, X2, X3, X4, X5, Y, E> composeX1(Function<? super V, ? extends X1> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> applyOrThrow(before.apply(x1), x2, x3, x4, x5);
    }

    /**
     * Transforms the second argument before invoking this function.
     *
     * @param before the transformation to apply to the second argument
     * @param <V>    the new second argument type
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableQuinFunction<X1, V, X3, X4, X5, Y, E> composeX2(Function<? super V, ? extends X2> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> applyOrThrow(x1, before.apply(x2), x3, x4, x5);
    }

    /**
     * Transforms the third argument before invoking this function.
     *
     * @param before the transformation to apply to the third argument
     * @param <V>    the new third argument type
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableQuinFunction<X1, X2, V, X4, X5, Y, E> composeX3(Function<? super V, ? extends X3> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> applyOrThrow(x1, x2, before.apply(x3), x4, x5);
    }

    /**
     * Transforms the fourth argument before invoking this function.
     *
     * @param before the transformation to apply to the fourth argument
     * @param <V>    the new fourth argument type
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableQuinFunction<X1, X2, X3, V, X5, Y, E> composeX4(Function<? super V, ? extends X4> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> applyOrThrow(x1, x2, x3, before.apply(x4), x5);
    }

    /**
     * Transforms the fifth argument before invoking this function.
     *
     * @param before the transformation to apply to the fifth argument
     * @param <V>    the new fifth argument type
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableQuinFunction<X1, X2, X3, X4, V, Y, E> composeX5(Function<? super V, ? extends X5> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2, x3, x4, x5) -> applyOrThrow(x1, x2, x3, x4, before.apply(x5));
    }

    /**
     * Applies this function to the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @param x3 the third input argument
     * @param x4 the fourth input argument
     * @param x5 the fifth input argument
     * @return the function result
     * @throws E if an error occurs during function evaluation
     */
    Y applyOrThrow(X1 x1, X2 x2, X3 x3, X4 x4, X5 x5) throws E;

    /**
     * Returns a composed {@code FailableQuinFunction} that first applies this function
     * to its input, and then applies the {@code after} function to the result.
     * <p>
     * If evaluation of either function throws an exception, it is relayed to the
     * caller of the composed function.
     *
     * @param after a function that may throw {@code E} when processing the result
     * @param <V>   the type of output of the {@code after} function, and of the composed function
     * @return a composed {@code FailableQuinFunction} that first applies this function
     * and then applies the {@code after} function
     * @throws NullPointerException if {@code after} is {@code null}
     * @see #andThen(Function)
     */
    default <V> FailableQuinFunction<X1, X2, X3, X4, X5, V, E> andThenTry(
        FailableFunction<? super Y, ? extends V, E> after
    ) {
        NullValidation.requireNonNull(after);
        return (x1, x2, x3, x4, x5) ->
            after.applyOrThrow(this.applyOrThrow(x1, x2, x3, x4, x5));
    }

    /**
     * Returns a composed {@code FailableQuinFunction} that first applies this function
     * to its input, and then applies the {@code after} function to the result.
     * <p>
     * If evaluation of this function throws an exception, it is relayed to the
     * caller of the composed function.
     *
     * @param after the function to apply to the result
     * @param <V>   the type of output of the {@code after} function, and of the composed function
     * @return a composed {@code FailableQuinFunction} that first applies this function
     * and then applies the {@code after} function
     * @throws NullPointerException if {@code after} is {@code null}
     * @see #andThenTry(FailableFunction)
     */
    default <V> FailableQuinFunction<X1, X2, X3, X4, X5, V, E> andThen(
        Function<? super Y, ? extends V> after
    ) {
        NullValidation.requireNonNull(after);
        return (x1, x2, x3, x4, x5) ->
            after.apply(this.applyOrThrow(x1, x2, x3, x4, x5));
    }

    /**
     * Returns a {@code FailableQuinFunction} that always returns the given constant value.
     *
     * @param constant the constant value to return
     * @param <X1>     the type of the first argument to the function
     * @param <X2>     the type of the second argument to the function
     * @param <X3>     the type of the third argument to the function
     * @param <X4>     the type of the fourth argument to the function
     * @param <X5>     the type of the fifth argument to the function
     * @param <Y>      the type of the constant and the result of the function
     * @param <E>      the type of exception that may be thrown by the function
     * @return a function that always returns {@code constant}
     * @throws NullPointerException if {@code constant} is {@code null}
     */
    static <X1, X2, X3, X4, X5, Y, E extends Throwable>
    @NotNull FailableQuinFunction<X1, X2, X3, X4, X5, Y, E> constant(Y constant) {
        NullValidation.requireNonNull(constant);
        return (x1, x2, x3, x4, x5) -> constant;
    }

    /**
     * Returns the given function.
     *
     * @param function the function to return
     * @param <X1>     the type of the first argument to the function
     * @param <X2>     the type of the second argument to the function
     * @param <X3>     the type of the third argument to the function
     * @param <X4>     the type of the fourth argument to the function
     * @param <X5>     the type of the fifth argument to the function
     * @param <Y>      the type of the result of the function
     * @param <E>      the type of exception that may be thrown by the function
     * @return {@code function}
     * @throws NullPointerException if {@code function} is {@code null}
     */
    static <X1, X2, X3, X4, X5, Y, E extends Throwable>
    @NotNull FailableQuinFunction<X1, X2, X3, X4, X5, Y, E> of(
        FailableQuinFunction<X1, X2, X3, X4, X5, Y, E> function
    ) {
        NullValidation.requireNonNull(function);
        return function;
    }

    /**
     * Returns the same function with narrower input types and wider result and exception types.
     *
     * @param function the function to be narrowed
     * @param <X1>     the type of the first argument to the function
     * @param <X2>     the type of the second argument to the function
     * @param <X3>     the type of the third argument to the function
     * @param <X4>     the type of the fourth argument to the function
     * @param <X5>     the type of the fifth argument to the function
     * @param <Y>      the type of the result of the function
     * @param <E>      the type of exception that may be thrown by the function
     * @return the given function with the requested types
     * @throws NullPointerException if {@code function} is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X1, X2, X3, X4, X5, Y, E extends Throwable>
    @NotNull FailableQuinFunction<X1, X2, X3, X4, X5, Y, E> narrow(
        FailableQuinFunction<? super X1, ? super X2, ? super X3, ? super X4, ? super X5, ? extends Y, ? extends E> function
    ) {
        NullValidation.requireNonNull(function);
        return (FailableQuinFunction<X1, X2, X3, X4, X5, Y, E>) function;
    }
}
