package io.github.piscescup.pcommon.util;

import io.github.piscescup.pcommon.function.failable.FailableBinConsumer;
import io.github.piscescup.pcommon.function.failable.FailableBinFunction;
import io.github.piscescup.pcommon.function.failable.FailableFunction;
import io.github.piscescup.pcommon.lang.pair.Pair;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

/**
 * Operations on a {@link Pair} that propagate exceptions from their callbacks.
 * Use the instance methods on {@code Pair} for ordinary JDK callbacks.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class PairUtils {
    private PairUtils() {
    }

    /**
     * Maps the left element and keeps the original right element.
     *
     * @param pair   the source pair
     * @param mapper the mapping function applied to the left element
     * @param <L>    the left element type
     * @param <R>    the right element type
     * @param <NL>   the new left element type
     * @param <E>    the throwable type
     * @return a new pair with mapped left element and original right element
     * @throws NullPointerException if the pair or any callback is null
     * @throws E                    if the mapper throws
     */
    public static <L, R, NL, E extends Throwable> Pair<NL, R> mappedLeftOrThrow(
        Pair<L, R> pair,
        FailableFunction<? super L, ? extends NL, ? extends E> mapper
    ) throws E {
        NullValidation.requireNonNull(pair);
        NullValidation.requireNonNull(mapper);
        return Pair.of(mapper.applyOrThrow(pair.getLeft()), pair.getRight());
    }

    /**
     * Applies a mapper to the left element.
     *
     * @param pair   the source pair
     * @param mapper the mapping function applied to the left element
     * @param <L>    the left element type
     * @param <V>    the result type
     * @param <E>    the throwable type
     * @return the mapped value
     * @throws NullPointerException if the pair or any callback is null
     * @throws E                    if the mapper throws
     */
    public static <L, V, E extends Throwable> V applyLeftOrThrow(
        Pair<L, ?> pair,
        FailableFunction<? super L, ? extends V, ? extends E> mapper
    ) throws E {
        NullValidation.requireNonNull(pair);
        NullValidation.requireNonNull(mapper);
        return mapper.applyOrThrow(pair.getLeft());
    }

    /**
     * Maps the right element and keeps the original left element.
     *
     * @param pair   the source pair
     * @param mapper the mapping function applied to the right element
     * @param <L>    the left element type
     * @param <R>    the right element type
     * @param <NR>   the new right element type
     * @param <E>    the throwable type
     * @return a new pair with original left element and mapped right element
     * @throws NullPointerException if the pair or any callback is null
     * @throws E                    if the mapper throws
     */
    public static <L, R, NR, E extends Throwable> Pair<L, NR> mappedRightOrThrow(
        Pair<L, R> pair,
        FailableFunction<? super R, ? extends NR, ? extends E> mapper
    ) throws E {
        NullValidation.requireNonNull(pair);
        NullValidation.requireNonNull(mapper);
        return Pair.of(pair.getLeft(), mapper.applyOrThrow(pair.getRight()));
    }

    /**
     * Applies a mapper to the right element.
     *
     * @param pair   the source pair
     * @param mapper the mapping function applied to the right element
     * @param <R>    the right element type
     * @param <V>    the result type
     * @param <E>    the throwable type
     * @return the mapped value
     * @throws NullPointerException if the pair or any callback is null
     * @throws E                    if the mapper throws
     */
    public static <R, V, E extends Throwable> V applyRightOrThrow(
        Pair<?, R> pair,
        FailableFunction<? super R, ? extends V, ? extends E> mapper
    ) throws E {
        NullValidation.requireNonNull(pair);
        NullValidation.requireNonNull(mapper);
        return mapper.applyOrThrow(pair.getRight());
    }

    /**
     * Maps the left element first. If it throws, the right mapper is skipped.
     *
     * @param pair        the source pair
     * @param leftMapper  the mapping function applied to the left element
     * @param rightMapper the mapping function applied to the right element
     * @param <L>         the left element type
     * @param <R>         the right element type
     * @param <NL>        the new left element type
     * @param <NR>        the new right element type
     * @param <E>         the throwable type
     * @return a new pair containing the mapped elements
     * @throws NullPointerException if the pair or any callback is null
     * @throws E                    if any mapper throws
     */
    public static <L, R, NL, NR, E extends Throwable> Pair<NL, NR> mappedOrThrow(
        Pair<L, R> pair,
        FailableFunction<? super L, ? extends NL, ? extends E> leftMapper,
        FailableFunction<? super R, ? extends NR, ? extends E> rightMapper
    ) throws E {
        NullValidation.requireNonNull(pair);
        NullValidation.requireNonNull(leftMapper);
        NullValidation.requireNonNull(rightMapper);
        return Pair.of(leftMapper.applyOrThrow(pair.getLeft()), rightMapper.applyOrThrow(pair.getRight()));
    }

    /**
     * Passes both elements to the mapper in left-to-right order.
     *
     * @param pair   the source pair
     * @param mapper the function that receives both left and right elements
     * @param <L>    the left element type
     * @param <R>    the right element type
     * @param <V>    the result type
     * @param <E>    the throwable type
     * @return the computed value
     * @throws NullPointerException if the pair or any callback is null
     * @throws E                    if the mapper throws
     */
    public static <L, R, V, E extends Throwable> V applyOrThrow(
        Pair<L, R> pair,
        FailableBinFunction<? super L, ? super R, ? extends V, ? extends E> mapper
    ) throws E {
        NullValidation.requireNonNull(pair);
        NullValidation.requireNonNull(mapper);
        return mapper.applyOrThrow(pair.getLeft(), pair.getRight());
    }

    /**
     * Passes both elements to the consumer in left-to-right order.
     *
     * @param pair     the source pair
     * @param consumer the consumer to accept both elements
     * @param <L>      the left element type
     * @param <R>      the right element type
     * @param <E>      the throwable type
     * @throws NullPointerException if the pair or any callback is null
     * @throws E                    if the consumer throws
     */
    public static <L, R, E extends Throwable> void acceptOrThrow(
        Pair<L, R> pair,
        FailableBinConsumer<? super L, ? super R, ? extends E> consumer
    ) throws E {
        NullValidation.requireNonNull(pair);
        NullValidation.requireNonNull(consumer);
        consumer.acceptOrThrow(pair.getLeft(), pair.getRight());
    }
}
