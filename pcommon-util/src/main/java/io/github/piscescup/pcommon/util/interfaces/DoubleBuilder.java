package io.github.piscescup.pcommon.util.interfaces;

import io.github.piscescup.pcommon.util.exception.IllegalBuilderConfigurationException;

/**
 * A builder that produces a {@code double} result.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface DoubleBuilder {

    /**
     * Builds and returns the result as a primitive value.
     *
     * @return the built result
     * @throws IllegalBuilderConfigurationException if the builder
     *         is in an invalid state or its configuration is incomplete
     */
    double buildAsDouble() throws IllegalBuilderConfigurationException;

    /**
     * @return a builder that boxes the result of each primitive build
     */
    default Builder<Double> boxed() {
        return this::buildAsDouble;
    }

}
