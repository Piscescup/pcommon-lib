package io.github.piscescup.pcommon.util.functions.failable;

import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;


/**
 * Represents a function that accepts two arguments and produces a result,
 * potentially throwing an exception.
 * <p>
 * This is a {@link FunctionalInterface} whose functional method is
 * {@link #applyOrThrow(Object, Object)}.
 *
 * @param <X1> the type of the first argument to the function
 * @param <X2> the type of the second argument to the function
 * @param <Y>  the type of the result of the function
 * @param <E>  the type of exception that may be thrown by this function
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface FailableBinFunction<X1, X2, Y, E extends Throwable> {

    /**
     * Transforms the first argument before invoking this function.
     *
     * @param before the transformation to apply to the first argument
     * @param <V> the new first argument type
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableBinFunction<V, X2, Y, E> composeX1(Function<? super V, ? extends X1> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> applyOrThrow(before.apply(x1), x2);
    }

    /**
     * Transforms the second argument before invoking this function.
     *
     * @param before the transformation to apply to the second argument
     * @param <V> the new second argument type
     * @return the composed function
     * @throws NullPointerException if {@code before} is {@code null}
     */
    default <V> FailableBinFunction<X1, V, Y, E> composeX2(Function<? super V, ? extends X2> before) {
        NullValidation.requireNonNull(before);
        return (x1, x2) -> applyOrThrow(x1, before.apply(x2));
    }

    /**
     * Applies this function to the given arguments.
     *
     * @param x1 the first input argument
     * @param x2 the second input argument
     * @return the function result
     * @throws E if an error occurs during function evaluation
     */
    Y applyOrThrow(X1 x1, X2 x2) throws E;

    /**
     * Returns a composed {@code FailableBinFunction} that first applies this function
     * to its input, and then applies the {@code after} function to the result.
     * <p>
     * If evaluation of either function throws an exception, it is relayed to the
     * caller of the composed function.
     *
     * @param after the function to apply after this function is applied
     * @param <V> the type of output of the {@code after} function, and of the composed function
     * @return a composed {@code FailableBinFunction} that first applies this function
     *         and then applies the {@code after} function
     * @throws NullPointerException if {@code after} is {@code null}
     */
    default <V> FailableBinFunction<X1, X2, V, E> andThen(
        Function<? super Y, ? extends V> after
    ) {
        NullValidation.requireNonNull(after);
        return (x1, x2) -> after.apply(this.applyOrThrow(x1, x2));
    }

    /**
     * Returns a composed {@code FailableBinFunction} that first applies this function
     * to its input, and then applies the {@code after} function to the result.
     * <p>
     * If evaluation of either function throws an exception, it is relayed to the
     * caller of the composed function.
     *
     * @param after the function to apply after this function is applied
     * @param <V> the type of output of the {@code after} function, and of the composed function
     * @return a composed {@code FailableBinFunction} that first applies this function
     *         and then applies the {@code after} function
     * @throws NullPointerException if {@code after} is {@code null}
     */
    default <V> FailableBinFunction<X1, X2, V, E> andThen(
        FailableFunction<? super Y, ? extends V, E> after
    ) {
        NullValidation.requireNonNull(after);
        return (x1, x2) -> after.applyOrThrow(this.applyOrThrow(x1, x2));
    }

    /**
     * Narrows a {@code FailableBinFunction} with broader generic bounds to a more
     * specific type.
     * <p>
     * This method performs an unchecked cast and is intended for use in situations
     * where the type safety is guaranteed by the caller.
     *
     * @param failableBinFunction the function to be narrowed
     * @param <X1> the type of the first argument to the function
     * @param <X2> the type of the second argument to the function
     * @param <Y>  the type of the result of the function
     * @param <E>  the type of exception that may be thrown by the function
     * @return the given function, narrowed to the desired generic type
     * @throws NullPointerException if {@code failableBinFunction} is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X1, X2, Y, E extends Throwable> FailableBinFunction<X1, X2, Y, E> narrow(
        FailableBinFunction<? super X1, ? super X2, ? super Y, E> failableBinFunction
    ) {
        NullValidation.requireNonNull(failableBinFunction);
        return (FailableBinFunction<X1, X2, Y, E>) failableBinFunction;
    }

    /**
     * Returns a {@code FailableBinFunction} that always returns the given constant value.
     *
     * @param constant the constant value to return
     * @param <X1> the type of the first argument to the function
     * @param <X2> the type of the second argument to the function
     * @param <Y>  the type of the constant and the result of the function
     * @param <E>  the type of exception that may be thrown by the function
     * @return a function that always returns {@code constant}
     * @throws NullPointerException if {@code constant} is {@code null}
     */
    static <X1, X2, Y, E extends Throwable> @NotNull FailableBinFunction<X1, X2, Y, E> constant(
        Y constant
    ) {
        NullValidation.requireNonNull(constant);
        return (x1, x2) -> constant;
    }
}
