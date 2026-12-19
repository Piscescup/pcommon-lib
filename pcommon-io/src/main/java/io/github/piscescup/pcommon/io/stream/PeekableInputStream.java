package io.github.piscescup.pcommon.io.stream;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;

import static java.util.Objects.requireNonNull;

/**
 * An {@link InputStream} decorator that buffers input internally so callers can
 * inspect upcoming bytes with {@link #peek()} or {@link #peek(int)} without
 * advancing this stream's position.
 *
 * <p>Because this class wraps the source in a private
 * {@link BufferedInputStream}, peeking or reading may read ahead from the
 * underlying stream. Always continue consuming data through this view rather
 * than directly from the underlying source. Calling {@link #peek(int)} reads
 * until {@code length} bytes are buffered or EOF is reached and returns a fresh
 * byte array; a negative length throws {@link IllegalArgumentException}.
 *
 * <p>Peeking uses the internal buffer's mark and reset mechanism, so this
 * stream does not support external {@code mark}/{@code reset} operations.
 * Closing this stream closes the internal buffer and the underlying source.
 * Instances are not thread-safe because peeking performs mark, read, and reset
 * as separate steps.
 *
 * <pre>{@code
 * try (var input = new PeekableInputStream(source)) {
 *     byte[] magic = input.peek(4);
 *     // Subsequent reads still start with the peeked magic bytes.
 *     byte[] all = input.readAllBytes();
 * }
 * }</pre>
 *
 * @apiNote Requesting a large prefix with {@link #peek(int)} allocates a byte
 * array of up to that size and may block until that many bytes arrive or EOF is
 * reached.
 * @implNote Peeking uses {@link BufferedInputStream#mark(int)} and
 * {@link BufferedInputStream#reset()} inside a {@code try}/{@code finally}
 * block; if both reading and resetting throw, the exception from resetting
 * propagates.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class PeekableInputStream extends InputStream {
    private final BufferedInputStream input;

    /**
     * Wraps the source in a private buffer.
     *
     * @param input the source to inspect
     */
    public PeekableInputStream(InputStream input) {
        this.input = new BufferedInputStream(requireNonNull(input, "input"));
    }

    /**
     * Inspects one byte.
     *
     * @return the unsigned byte or {@code -1} at EOF
     * @throws IOException if reading fails
     */
    public int peek() throws IOException {
        input.mark(1);
        try {
            return input.read();
        } finally {
            input.reset();
        }
    }

    /**
     * Inspects a prefix, reading until the requested size or EOF.
     *
     * @param length the maximum bytes to buffer
     * @return a fresh byte array with the available prefix
     * @throws IllegalArgumentException if the length is negative
     * @throws IOException              if reading fails
     */
    public byte[] peek(int length) throws IOException {
        if (length < 0) throw new IllegalArgumentException("Length must be nonnegative");
        input.mark(length);
        try {
            return input.readNBytes(length);
        } finally {
            input.reset();
        }
    }

    @Override
    public int read() throws IOException {
        return input.read();
    }

    @Override
    public int read(byte[] bytes, int offset, int length) throws IOException {
        return input.read(bytes, offset, length);
    }

    @Override
    public long skip(long n) throws IOException {
        return input.skip(n);
    }

    @Override
    public int available() throws IOException {
        return input.available();
    }

    @Override
    public void close() throws IOException {
        input.close();
    }
}
