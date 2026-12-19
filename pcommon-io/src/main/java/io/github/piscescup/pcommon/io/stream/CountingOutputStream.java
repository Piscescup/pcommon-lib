package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import static java.util.Objects.requireNonNull;

/**
 * An {@link OutputStream} decorator that counts the bytes accepted by
 * successful {@link #write(int)} and {@link #write(byte[], int, int)} calls.
 * The running total starts at zero and is exposed via {@link #count()} and
 * {@link #size()}.
 *
 * <p>Because an {@link OutputStream} cannot report how many bytes it wrote
 * before throwing, a failed write does not increment the count. If the count
 * would exceed {@link Long#MAX_VALUE}, {@link ArithmeticException} is thrown
 * after the underlying write returns, without wrapping. Flushing and closing
 * are inherited from {@link FilterOutputStream} and propagate to the underlying
 * destination (closing flushes first). Instances are not thread-safe.
 *
 * <pre>{@code
 * try (var counting = new CountingOutputStream(destination)) {
 *     source.transferTo(counting);
 *     long bytesWritten = counting.count();
 *     DataSize totalSize = counting.size();
 * }
 * }</pre>
 *
 * @apiNote See {@link CountingInputStream} for counting bytes consumed from an
 * input stream.
 * @implNote {@link #write(byte[], int, int)} forwards directly to the
 * underlying stream rather than inheriting {@link FilterOutputStream}'s
 * byte-by-byte loop. Counts are updated using {@link Math#incrementExact(long)}
 * and {@link Math#addExact(long, long)}.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class CountingOutputStream extends FilterOutputStream {
    private long count;

    /**
     * Starts counting from zero.
     *
     * @param output the destination
     */
    public CountingOutputStream(OutputStream output) {
        super(requireNonNull(output, "output"));
    }

    /**
     * {@return the number of bytes written successfully}
     */
    public long count() {
        return count;
    }

    /**
     * {@return the written byte count as a data size}
     */
    public DataSize size() {
        return DataSize.ofBytes(count);
    }

    @Override
    public void write(int value) throws IOException {
        out.write(value);
        count = Math.incrementExact(count);
    }

    @Override
    public void write(byte[] bytes, int offset, int length) throws IOException {
        out.write(bytes, offset, length);
        count = Math.addExact(count, length);
    }
}
