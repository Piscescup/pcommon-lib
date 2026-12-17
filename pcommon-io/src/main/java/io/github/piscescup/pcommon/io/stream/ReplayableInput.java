package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.IOUtils;
import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;
import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

import static java.util.Objects.requireNonNull;

/**
 * Captures a one-shot input for repeated independent reads. Capture leaves the
 * original source open. Close all readers before closing this owner to release
 * its temporary storage.
 *
 * <pre>{@code
 * try (var source = new ByteArrayInputStream(new byte[] {1, 2, 3});
 *      var data = ReplayableInput.builder().memoryThreshold(DataSize.ofMebibytes(8))
 *              .maxSize(DataSize.ofGigabytes(1)).capture(source);
 *      var first = data.openStream();
 *      var second = data.openStream()) {
 *     first.read();  // 1
 *     second.read(); // 1
 * }
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ReplayableInput implements Closeable {
    private final ThresholdOutputStream storage;

    private ReplayableInput(ThresholdOutputStream storage) {
        this.storage = storage;
    }

    /**
     * {@return a builder with an 8 MiB memory threshold and a total limit of {@link Long#MAX_VALUE} bytes}
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * {@return the captured size}
     */
    public DataSize size() {
        return storage.size();
    }

    /**
     * {@return whether capture used a temporary file}
     */
    public boolean spilled() {
        return storage.spilled();
    }

    /**
     * Starts a fresh read of the captured bytes.
     *
     * @return a new caller-owned input
     * @throws IOException if the capture was closed or opening fails
     */
    public InputStream openStream() throws IOException {
        return storage.openStream();
    }

    @Override
    public void close() throws IOException {
        storage.close();
    }

    /**
     * Configures independent captures of caller-owned inputs.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder {
        private DataSize threshold = DataSize.ofMebibytes(8);
        private DataSize maximum = DataSize.ofBytes(Long.MAX_VALUE);
        private Path directory;

        private Builder() {
        }

        /**
         * Sets the threshold for switching to temporary storage.
         *
         * @param threshold the maximum data length held in memory
         * @return this builder
         */
        public Builder memoryThreshold(DataSize threshold) {
            this.threshold = requireNonNull(threshold, "threshold");
            return this;
        }

        /**
         * Limits the complete capture.
         *
         * @param maximum the inclusive limit
         * @return this builder
         */
        public Builder maxSize(DataSize maximum) {
            this.maximum = requireNonNull(maximum, "maximum");
            return this;
        }

        /**
         * Selects a directory for captures that spill to disk.
         *
         * @param directory the existing directory
         * @return this builder
         */
        public Builder tempDirectory(Path directory) {
            this.directory = requireNonNull(directory, "directory");
            return this;
        }

        /**
         * Reads through EOF or one byte past the configured maximum.
         * Temporary storage is released on failure.
         *
         * @param input the source to consume, left open
         * @return a new replayable capture
         * @throws SizeLimitExceededException if the input exceeds the configured limit
         * @throws IOException                if reading or storing fails
         */
        public ReplayableInput capture(InputStream input) throws IOException {
            requireNonNull(input, "input");
            var storage = directory == null ? new ThresholdOutputStream(threshold)
                : new ThresholdOutputStream(threshold, directory);
            try {
                IOUtils.copy(input, storage, maximum);
                storage.seal();
                return new ReplayableInput(storage);
            } catch (IOException | RuntimeException | Error failure) {
                try (storage) {
                    throw failure;
                }
            }
        }
    }
}
