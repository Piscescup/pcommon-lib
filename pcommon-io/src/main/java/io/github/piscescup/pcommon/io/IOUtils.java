package io.github.piscescup.pcommon.io;

import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;
import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.stream.BoundedInputStream;
import io.github.piscescup.pcommon.io.stream.ReaderInputStream;
import io.github.piscescup.pcommon.io.stream.WriterOutputStream;
import io.github.piscescup.pcommon.io.transfer.CopyOptions;
import io.github.piscescup.pcommon.io.transfer.CopyProgress;
import io.github.piscescup.pcommon.io.transfer.CopyResult;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Optional;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Objects.requireNonNull;

/**
 * Reads and copies caller-owned streams. Read and copy operations leave
 * both endpoints open and unflushed. The stream adapters own their wrapped
 * reader or writer. Text conversion reports malformed and unmappable input.
 *
 * <p>Size limits apply to encoded bytes. A bounded operation accepts an
 * exact fit and consumes at most one additional byte to detect overflow.
 * For a live stream this check can block until data or EOF arrives.
 *
 * <pre>{@code
 * var input = new ByteArrayInputStream(new byte[] {65, 66, 67});
 * IOUtils.readUtf8(input, DataSize.ofBytes(3)); // "ABC"
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class IOUtils {
    // InputStream.readNBytes rejects larger results before the overflow probe can run.
    private static final int MAX_ARRAY_LENGTH = Integer.MAX_VALUE - 8;

    private IOUtils() {
    }

    /**
     * Encodes a character source on demand.
     *
     * @param reader  the character source
     * @param charset the output encoding
     * @return a byte stream that closes the reader when closed
     */
    public static InputStream asInputStream(Reader reader, Charset charset) {
        return new ReaderInputStream(reader, charset);
    }

    /**
     * Decodes a byte stream incrementally. Close the returned stream to
     * finish decoding and detect an incomplete final sequence.
     *
     * @param writer  the character destination
     * @param charset the input encoding
     * @return a byte stream that closes the writer when closed
     */
    public static OutputStream asOutputStream(Writer writer, Charset charset) {
        return new WriterOutputStream(writer, charset);
    }

    /**
     * Reads all remaining bytes into memory.
     *
     * @param input the source stream
     * @return the bytes in input order
     * @throws IOException if the read fails
     */
    public static byte[] readBytes(InputStream input) throws IOException {
        return requireNonNull(input, "input").readAllBytes();
    }

    /**
     * Reads all remaining bytes up to an inclusive limit. A large limit
     * does not require an equally large initial allocation. The result must
     * still fit in a single Java array of at most {@code Integer.MAX_VALUE - 8} bytes.
     *
     * @param input the source stream
     * @param limit the maximum permitted number of bytes
     * @return the complete remaining input
     * @throws SizeLimitExceededException if the input exceeds the limit
     * @throws IOException                if the read fails
     */
    public static byte[] readBytes(InputStream input, DataSize limit) throws IOException {
        return readBytes(input, limit, MAX_ARRAY_LENGTH);
    }

    static byte[] readBytes(InputStream input, DataSize limit, int maxArrayLength) throws IOException {
        requireNonNull(input, "input");
        long maximum = requireNonNull(limit, "limit").toBytes();
        int capacity = (int) Math.min(maximum, maxArrayLength);
        byte[] bytes = input.readNBytes(capacity);
        if (bytes.length == capacity && input.read() != -1) {
            if (maximum == capacity) throw new SizeLimitExceededException(limit);
            throw new IOException("Input does not fit in a byte array");
        }
        return bytes;
    }

    /**
     * Decodes the remaining input as UTF-8.
     *
     * @param input the source stream
     * @return the decoded text
     * @throws IOException if reading or decoding fails
     */
    public static String readUtf8(InputStream input) throws IOException {
        return readString(input, UTF_8);
    }

    /**
     * Decodes the remaining input as UTF-8 after checking its byte length.
     *
     * @param input the source stream
     * @param limit the maximum encoded size
     * @return the decoded text
     * @throws SizeLimitExceededException if the input exceeds the limit
     * @throws IOException                if reading or decoding fails
     */
    public static String readUtf8(InputStream input, DataSize limit) throws IOException {
        return readString(input, UTF_8, limit);
    }

    /**
     * Decodes the remaining input with the supplied charset.
     *
     * @param input   the source stream
     * @param charset the encoding of the input
     * @return the decoded text
     * @throws IOException if reading or decoding fails
     */
    public static String readString(InputStream input, Charset charset) throws IOException {
        requireNonNull(charset, "charset");
        return charset.newDecoder().decode(ByteBuffer.wrap(readBytes(input))).toString();
    }

    /**
     * Checks the encoded size before decoding the complete input.
     *
     * @param input   the source stream
     * @param charset the encoding of the input
     * @param limit   the maximum encoded size
     * @return the decoded text
     * @throws SizeLimitExceededException if the input exceeds the limit
     * @throws IOException                if reading or decoding fails
     */
    public static String readString(InputStream input, Charset charset, DataSize limit) throws IOException {
        requireNonNull(charset, "charset");
        return charset.newDecoder().decode(ByteBuffer.wrap(readBytes(input, limit))).toString();
    }

    /**
     * Copies the remaining bytes to the destination.
     *
     * @param input  the source stream
     * @param output the destination stream
     * @return the number of bytes copied
     * @throws IOException if reading or writing fails
     */
    public static long copy(InputStream input, OutputStream output) throws IOException {
        return requireNonNull(input, "input").transferTo(requireNonNull(output, "output"));
    }

    /**
     * Copies up to the limit and checks for additional data. On overflow
     * the permitted prefix has already been written to the destination.
     *
     * @param input  the source stream
     * @param output the destination stream
     * @param limit  the maximum permitted number of bytes
     * @return the number of bytes copied
     * @throws SizeLimitExceededException if the input exceeds the limit
     * @throws IOException                if reading or writing fails
     */
    public static long copy(InputStream input, OutputStream output, DataSize limit) throws IOException {
        return copy(input, output, CopyOptions.builder().maxSize(limit).build()).transferred().toBytes();
    }

    /**
     * Skips a prefix, then copies at most the requested length without
     * consuming a byte past the window. A short source yields a shorter copy.
     * A normal end of input before the offset yields zero bytes. Exceptions
     * from the source, including {@link EOFException} on corrupt input, are
     * propagated. Both streams remain open.
     *
     * @param input  the source at its current position
     * @param output the destination
     * @param offset the number of bytes to discard
     * @param length the maximum number of bytes to copy
     * @return the number of bytes copied
     * @throws IOException if skipping, reading or writing fails
     */
    public static long copyRange(InputStream input, OutputStream output, DataSize offset, DataSize length)
        throws IOException {
        var window = new BoundedInputStream(input, length);
        requireNonNull(output, "output");
        if (!skipUpTo(input, offset.toBytes())) return 0;
        return window.transferTo(output);
    }

    private static boolean skipUpTo(InputStream input, long remaining) throws IOException {
        while (remaining > 0) {
            long skipped = input.skip(remaining);
            if (skipped < 0 || skipped > remaining) throw new IOException("Invalid skip count: " + skipped);
            if (skipped == 0) {
                // Only a normal end of input indicates that the range is empty.
                if (input.read() == -1) return false;
                skipped = 1;
            }
            remaining -= skipped;
        }
        return true;
    }

    /**
     * Copies an input of unknown length, reporting progress after each write.
     * Neither endpoint is closed or flushed. On cancellation or failure the
     * destination retains the prefix already written. Verification checks
     * the transferred bytes at EOF, after they have been written.
     *
     * @param input   the source
     * @param output  the destination
     * @param options the limit, buffer size and callbacks
     * @return measurements of the completed transfer
     * @throws SizeLimitExceededException if the input exceeds the limit
     * @throws InterruptedIOException     if the cancellation check requests a stop
     * @throws IOException                if reading, writing, reporting progress or verification fails
     */
    public static CopyResult copy(InputStream input, OutputStream output, CopyOptions options) throws IOException {
        return copy(input, output, options, Optional.empty());
    }

    static CopyResult copy(InputStream input, OutputStream output, CopyOptions options,
                           Optional<DataSize> total) throws IOException {
        requireNonNull(input, "input");
        requireNonNull(output, "output");
        long limit = requireNonNull(options, "options").maxSize().toBytes();
        var digest = options.newDigest().orElse(null);
        byte[] buffer = new byte[(int) Math.min(limit, options.bufferSize().toBytes())];
        long start = System.nanoTime();
        long copied = 0;
        while (true) {
            if (options.cancelled().getAsBoolean()) {
                var failure = new InterruptedIOException("Copy cancelled");
                failure.bytesTransferred = (int) Math.min(copied, Integer.MAX_VALUE);
                throw failure;
            }
            if (copied == limit) {
                if (input.read() != -1) throw new SizeLimitExceededException(options.maxSize());
                break;
            }
            int count = input.read(buffer, 0, (int) Math.min(limit - copied, buffer.length));
            if (count < 0) break;
            if (count == 0) throw new IOException("Input returned zero bytes for a nonempty read");
            if (digest != null) digest.update(buffer, 0, count);
            output.write(buffer, 0, count);
            copied += count;
            options.listener().onProgress(new CopyProgress(DataSize.ofBytes(copied), total, elapsed(start)));
        }
        if (copied == 0) options.listener().onProgress(new CopyProgress(DataSize.ZERO, total, elapsed(start)));
        var hex = digest == null ? Optional.<String>empty() : Optional.of(HexFormat.of().formatHex(digest.digest()));
        if (options.expectedDigest().isPresent() && !options.expectedDigest().equals(hex)) {
            throw new IOException("Digest mismatch for " + options.digestAlgorithm().orElseThrow());
        }
        return new CopyResult(DataSize.ofBytes(copied), elapsed(start), hex);
    }

    private static Duration elapsed(long start) {
        return Duration.ofNanos(System.nanoTime() - start);
    }

    /**
     * Copies the remaining characters to the destination.
     *
     * @param input  the source reader
     * @param output the destination writer
     * @return the number of UTF-16 code units copied
     * @throws IOException if reading or writing fails
     */
    public static long copy(Reader input, Writer output) throws IOException {
        return requireNonNull(input, "input").transferTo(requireNonNull(output, "output"));
    }
}
