package io.github.piscescup.pcommon.util.functions;

import io.github.piscescup.pcommon.util.entries.BinEntry;
import io.github.piscescup.pcommon.util.functions.primitive.CharUnaryOperator;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Represents a function that accepts an object-valued argument and a
 * {@code char}-valued argument and produces a {@code char}-valued
 * result.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #applyAsChar(Object, char)}.
 *
 * @param <X> the type of the object argument
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface ObjCharToCharFunction<X> {

    /**
     * Applies this function to the given arguments.
     *
     * @param x the object argument
     * @param value the {@code char}-valued argument
     * @return the function result
     */
    char applyAsChar(X x, char value);

    /**
     * Applies this function and returns its result as a {@link Character}.
     *
     * @param x the object argument
     * @param value the {@code char}-valued argument
     * @return the boxed function result
     * @throws NullPointerException if {@code x} is {@code null}
     */
    default Character boxedApply(X x, char value) {
        NullValidation.requireNonNull(x);
        return applyAsChar(x, value);
    }

    /**
     * Partially applies the object argument to this function.
     *
     * @param x the object argument to bind
     * @return an operator accepting the remaining primitive value
     * @throws NullPointerException if {@code x} is {@code null}
     */
    default CharUnaryOperator apply(X x) {
        NullValidation.requireNonNull(x);
        return value -> applyAsChar(x, value);
    }

    /**
     * Returns a composed function that first applies this function and then
     * applies the {@code after} operator.
     *
     * @param after the operator to apply after this function
     * @return the composed function
     * @throws NullPointerException if {@code after} is {@code null}
     */
    default ObjCharToCharFunction<X> andThen(CharUnaryOperator after) {
        NullValidation.requireNonNull(after);
        return (x, value) -> after.applyAsChar(applyAsChar(x, value));
    }

    /**
     * Returns the curried form of this function.
     *
     * @return a function that accepts the object argument and returns an
     *         operator accepting the primitive argument
     */
    default Function<X, CharUnaryOperator> curried() {
        return x -> value -> applyAsChar(x, value);
    }

    /**
     * Indicates whether this function is memoized.
     *
     * @return {@code true} if this function is memoized; {@code false} otherwise
     */
    default boolean isMemorized() {
        return this instanceof Memorized;
    }

    /**
     * Returns a memoized version of this function.
     *
     * @return a memoized function
     */
    default ObjCharToCharFunction<X> memorized() {
        if (isMemorized()) return this;

        final Map<BinEntry<X, Character>, Character> cache =
            new ConcurrentHashMap<>();

        return (ObjCharToCharFunction<X> & Memorized) (x, value) -> {
            final BinEntry<X, Character> entry = new BinEntry<>(x, value);
            return cache.computeIfAbsent(
                entry,
                e -> applyAsChar(e.x1(), e.x2())
            );
        };
    }

    /**
     * Returns a function that always returns the given constant.
     *
     * @param constant the constant result
     * @param <X> the type of the object argument
     * @return a constant function
     */
    static <X> ObjCharToCharFunction<X> constant(char constant) {
        return (x, value) -> constant;
    }

    /**
     * Returns the given function.
     *
     * @param function the function to return
     * @param <X> the type of the object argument
     * @return the given function
     * @throws NullPointerException if {@code function} is {@code null}
     */
    static <X> ObjCharToCharFunction<X> of(ObjCharToCharFunction<X> function) {
        NullValidation.requireNonNull(function);
        return function;
    }

    /**
     * Narrows the given function to a specific object argument type.
     *
     * @param function the function to narrow
     * @param <X> the target object argument type
     * @return the narrowed function
     * @throws NullPointerException if {@code function} is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X> ObjCharToCharFunction<X> narrow(
        ObjCharToCharFunction<? super X> function
    ) {
        NullValidation.requireNonNull(function);
        return (ObjCharToCharFunction<X>) function;
    }
}

