package io.github.piscescup.pcommon.io.exception;

import java.io.IOException;
import java.io.Serial;

/**
 * Signals that a line exceeded its length limit during decoding.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class LineTooLongException extends IOException {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * The offending one-based physical line number.
     */
    private final long number;
    /**
     * The maximum allowed number of UTF-16 code units.
     */
    private final int limit;

    /**
     * Describes the rejected line.
     *
     * @param number the physical line number
     * @param limit  the configured length limit
     */
    public LineTooLongException(long number, int limit) {
        super("Line " + number + " exceeds " + limit + " UTF-16 code units");
        this.number = number;
        this.limit = limit;
    }

    /**
     * {@return the rejected line number}
     */
    public long number() {
        return number;
    }

    /**
     * {@return the configured maximum line length}
     */
    public int limit() {
        return limit;
    }
}
