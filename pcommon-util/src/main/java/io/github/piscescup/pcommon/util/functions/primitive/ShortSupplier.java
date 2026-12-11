package io.github.piscescup.pcommon.util.functions.primitive;

import java.util.function.Supplier;

/**
 * Represents a supplier of {@code short}-valued results. This is the
 * {@code short}-producing primitive specialization of {@link Supplier}.
 *
 * <p>There is no requirement that a distinct result be returned each
 * time the supplier is invoked.
 *
 * <p>This is a {@link FunctionalInterface} whose functional method is
 * {@link #getAsShort()}.
 *
 * @see Supplier
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface ShortSupplier {

    /**
     * Gets a {@code short} result.
     *
     * @return a {@code short} result
     */
    short getAsShort();
}
