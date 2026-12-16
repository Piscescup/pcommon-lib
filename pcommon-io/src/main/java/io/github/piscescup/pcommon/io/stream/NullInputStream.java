package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

import static java.util.Objects.checkFromIndexSize;
import static java.util.Objects.requireNonNull;

/**
 * Supplies a finite number of zero bytes without allocating the entire input.
 * Useful for exercising large transfers.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class NullInputStream extends InputStream {
    private long remaining;

    /**
     * Creates a zero-filled source.
     *
     * @param size the total number of bytes to generate
     */
    public NullInputStream(DataSize size) {
        remaining = requireNonNull(size, "size").toBytes();
    }

    private void ensureOpen() throws IOException {
        if (remaining < 0) throw new IOException("Stream closed");
    }

    @Override
    public int read() throws IOException {
        ensureOpen();
        if (remaining == 0) return -1;
        remaining--;
        return 0;
    }

    @Override
    public int read(byte[] bytes, int offset, int length) throws IOException {
        checkFromIndexSize(offset, length, bytes.length);
        ensureOpen();
        if (length == 0) return 0;
        if (remaining == 0) return -1;
        int n = (int) Math.min(remaining, length);
        Arrays.fill(bytes, offset, offset + n, (byte) 0);
        remaining -= n;
        return n;
    }

    @Override
    public long skip(long n) throws IOException {
        ensureOpen();
        long skipped = Math.clamp(n, 0L, remaining);
        remaining -= skipped;
        return skipped;
    }

    @Override
    public int available() throws IOException {
        ensureOpen();
        return (int) Math.min(remaining, Integer.MAX_VALUE);
    }

    @Override
    public void close() {
        remaining = -1;
    }
}
