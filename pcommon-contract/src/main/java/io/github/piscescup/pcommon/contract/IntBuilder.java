package io.github.piscescup.pcommon.contract;

import io.github.piscescup.pcommon.contract.exception.IllegalBuilderConfigurationException;

/**
 * A builder that produces an {@code int} result.
 *
 * <p>Use {@link #buildAsInt()} to obtain the result without boxing.
 *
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
