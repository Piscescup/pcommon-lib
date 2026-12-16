package io.github.piscescup.pcommon.io.exception;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.IOException;
import java.io.Serial;

/**
 * Signals that at least one byte was found beyond an inclusive size limit.
 * The full input length need not be known.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class SizeLimitExceededException extends IOException {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * The inclusive number of bytes permitted by the caller.
     */
    private final long limitBytes;

    /**
     * Creates an exception for the given byte limit.
     *
     * @param limit the maximum permitted size
     */
    public SizeLimitExceededException(DataSize limit) {
        super("Input exceeds " + limit);
        limitBytes = limit.toBytes();
    }

    /**
     * {@return the inclusive limit supplied to the operation}
     */
    public DataSize limit() {
        return DataSize.ofBytes(limitBytes);
    }
}
