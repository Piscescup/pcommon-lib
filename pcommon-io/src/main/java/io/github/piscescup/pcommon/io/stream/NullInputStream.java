package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

import static java.util.Objects.checkFromIndexSize;
import static java.util.Objects.requireNonNull;

/**
 * An {@link InputStream} that generates a finite number of zero ({@code 0x00})
 * bytes on demand without allocating storage for the full stream. It is useful
 * for testing or exercising large transfers with constant memory usage.
 *
 * <p>{@link #read(byte[], int, int)} validates array bounds before checking
 * whether the stream is closed or empty; a zero-length read on an open stream
 * returns {@code 0} even at EOF. {@link #skip(long)} clamps the requested count
 * to the range from {@code 0} to the remaining length, so negative skip values
 * return {@code 0}. {@link #available()} reports the remaining byte count
 * capped at {@link Integer#MAX_VALUE}. Mark and reset are unsupported.
 *
 * <p>{@link #close()} is idempotent and does not throw {@link IOException};
 * subsequent reads, skips, and {@code available()} calls on a closed stream
 * throw {@link IOException}. Instances are not thread-safe.
 *
 * <pre>{@code
 * try (var zeros = new NullInputStream(DataSize.ofMebibytes(64))) {
 *     long copied = zeros.transferTo(destination);
 * }
 * }</pre>
 *
 * @apiNote For a zero-length input stream with no payload, prefer the standard
 * {@link InputStream#nullInputStream()}.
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
