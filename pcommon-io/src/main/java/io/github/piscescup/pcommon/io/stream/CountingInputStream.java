package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

import static java.util.Objects.requireNonNull;

/**
 * An {@link InputStream} decorator that counts the bytes consumed by
 * {@link #read()}, {@link #read(byte[], int, int)}, and {@link #skip(long)}.
 * The running total starts at zero and is exposed via {@link #count()} and
 * {@link #size()}.
 *
 * <p>Mark and reset are inherited from {@link FilterInputStream} and do not
 * rewind the counter; bytes read or skipped again after a reset are counted
 * again. Failed reads or skips do not modify the count. If the count would
 * exceed {@link Long#MAX_VALUE}, {@link ArithmeticException} is thrown after
 * the underlying read or skip returns, without wrapping. Closing this stream
 * closes the underlying source. Instances are not thread-safe.
 *
 * <pre>{@code
 * try (var counting = new CountingInputStream(source)) {
 *     counting.transferTo(OutputStream.nullOutputStream());
 *     long bytesRead = counting.count();
 *     DataSize totalSize = counting.size();
 * }
 * }</pre>
 *
 * @apiNote See {@link CountingOutputStream} for counting bytes written to an
 * output stream.
 * @implNote Counts are updated using {@link Math#incrementExact(long)} and
 * {@link Math#addExact(long, long)}.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class CountingInputStream extends FilterInputStream {
    private long count;

    /**
     * Starts counting from zero.
     *
     * @param input the source
     */
    public CountingInputStream(InputStream input) {
        super(requireNonNull(input, "input"));
    }

    /**
     * {@return the number of bytes consumed so far}
     */
    public long count() {
        return count;
    }

    /**
     * {@return the consumed byte count as a data size}
     */
    public DataSize size() {
        return DataSize.ofBytes(count);
    }

    @Override
    public int read() throws IOException {
        int value = in.read();
        if (value >= 0) count = Math.incrementExact(count);
        return value;
    }

    @Override
    public int read(byte[] bytes, int offset, int length) throws IOException {
        int n = in.read(bytes, offset, length);
        if (n > 0) count = Math.addExact(count, n);
        return n;
    }

    @Override
    public long skip(long n) throws IOException {
        if (n <= 0) return 0;
        long skipped = in.skip(n);
        count = Math.addExact(count, skipped);
        return skipped;
    }
}
