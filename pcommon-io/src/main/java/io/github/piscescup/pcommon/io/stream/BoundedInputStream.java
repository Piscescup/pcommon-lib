package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

import static java.util.Objects.checkFromIndexSize;
import static java.util.Objects.requireNonNull;

/**
 * Exposes a prefix of an input as a stream. Reaching the limit returns EOF
 * without probing for another byte. This leaves the next frame in the source.
 * Use {@link io.github.piscescup.pcommon.io.IOUtils#readBytes(InputStream, DataSize)}
 * to reject an oversized input instead.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class BoundedInputStream extends FilterInputStream {
    private long remaining;
    private long marked;

    /**
     * Limits the number of bytes available for reading or skipping.
     *
     * @param input the source
     * @param limit the size of the window
     */
    public BoundedInputStream(InputStream input, DataSize limit) {
        super(requireNonNull(input, "input"));
        remaining = marked = requireNonNull(limit, "limit").toBytes();
    }

    /**
     * {@return the unused window, even if the source ended early}
     */
    public DataSize remaining() {
        return DataSize.ofBytes(remaining);
    }

    @Override
    public int read() throws IOException {
        if (remaining == 0) return -1;
        int value = in.read();
        if (value >= 0) remaining--;
        return value;
    }

    @Override
    public int read(byte[] bytes, int offset, int length) throws IOException {
        checkFromIndexSize(offset, length, bytes.length);
        if (length == 0) return 0;
        if (remaining == 0) return -1;
        int n = in.read(bytes, offset, (int) Math.min(length, remaining));
        if (n > 0) remaining -= n;
        return n;
    }

    @Override
    public long skip(long n) throws IOException {
        if (n <= 0 || remaining == 0) return 0;
        long skipped = in.skip(Math.min(n, remaining));
        remaining -= skipped;
        return skipped;
    }

    @Override
    public int available() throws IOException {
        return (int) Math.min(remaining, in.available());
    }

    @Override
    public synchronized void mark(int readLimit) {
        in.mark(readLimit);
        marked = remaining;
    }

    @Override
    public synchronized void reset() throws IOException {
        in.reset();
        remaining = marked;
    }
}
