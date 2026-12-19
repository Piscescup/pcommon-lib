package io.github.piscescup.pcommon.contract;

import io.github.piscescup.pcommon.contract.exception.IllegalBuilderConfigurationException;

/**
 * A functional interface for building and producing a primitive {@code long} result.
 *
 * <p>This is a {@code long}-producing specialization of {@link Builder} that avoids
 * boxing overhead when callers consume the primitive value directly via
 * {@link #buildAsLong()}. Implementations should validate required configuration
 * and throw {@link IllegalBuilderConfigurationException} when the builder state is
 * invalid or incomplete.
 *
 * <p>Use {@link #boxed()} to adapt an instance to {@code Builder<Long>} for APIs
 * that require a generic builder.
 *
 * <pre>{@code
 * LongBuilder timeoutMillis = () -> 30_000L;
 * long primitive = timeoutMillis.buildAsLong(); // 30000L
 * Builder<Long> boxed = timeoutMillis.boxed();
 * Long wrapped = boxed.build();                 // Long.valueOf(30000L)
 * }</pre>
 *
 * @apiNote Reusability and thread safety depend on the implementation. The adapter
 * returned by {@link #boxed()} delegates each {@link Builder#build()} call directly to
 * {@link #buildAsLong()} and does not cache the result.
 * @implSpec The default {@link #boxed()} method returns a builder equivalent to
 * {@code this::buildAsLong}.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface LongBuilder {

    /**
     * Builds and returns the result as a primitive value.
     *
     * @return the built result
     * @throws IllegalBuilderConfigurationException if the builder
     *                                              is in an invalid state or its configuration is incomplete
     */
    long buildAsLong() throws IllegalBuilderConfigurationException;

    /**
     * Adapts this builder to the generic {@link Builder} interface.
     * Each call to the adapter's {@code build()} invokes {@link #buildAsLong()}.
     *
     * @return a builder that boxes each result as a {@link Long}
     */
    default Builder<Long> boxed() {
        return this::buildAsLong;
    }

}
