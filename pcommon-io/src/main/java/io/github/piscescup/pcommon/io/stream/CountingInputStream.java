package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

import static java.util.Objects.requireNonNull;

/**
 * Counts bytes read or skipped. Resetting the input does not rewind the count.
 * Bytes read again after a reset are counted again.
 *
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
