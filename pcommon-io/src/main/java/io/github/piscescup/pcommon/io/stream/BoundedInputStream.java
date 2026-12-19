package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

import static java.util.Objects.checkFromIndexSize;
import static java.util.Objects.requireNonNull;

/**
 * An {@link InputStream} decorator that exposes at most a fixed number of bytes
 * from an underlying source. Once the byte window is exhausted, {@link #read()}
 * and {@link #read(byte[], int, int)} return {@code -1} without probing the
 * source for another byte, leaving any subsequent framed data unread in the
 * underlying stream.
 *
 * <p>Calling {@link #read(byte[], int, int)} validates the array slice before
 * checking for zero length or an exhausted window; a zero-length read returns
 * {@code 0} even when {@link #remaining()} is zero. Calling {@link #skip(long)}
 * skips at most the remaining window and deducts the skipped count from it, and
 * {@link #available()} is capped at the remaining window. The
 * {@link #remaining()} method reports the unused portion of the window even if
 * the underlying stream reaches EOF early.
 *
 * <p>Mark and reset delegate to the underlying stream while saving and
 * restoring the remaining window count; if {@link #reset()} throws, the window
 * count is unchanged. Closing this stream closes the underlying source via
 * {@link FilterInputStream#close()}. Instances are not thread-safe.
 *
 * <pre>{@code
 * try (var frame = new BoundedInputStream(
 *         new CloseShieldInputStream(source), DataSize.ofKibibytes(4))) {
 *     byte[] payload = frame.readAllBytes();
 *     DataSize unused = frame.remaining();
 * }
 * }</pre>
 *
 * @apiNote Wrap the source in {@link CloseShieldInputStream} when the caller
 * intends to continue reading subsequent frames after closing this view. To
 * reject an oversized input instead of truncating at a boundary, use
 * {@link io.github.piscescup.pcommon.io.IOUtils#readBytes(InputStream, DataSize)}.
 * @implNote {@link #mark(int)} and {@link #reset()} are synchronized, but reads,
 * skips, {@link #available()}, and {@link #remaining()} are not; callers must
 * synchronize externally if sharing an instance across threads.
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
