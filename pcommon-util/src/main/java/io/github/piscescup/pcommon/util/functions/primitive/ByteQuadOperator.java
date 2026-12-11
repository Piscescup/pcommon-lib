package io.github.piscescup.pcommon.util.functions.primitive;

/**
 * Represents an operation on four {@code byte} operands that returns a {@code byte}.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface ByteQuadOperator {
    byte applyAsByte(byte a, byte b, byte c, byte d);
}

