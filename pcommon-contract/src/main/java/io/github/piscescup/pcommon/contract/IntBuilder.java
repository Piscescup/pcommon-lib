package io.github.piscescup.pcommon.contract;

import io.github.piscescup.pcommon.contract.exception.IllegalBuilderConfigurationException;

/**
 * A functional interface for building and producing a primitive {@code int} result.
 *
 * <p>This is an {@code int}-producing specialization of {@link Builder} that avoids
 * boxing overhead when callers consume the primitive value directly via
 * {@link #buildAsInt()}. Implementations should validate required configuration
 * and throw {@link IllegalBuilderConfigurationException} when the builder state is
 * invalid or incomplete.
 *
 * <p>Use {@link #boxed()} to adapt an instance to {@code Builder<Integer>} for APIs
 * that require a generic builder.
 *
 * <pre>{@code
 * IntBuilder port = () -> 8080;
 * int primitive = port.buildAsInt(); // 8080
 * Builder<Integer> boxed = port.boxed();
 * Integer wrapped = boxed.build();   // Integer.valueOf(8080)
 * }</pre>
 *
 * @apiNote Reusability and thread safety depend on the implementation. The adapter
 * returned by {@link #boxed()} delegates each {@link Builder#build()} call directly to
 * {@link #buildAsInt()} and does not cache the result.
 * @implSpec The default {@link #boxed()} method returns a builder equivalent to
 * {@code this::buildAsInt}.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface IntBuilder {

    /**
     * Builds and returns the result as a primitive value.
     *
     * @return the built result
     * @throws IllegalBuilderConfigurationException if the builder
     *                                              is in an invalid state or its configuration is incomplete
     */
    int buildAsInt() throws IllegalBuilderConfigurationException;

    /**
     * Adapts this builder to the generic {@link Builder} interface.
     * Each call to the adapter's {@code build()} invokes {@link #buildAsInt()}.
     *
     * @return a builder that boxes each result as an {@link Integer}
     */
    default Builder<Integer> boxed() {
        return this::buildAsInt;
    }

}
