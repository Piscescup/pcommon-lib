package io.github.piscescup.pcommon.lang.pair;

import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.io.Serializable;
import java.util.AbstractMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * A two-element container holding a {@code left} and a {@code right} value.
 *
 * <p>This interface provides functional-style operations for transforming and consuming
 * either side (or both sides) of the pair.
 *
 * <p>The pair can be converted to a {@link Map.Entry} using {@link #toMapEntry()}.</p>
 *
 *
 * @param <L> the left element type, recommend to implement {@link Comparable}
 * @param <R> the right element type, recommend to implement {@link Comparable}
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public interface Pair<L, R> extends Comparable<Pair<L, R>>, Serializable {

    /**
     * Returns the left element of this pair.
     *
     * @return the left element (may be {@code null})
     */
    L getLeft();

    /**
     * Returns the right element of this pair.
     *
     * @return the right element (may be {@code null})
     */
    R getRight();

    /**
     * Creates a {@code Pair} from the given {@link Map.Entry}.
     *
     * @param entry the source entry
     * @param <L>   the left element type
     * @param <R>   the right element type
     * @return a pair containing {@code entry.getKey()} as left and {@code entry.getValue()} as right
     * @throws NullPointerException if {@code entry} is {@code null} (implementation-dependent)
     */
    @Contract("_ -> new")
    static <L, R> @NotNull Pair<L, R> of(final Map.Entry<L, R> entry) {
        return ImmutablePair.of(entry);
    }

    /**
     * Creates a {@code Pair} from the given two values.
     *
     * @param left  the left value (may be {@code null})
     * @param right the right value (may be {@code null})
     * @param <L>   the left element type
     * @param <R>   the right element type
     * @return a pair containing the provided {@code left} and {@code right}
     */
    @Contract("_, _ -> new")
    static <L, R> @NotNull Pair<L, R> of(final L left, final R right) {
        return ImmutablePair.of(left, right);
    }

    /**
     * Maps the left element using the provided mapper and returns a new pair.
     *
     * @param mapper the mapping function applied to the left element
     * @param <NL>   the new left element type
     * @return a new pair with mapped left element and original right element
     * @throws NullPointerException if {@code mapper} is {@code null}
     */
    default <NL> Pair<NL, R> mappedLeft(Function<? super L, ? extends NL> mapper) {
        NullValidation.requireNonNull(mapper);
        return of(mapper.apply(getLeft()), getRight());
    }

    /**
     * Applies a mapping function to the left element and returns the result.
     *
     * <p>This is a convenience method for extracting derived values from the left element
     * without constructing a new pair.</p>
     *
     * @param mapper the mapping function applied to the left element
     * @param <V>    the result type
     * @return the mapped value
     * @throws NullPointerException if {@code mapper} is {@code null}
     */
    default <V> V applyLeft(Function<? super L, ? extends V> mapper) {
        NullValidation.requireNonNull(mapper);
        return mapper.apply(getLeft());
    }

    /**
     * Maps the right element using the provided mapper and returns a new pair.
     *
     * @param mapper the mapping function applied to the right element
     * @param <NR>   the new right element type
     * @return a new pair with original left element and mapped right element
     * @throws NullPointerException if {@code mapper} is {@code null}
     */
    default <NR> Pair<L, NR> mappedRight(Function<? super R, ? extends NR> mapper) {
        NullValidation.requireNonNull(mapper);
        return of(getLeft(), mapper.apply(getRight()));
    }

    /**
     * Applies a mapping function to the right element and returns the result.
     *
     * @param mapper the mapping function applied to the right element
     * @param <V>    the result type
     * @return the mapped value
     * @throws NullPointerException if {@code mapper} is {@code null}
     */
    default <V> V applyRight(Function<? super R, ? extends V> mapper) {
        NullValidation.requireNonNull(mapper);
        return mapper.apply(getRight());
    }

    /**
     * Maps both elements using the provided mappers and returns a new pair.
     *
     * @param leftMapper  the mapping function applied to the left element
     * @param rightMapper the mapping function applied to the right element
     * @param <NL>        the new left element type
     * @param <NR>        the new right element type
     * @return a new pair containing the mapped elements
     * @throws NullPointerException if either mapper is {@code null}
     */
    default <NL, NR> Pair<NL, NR> mapped(
        Function<? super L, ? extends NL> leftMapper,
        Function<? super R, ? extends NR> rightMapper
    ) {
        NullValidation.requireNonNull(leftMapper);
        NullValidation.requireNonNull(rightMapper);
        return of(leftMapper.apply(getLeft()), rightMapper.apply(getRight()));
    }

    /**
     * Applies a mapper to both elements and returns the result.
     *
     * @param mapper the function that receives both left and right elements
     * @param <V>    the result type
     * @return the computed value
     * @throws NullPointerException if {@code mapper} is {@code null}
     */
    default <V> V apply(BiFunction<? super L, ? super R, ? extends V> mapper) {
        NullValidation.requireNonNull(mapper);
        return mapper.apply(getLeft(), getRight());
    }

    /**
     * Performs the provided actions on the left and right elements for side effects,
     * then returns this pair unchanged.
     *
     * <p>This method is useful for debugging, logging, or instrumentation in fluent chains.</p>
     *
     * @param leftAction  the action applied to the left element
     * @param rightAction the action applied to the right element
     * @return this pair
     * @throws NullPointerException if either action is {@code null}
     */
    default Pair<L, R> peek(
        Consumer<? super L> leftAction,
        Consumer<? super R> rightAction
    ) {
        NullValidation.requireNonNull(leftAction);
        NullValidation.requireNonNull(rightAction);
        leftAction.accept(getLeft());
        rightAction.accept(getRight());
        return this;
    }

    /**
     * Consumes both elements using the provided consumer.
     *
     * @param consumer the consumer to accept both elements
     * @throws NullPointerException if {@code consumer} is {@code null}
     */
    default void accept(BiConsumer<? super L, ? super R> consumer) {
        NullValidation.requireNonNull(consumer);
        consumer.accept(getLeft(), getRight());
    }

    /**
     * Returns an immutable snapshot of this pair as a {@link Map.Entry}.
     *
     * <p>The left element becomes the key and the right element becomes the value.
     * Either or both may be {@code null}.</p>
     *
     * @return an immutable entry containing the current elements
     */
    default Map.Entry<L, R> toMapEntry() {
        return new AbstractMap.SimpleImmutableEntry<>(getLeft(), getRight());
    }

}
