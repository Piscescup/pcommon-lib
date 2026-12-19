package io.github.piscescup.pcommon.io.exception;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.IOException;
import java.io.Serial;
import java.util.OptionalInt;

/**
 * Signals that an inclusive byte limit or an archive entry limit was exceeded.
 * For count limits use {@link #entryLimit()} to obtain the permitted count.
 *
 * <p>Streaming byte operations can detect overflow by probing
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
    private final int maxEntries;

    /**
     * Creates an exception for the given byte limit.
     *
     * @param limit the maximum permitted size
     */
    public SizeLimitExceededException(DataSize limit) {
        super("Input exceeds " + limit);
        limitBytes = limit.toBytes();
        maxEntries = 0;
    }

    private SizeLimitExceededException(int maxEntries) {
        super("Archive exceeds " + maxEntries + " entries");
        limitBytes = 0;
        this.maxEntries = maxEntries;
    }

    /**
     * Reports a limit on the number of entries in an archive.
     *
     * @param maxEntries the positive entry limit
     * @return the count limit exception
     * @throws IllegalArgumentException if the limit is not positive
     * @since 1.0.0
     */
    public static SizeLimitExceededException forEntryCount(int maxEntries) {
        if (maxEntries <= 0) throw new IllegalArgumentException("Expected a positive entry limit");
        return new SizeLimitExceededException(maxEntries);
    }

    /**
     * Identifies an archive entry count violation independently of byte limits.
     *
     * @return the entry count limit, or empty for a byte limit
     * @since 1.0.0
     */
    public OptionalInt entryLimit() {
        return maxEntries == 0 ? OptionalInt.empty() : OptionalInt.of(maxEntries);
    }

    /**
     * {@return the inclusive byte limit, or zero for an entry count violation}
     */
    public DataSize limit() {
        return DataSize.ofBytes(limitBytes);
    }
}
