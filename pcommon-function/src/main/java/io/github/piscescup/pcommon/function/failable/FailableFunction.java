package io.github.piscescup.pcommon.function.failable;


import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;

/**
 * Represents a function that accepts one argument and produces a result,
 * potentially throwing a {@link Throwable} of type {@code E}.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a> whose
 * functional method is {@link #applyOrThrow(Object)}.
 *
 * <p>This interface is similar to {@link Function}, but allows the operation
 * to throw a specified exception type (checked or unchecked, since
 * {@code E extends Throwable}). Provides input preprocessing via
 * {@link #compose(Function)}, post-composition with either a standard
 * {@link Function} ({@link #andThen(Function)}) or another
 * {@code FailableFunction} ({@link #andThenTry(FailableFunction)}), factories
 * ({@link #constant(Object)}, {@link #identity()}), and variance widening
 * ({@link #narrow(FailableFunction)}).
 *
 * <p>Exception and null handling: {@link #applyOrThrow(Object)} imposes no
 * null checks of its own. {@link #constant(Object)} rejects a {@code null}
 * value, and composition/narrowing methods reject {@code null} function
 * arguments with {@link NullPointerException}. Any exception of type {@code E}
 * (or any unchecked exception) thrown during preprocessing, this function, or
 * {@code after} propagates directly to the caller without wrapping.
 *
 * <pre>{@code
 * FailableFunction<Path, String, IOException> readText = Files::readString;
 * FailableFunction<String, Integer, IOException> lineCount =
 *     readText.compose(Path::of)
 *             .andThen(s -> s.lines().toList().size());
 *
 * int lines = lineCount.applyOrThrow("README.md");
 * }</pre>
 *
 * @apiNote {@link #andThenTry(FailableFunction)} requires the exact same
 * exception type {@code E}. Use {@link #narrow(FailableFunction)} to widen a
 * function with a more specific exception type before composing.
 * @param <X> the type of the input to the function
 * @param <Y> the type of the result of the function
 * @param <E> the type of exception that may be thrown by this function
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see Function
 * @since 1.0.0
 */
@FunctionalInterface
public interface FailableFunction<X, Y, E extends Throwable> {

    /**
     * Applies this function to the given argument.
     *
     * @param x the function argument
     * @return the function result
     * @throws E if an error occurs during function execution
     */
    Y applyOrThrow(X x) throws E;

    /**
     * Transforms the input before applying this function. Exceptions from either
     * step propagate to the caller.
     *
     * @param before the input transformation
     * @param <V>    the input type of the composed function
     * @return the composed function
     * @throws NullPointerException if the transformation is null
     */
    default <V> FailableFunction<V, Y, E> compose(Function<? super V, ? extends X> before) {
        NullValidation.requireNonNull(before);
        return value -> applyOrThrow(before.apply(value));
    }

    /**
     * Returns a composed {@code FailableFunction} that first applies this function to its input, and then applies the
     * {@code after} function to the result. If evaluation of either function throws an exception, it is relayed to the
     * caller of the composed function.
     *
     * @param <V>   the type of output of the {@code after} function, and of the composed function
     * @param after the function to apply to the result
     * @return a composed {@code FailableFunction} that first applies this function and then applies the {@code after} function
     * @throws NullPointerException if {@code after} is {@code null}
     * @see #andThenTry(FailableFunction)
     */
    default <V> FailableFunction<X, V, E> andThen(
        Function<? super Y, ? extends V> after
    ) {
        NullValidation.requireNonNull(after);
        return (final X x) -> after.apply(applyOrThrow(x));
    }

    /**
     * Returns a composed {@code FailableFunction} that first applies this function
     * to its input, and then applies the {@code after} function to the result.
     * <p>
     * If evaluation of either function throws an exception, it is relayed to
     * the caller of the composed function.
     *
     * @param <V>   the type of output of the {@code after} function, and of the
     *              composed function
     * @param after a function that may throw {@code E} when processing the result
     * @return a composed {@code FailableFunction} that first applies this function
     * and then applies the {@code after} function
     * @throws NullPointerException if {@code after} is {@code null}
     * @see #andThen(Function)
     */
    default <V> FailableFunction<X, V, E> andThenTry(
        FailableFunction<? super Y, ? extends V, E> after
    ) {
        NullValidation.requireNonNull(after);
        return (final X x) -> after.applyOrThrow(applyOrThrow(x));
    }

    /**
     * Creates a {@code FailableFunction} that always returns the same constant value,
     * regardless of the input it receives.
     *
     * @param <X>      the type of the input to the function
     * @param <Y>      the type of the result of the function
     * @param <E>      the type of exception that may be thrown by this function, though in this case, no exception is expected to be thrown
     * @param constant the constant value to return
     * @return a {@code FailableFunction} which always returns the given constant value
     */
    static <X, Y, E extends Throwable> @NotNull FailableFunction<X, Y, E> constant(Y constant) {
        NullValidation.requireNonNull(constant);
        return x -> constant;
    }

    /**
     * Returns the same function with narrower input types and wider result and exception types.
     *
     * @param <X>              the narrowed input type of the function
     * @param <Y>              the target result type
     * @param <E>              the target exception type
     * @param failableFunction the function to narrow
     * @return the given function with the requested types
     * @throws NullPointerException if the provided function is null
     */
    @SuppressWarnings("unchecked")
    static <X, Y, E extends Throwable> FailableFunction<X, Y, E> narrow(
        FailableFunction<? super X, ? extends Y, ? extends E> failableFunction
    ) {
        NullValidation.requireNonNull(failableFunction);
        return (FailableFunction<X, Y, E>) failableFunction;
    }

    /**
     * Returns a {@code FailableFunction} that always returns its input argument.
     *
     * @param <Y> the type of the input and output to the function
     * @param <E> the type of exception that may be thrown by this function, though in this case, no exception is expected to be thrown
     * @return a {@code FailableFunction} which always returns the input argument it receives
     */
    @Contract(pure = true)
    static <Y, E extends Throwable> @NotNull FailableFunction<Y, Y, E> identity() {
        return y -> y;
    }
}
