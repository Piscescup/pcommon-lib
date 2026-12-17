package io.github.piscescup.pcommon.contract;

import io.github.piscescup.pcommon.contract.exception.IllegalBuilderConfigurationException;

/**
 * A builder that produces a {@code long} result.
 *
 * <p>Use {@link #buildAsLong()} to obtain the result without boxing.
 *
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
