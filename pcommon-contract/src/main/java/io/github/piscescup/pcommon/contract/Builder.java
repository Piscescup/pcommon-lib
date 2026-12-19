package io.github.piscescup.pcommon.contract;

import io.github.piscescup.pcommon.contract.exception.IllegalBuilderConfigurationException;

import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * A functional interface for building and producing objects of type {@code T}.
 *
 * <p>This interface represents the terminal form of the
 * <em>Builder Pattern</em>, where all required configuration has
 * been provided and the {@link #build()} method creates the final result.
 *
 * <p>Implementations are expected to:
 * <ul>
 *   <li>Validate all required state before building</li>
 *   <li>Produce a fully-initialized and consistent instance of {@code T}</li>
 *   <li>Throw an {@link IllegalBuilderConfigurationException} if the pre-configuration failed</li>
 * </ul>
 *
 * <p>As a {@link FunctionalInterface}, this type may be implemented using
 * lambda expressions or method references when the construction logic
 * is simple or stateless.
 *
 * <p>Default combinators {@link #map(Function)} and {@link #zip(Builder, BiFunction)}
 * are lazy: they validate their arguments eagerly for {@code null}, and defer invoking
 * the underlying builders until the returned builder's {@code build()} method is called.
 *
 * <pre>{@code
 * Builder<String> greeting = () -> "hello";
 * Builder<Integer> length = greeting.map(String::length);
 * int value = length.build(); // 5
 *
 * Builder<String> combined = greeting.zip(length, (s, n) -> s + ":" + n);
 * String result = combined.build(); // "hello:5"
 * }</pre>
 *
 * @apiNote Whether a builder instance may be invoked more than once or shared across
 * threads is defined by each implementation. Composed builders returned by {@code map}
 * and {@code zip} invoke their source builders on every call to {@code build()}, so they
 * inherit the reusability and thread-safety guarantees of those sources.
 * @implSpec The default {@link #map(Function)} method rejects a {@code null} mapper with
 * {@link NullPointerException}. The default {@link #zip(Builder, BiFunction)} method
 * rejects a {@code null} {@code other} builder or {@code combiner} with
 * {@link NullPointerException}, builds {@code this} before {@code other}, and propagates
 * the first exception thrown without invoking subsequent steps.
 * @param <T> the type of object produced by this builder
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface Builder<T> {

    /**
     * Builds and returns an instance of {@code T}.
     *
     * <p>This method represents the terminal operation of the builder.
     * It should be safe to call exactly once after all required
     * configuration has been completed.
     *
     * @return a newly built instance of {@code T}
     * @throws IllegalBuilderConfigurationException if the object cannot be built due to
     *                                              invalid state or configuration
     */
    T build() throws IllegalBuilderConfigurationException;

    /**
     * Transforms the result each time the returned builder is invoked.
     *
     * @param mapper the transformation applied after a successful build
     * @param <R>    the transformed result type
     * @return the composed builder
     */
    default <R> Builder<R> map(Function<? super T, ? extends R> mapper) {
        Objects.requireNonNull(mapper, "mapper");
        return () -> mapper.apply(build());
    }

    /**
     * Builds the left value, then the right value, and combines the results on each build.
     * If either build fails, the exception propagates immediately.
     *
     * @param other    the builder of the right value
     * @param combiner the function combining the left and right values
     * @param <U>      the right value type
     * @param <R>      the combined result type
     * @return the composed builder
     */
    default <U, R> Builder<R> zip(Builder<? extends U> other,
                                  BiFunction<? super T, ? super U, ? extends R> combiner) {
        Objects.requireNonNull(other, "other");
        Objects.requireNonNull(combiner, "combiner");
        return () -> combiner.apply(build(), other.build());
    }


}
