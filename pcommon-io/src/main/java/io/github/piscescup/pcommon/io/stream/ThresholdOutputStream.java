package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.file.TempFile;
import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

import static java.util.Objects.checkFromIndexSize;
import static java.util.Objects.requireNonNull;

/**
 * Buffers output in memory until the next write would exceed a threshold,
 * then moves the bytes to a temporary file. A single array holds the in-memory
 * data, so the effective threshold is at most {@code Integer.MAX_VALUE - 8}.
 * The threshold applies to the data length, not to allocation capacity.
 *
 * <p>The first {@link #openStream()} seals output. Open as many independent
 * readers as needed, closing each before closing this owner. Closing this
 * stream releases memory and deletes the temporary file. No file is created
 * for an empty input.
 *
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
    private boolean sealed;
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
        if (closed || sealed) throw new IOException("Output is closed for writing");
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
        if (!sealed) output.flush();
    }

    void seal() throws IOException {
        if (!sealed) {
            output.close();
            sealed = true;
            output = null;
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
        if (closed) return;
        memory = null;
        TempFile temp = file;
        try (temp) {
            seal();
        }
        closed = true;
    }

    // The array is immutable once sealed, so readers can share it safely.
    private static final class Buffer extends ByteArrayOutputStream {
        InputStream openStream() {
            return new ByteArrayInputStream(buf, 0, count);
        }
    }
}
