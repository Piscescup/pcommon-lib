package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;
import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import static java.util.Objects.checkFromIndexSize;
import static java.util.Objects.requireNonNull;

/**
 * Enforces an inclusive byte budget. A write exceeding the remaining budget
 * throws {@link SizeLimitExceededException} before forwarding any part of that
 * write. Successful earlier writes remain visible.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class BoundedOutputStream extends FilterOutputStream {
    private final DataSize limit;
    private long remaining;

    /**
     * Sets the total budget for writes.
     *
     * @param output the destination
     * @param limit  the maximum total size
     */
    public BoundedOutputStream(OutputStream output, DataSize limit) {
        super(requireNonNull(output, "output"));
        this.limit = requireNonNull(limit, "limit");
        remaining = limit.toBytes();
    }

    /**
     * {@return the remaining write budget}
     */
    public DataSize remaining() {
        return DataSize.ofBytes(remaining);
    }

    @Override
    public void write(int value) throws IOException {
        if (remaining == 0) throw new SizeLimitExceededException(limit);
        out.write(value);
        remaining--;
    }

    @Override
    public void write(byte[] bytes, int offset, int length) throws IOException {
        checkFromIndexSize(offset, length, bytes.length);
        if (length > remaining) throw new SizeLimitExceededException(limit);
        out.write(bytes, offset, length);
        remaining -= length;
    }
}
