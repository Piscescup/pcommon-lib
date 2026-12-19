package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;
import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import static java.util.Objects.checkFromIndexSize;
import static java.util.Objects.requireNonNull;

/**
 * An {@link OutputStream} decorator that enforces an inclusive byte budget on
 * writes to an underlying destination. Any write whose length exceeds the
 * remaining budget throws {@link SizeLimitExceededException} before forwarding
 * any bytes from that call, while earlier successful writes remain in the
 * destination.
 *
 * <p>{@link #write(byte[], int, int)} validates the array slice before checking
 * the remaining budget, so invalid bounds throw {@link IndexOutOfBoundsException}
 * regardless of remaining space. A zero-length write is permitted even when
 * {@link #remaining()} is zero and is forwarded unchanged. If the underlying
 * write throws an exception, the remaining budget is not decremented.
 *
 * <p>Flushing and closing are inherited from {@link FilterOutputStream} and
 * propagate to the underlying destination (closing flushes first). Instances
 * are not thread-safe.
 *
 * <pre>{@code
 * try (var bounded = new BoundedOutputStream(destination, DataSize.ofMebibytes(1))) {
 *     bounded.write(payload);
 *     DataSize left = bounded.remaining();
 * }
 * }</pre>
 *
 * @apiNote Pair with {@link BoundedInputStream} when imposing symmetric size
 * limits on framed or streamed I/O.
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
