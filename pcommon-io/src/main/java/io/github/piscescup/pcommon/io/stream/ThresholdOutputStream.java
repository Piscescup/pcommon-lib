package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.file.TempFile;
import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

import static java.util.Objects.checkFromIndexSize;
import static java.util.Objects.requireNonNull;

/**
 * An {@link OutputStream} that buffers written bytes in memory until a write
 * would cause the total length to exceed a configured {@link DataSize}
 * threshold, at which point existing and subsequent bytes spill to a
 * {@link TempFile}. A write that reaches the threshold exactly remains in
 * memory, and no temporary file is created if no write exceeds the threshold
 * (including empty input).
 *
 * <p>Because the in-memory buffer is backed by a single byte array, the
 * effective threshold is capped at {@code Integer.MAX_VALUE - 8} bytes; the
 * threshold governs written data length rather than internal array capacity.
 * Total written size is also bounded by {@link Long#MAX_VALUE}, beyond which
 * writes throw {@link IOException}. If creating, opening, or copying into the
 * temporary file fails during spillover, cleanup of the temporary file is
 * attempted and the stream remains backed by memory.
 *
 * <p>The first call to {@link #openStream()} seals output against further
 * writes and flushes (subsequent {@link #write(int)} and
 * {@link #write(byte[], int, int)} calls throw {@link IOException}, while
 * {@link #flush()} becomes a no-op until closed). Callers may open multiple
 * independent {@link InputStream} readers starting at byte zero and must close
 * each reader before calling {@link #close()} on this stream. Calling
 * {@link #close()} releases the in-memory buffer, seals any unsealed output,
 * and deletes the temporary file if one was created. If sealing or cleanup
 * fails, the buffer remains closed to readers and writers. A subsequent
 * {@code close()} retries any pending deletion. Instances are not
 * thread-safe for writing, sealing, or closing; once sealed, in-memory readers
 * share an immutable buffer array safely.
 *
 * <pre>{@code
 * try (var buffer = new ThresholdOutputStream(DataSize.ofMebibytes(4))) {
 *     source.transferTo(buffer);
 *     try (var in = buffer.openStream()) {
 *         in.transferTo(destination);
 *     }
 * }
 * }</pre>
 *
 * @apiNote Use {@link #size()} to inspect the number of bytes written
 * successfully and {@link #spilled()} to determine whether backing storage
 * moved to a temporary file.
 * @implNote In-memory readers are {@link ByteArrayInputStream} instances
 * sharing the sealed buffer array;
 * spilled readers are opened via {@link Files#newInputStream(Path, java.nio.file.OpenOption...)}.
 * Temporary files are created with prefix {@code "pcommon-"} (and suffix
 * {@code ".tmp"} when a directory is explicitly provided).
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ThresholdOutputStream extends OutputStream {
    private final long threshold;
    private final Path directory;
    private Buffer memory = new Buffer();
    private OutputStream output = memory;
    private TempFile file;
    private long count;
    private boolean closed;

    /**
     * Uses the default temporary directory.
     *
     * @param threshold the largest amount to retain in memory
     */
    public ThresholdOutputStream(DataSize threshold) {
        this.threshold = thresholdBytes(threshold);
        directory = null;
    }

    /**
     * Uses a specified temporary directory.
     *
     * @param threshold the largest amount to retain in memory
     * @param directory the existing directory for temporary storage
     */
    public ThresholdOutputStream(DataSize threshold, Path directory) {
        this.threshold = thresholdBytes(threshold);
        this.directory = requireNonNull(directory, "directory");
    }

    private static long thresholdBytes(DataSize threshold) {
        return Math.min(requireNonNull(threshold, "threshold").toBytes(), Integer.MAX_VALUE - 8);
    }

    /**
     * {@return the size of the successful writes}
     */
    public DataSize size() {
        return DataSize.ofBytes(count);
    }

    /**
     * {@return whether a file has been used for storage}
     */
    public boolean spilled() {
        return file != null;
    }

    @Override
    public void write(int value) throws IOException {
        prepare(1);
        output.write(value);
        count++;
    }

    @Override
    public void write(byte[] bytes, int offset, int length) throws IOException {
        checkFromIndexSize(offset, length, bytes.length);
        prepare(length);
        output.write(bytes, offset, length);
        count += length;
    }

    private void prepare(int length) throws IOException {
        if (output == null) throw new IOException("Output is closed for writing");
        if (length > Long.MAX_VALUE - count) throw new IOException("Byte count overflow");
        if (file != null || count + length <= threshold) return;
        TempFile temp = directory == null ? TempFile.create("pcommon-")
            : TempFile.create(directory, "pcommon-", ".tmp");
        try {
            var stream = Files.newOutputStream(temp.path());
            try {
                memory.writeTo(stream);
            } catch (IOException | RuntimeException | Error failure) {
                try (stream) {
                    throw failure;
                }
            }
            output = stream;
            file = temp;
            memory = null;
        } catch (IOException | RuntimeException | Error failure) {
            try (temp) {
                throw failure;
            }
        }
    }

    @Override
    public void flush() throws IOException {
        if (closed) throw new IOException("Stream closed");
        if (output != null) output.flush();
    }

    void seal() throws IOException {
        if (output == null) return;
        var stream = output;
        output = null;
        try {
            stream.close();
        } catch (IOException | RuntimeException | Error failure) {
            // A failed final flush cannot produce a readable snapshot.
            closed = true;
            memory = null;
            throw failure;
        }
    }

    /**
     * Ends writing and opens an independent stream starting at byte zero.
     *
     * @return a new reader owned by the caller
     * @throws IOException if closed, or sealing or opening fails
     */
    public InputStream openStream() throws IOException {
        if (closed) throw new IOException("Stream closed");
        seal();
        return file == null ? memory.openStream() : Files.newInputStream(file.path());
    }

    @Override
    public void close() throws IOException {
        closed = true;
        memory = null;
        if (file == null) seal();
        else TeeSupport.runBoth(this::seal, file::close);
    }

    // The array is immutable once sealed, so readers can share it safely.
    private static final class Buffer extends ByteArrayOutputStream {
        InputStream openStream() {
            return new ByteArrayInputStream(buf, 0, count);
        }
    }
}
