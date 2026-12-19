package io.github.piscescup.pcommon.io.exception;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.IOException;
import java.io.Serial;

/**
 * Signals that at least one byte was encountered beyond an inclusive size limit.
 *
 * <p>Operations throw this exception as soon as overflow is detected by probing
 * one byte past the permitted limit; the full input length need not be known in
 * advance. The configured limit is stored as a primitive byte count and
 * exposed as a {@link DataSize} by {@link #limit()}.
 *
 * <p>Instances are immutable and serializable ({@code serialVersionUID = 1L}).
 *
 * <pre>{@code
 * try {
 *     byte[] data = IOUtils.readBytes(input, DataSize.ofMebibytes(1));
 * } catch (SizeLimitExceededException e) {
 *     DataSize limit = e.limit();
 * }
 * }</pre>
 *
 * @apiNote This exception reports an exact-limit violation without requiring
 * the caller to allocate memory for the excess input. For stream-to-stream
 * copies such as
 * {@link io.github.piscescup.pcommon.io.IOUtils#copy(java.io.InputStream, java.io.OutputStream, DataSize)},
 * the permitted prefix may already have been written to the destination when
 * this exception is thrown. Use
 * {@link io.github.piscescup.pcommon.io.stream.BoundedInputStream} instead when
 * truncating silently at the boundary is desired.
 *
 * @see io.github.piscescup.pcommon.io.IOUtils#readBytes(java.io.InputStream, DataSize)
 * @see io.github.piscescup.pcommon.io.FileUtils#readUtf8(java.nio.file.Path, DataSize)
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class SizeLimitExceededException extends IOException {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * The inclusive number of bytes permitted by the caller.
     */
    private final long limitBytes;

    /**
     * Creates an exception for the given byte limit.
     *
     * @param limit the maximum permitted size
     */
    public SizeLimitExceededException(DataSize limit) {
        super("Input exceeds " + limit);
        limitBytes = limit.toBytes();
    }

    /**
     * {@return the inclusive limit supplied to the operation}
     */
    public DataSize limit() {
        return DataSize.ofBytes(limitBytes);
    }
}
