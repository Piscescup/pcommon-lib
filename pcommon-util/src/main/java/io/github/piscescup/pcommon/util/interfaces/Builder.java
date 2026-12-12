package io.github.piscescup.pcommon.util.interfaces;


import io.github.piscescup.pcommon.util.exception.IllegalBuilderConfigurationException;
import io.github.piscescup.pcommon.lang.validation.NullValidation;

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
 * @param <T> the type of object produced by this builder
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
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
     *
     * @throws IllegalBuilderConfigurationException if the object cannot be built due to
     *         invalid state or configuration
     */
    T build() throws IllegalBuilderConfigurationException;

    /**
     * Transforms the result each time the returned builder is invoked.
     *
     * @param mapper the transformation applied after a successful build
     * @param <R> the transformed result type
     * @return the composed builder
     */
    default <R> Builder<R> map(Function<? super T, ? extends R> mapper) {
        NullValidation.requireNonNull(mapper);
        return () -> mapper.apply(build());
    }

    /**
     * Builds the left value, then the right value, and combines the results on each build.
     * If either build fails, the exception propagates immediately.
     *
     * @param other the builder of the right value
     * @param combiner the function combining the left and right values
     * @param <U> the right value type
     * @param <R> the combined result type
     * @return the composed builder
     */
    default <U, R> Builder<R> zip(Builder<? extends U> other,
                                  BiFunction<? super T, ? super U, ? extends R> combiner) {
        NullValidation.requireNonNull(other);
        NullValidation.requireNonNull(combiner);
        return () -> combiner.apply(build(), other.build());
    }


}
