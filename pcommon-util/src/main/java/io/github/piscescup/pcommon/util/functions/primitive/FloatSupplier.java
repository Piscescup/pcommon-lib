package io.github.piscescup.pcommon.util.functions.primitive;

import java.util.function.Supplier;

/**
 * Represents a supplier of {@code float}-valued results. This is the
 * {@code float}-producing primitive specialization of {@link Supplier}.
 *
 * <p>There is no requirement that a distinct result be returned each
 * time the supplier is invoked.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #getAsFloat()}.
 *
 * @see Supplier
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface FloatSupplier {

    /**
     * Gets a {@code float} result.
     *
     * @return a {@code float} result
     */
    float getAsFloat();
}
